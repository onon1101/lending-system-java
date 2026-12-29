package onon1101.lendingsystem.integration.order.manual;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.r2dbc.spi.ConnectionFactories;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.Map;
import java.util.List;
import onon1101.lendingsystem.application.audit.*;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.borrower.link.*;
import onon1101.lendingsystem.borrower.update.R2dbcUpdateBorrowerRepository;
import onon1101.lendingsystem.borrower.resolve.*;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.order.history.R2dbcLoanHistory;
import onon1101.lendingsystem.order.list.*;
import onon1101.lendingsystem.order.manual.idempotency.CreateManualLoanPayload;
import onon1101.lendingsystem.order.manual.audit.CreateManualLoanAuditPolicy;
import onon1101.lendingsystem.order.manual.web.*;
import onon1101.lendingsystem.order.returnOrder.*;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import onon1101.lendingsystem.web.exception.GlobalExceptionHandler;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.reactive.server.WebTestClient;
import java.util.UUID;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.idempotency.*;
import onon1101.lendingsystem.borrower.lookup.*;
import onon1101.lendingsystem.infrastructure.persistence.r2dbc.R2dbcIdempotencyRepository;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.integration.order.borrower.BorrowerReferenceReaderAdapter;
import onon1101.lendingsystem.integration.order.item.LoanItemLockerAdapter;
import onon1101.lendingsystem.item.lock.R2dbcLockItem;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.*;
import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

/** Local test cluster only. Creates and removes a unique database for each test. */
@EnabledIfEnvironmentVariable(named = "BORROW_TEST_PG_PORT", matches = "[0-9]+")
@Timeout(60)
class ManualLoanPostgresTest {
    private final String password = System.getenv().getOrDefault("BORROW_TEST_PG_PASSWORD", "");
    private final String host = "127.0.0.1:" + System.getenv("BORROW_TEST_PG_PORT");
    private final String name = "manual_" + UUID.randomUUID().toString().replace("-", "");
    private DatabaseClient db;
    private TransactionalOperator tx;
    private ExternalIdCodec ids;
    private final PermissionChecker permissions = permission ->
            Mono.just(new CurrentUserContext(1L, "owner", "owner", "owner@example.com", "active"));
    private CreateManualLoanService service;

    private void admin(String sql) throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:postgresql://" + host + "/postgres", "postgres", password);
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @BeforeEach
    void setup() throws Exception {
        admin("CREATE DATABASE " + name);
        Flyway.configure().dataSource("jdbc:postgresql://" + host + "/" + name, "postgres", password)
                .load().migrate();
        var factory = ConnectionFactories.get(io.r2dbc.spi.ConnectionFactoryOptions
                .parse("r2dbc:postgresql://postgres@" + host + "/" + name)
                .mutate().option(io.r2dbc.spi.ConnectionFactoryOptions.PASSWORD, password).build());
        db = DatabaseClient.create(factory);
        db.sql("INSERT INTO app_user.users(id,username,email) VALUES (1,'owner','owner@example.com')")
                .then().then(db.sql("INSERT INTO app_item.items(id,owner_id,name) VALUES(100,1,'相機')").then())
                .then(db.sql("INSERT INTO app_borrower.borrowers(id,owner_id,display_name) VALUES(200,1,'王小明')").then())
                .block();
        tx = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        ids = new ExternalIdConfiguration().externalIdCodec(java.util.Base64.getEncoder().encodeToString(new byte[64]));
        var json = JsonMapper.builder().build();
        var repo = new R2dbcIdempotencyRepository(db, json, ids);
        service = new CreateManualLoanService(
                new R2dbcManualLoanReader(db, new LoanItemLockerAdapter(new R2dbcLockItem(db))),
                new R2dbcManualLoanWriter(db, new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db))),
                new BorrowerReferenceReaderAdapter(new LookupBorrowerService(new R2dbcLookupBorrowerReader(db))),
                permissions, Instant::now, tx,
                new IdempotencyService(repo, json));
    }

    @AfterEach
    void cleanup() throws Exception {
        admin("DROP DATABASE IF EXISTS " + name + " WITH (FORCE)");
    }

    private CreateManualLoanCommand command(String key, String note) {
        return new CreateManualLoanCommand(key, ItemId.of(100), BorrowerRefId.of(200), null, null, note);
    }

    private void assertSingleWrite() {
        assertEquals(1L, db.sql("SELECT count(*) FROM app_order.loan_records")
                .map((row, meta) -> row.get(0, Long.class)).one().block());
        assertEquals("completed", db.sql("SELECT status FROM app_platform.idempotency_records")
                .map((row, meta) -> row.get(0, String.class)).one().block());
    }

    @Test
    void concurrentRetriesReplayOriginalResult() {
        var results = Flux.range(0, 6).flatMap(i -> service.execute(command("same", "note")))
                .collectList().block();
        assertEquals(6, results.size());
        assertTrue(results.getFirst().isSuccess());
        assertEquals(1, results.stream().distinct().count());
        assertThrows(IdempotencyConflictException.class, () -> service.execute(command("same", "other")).block());
        assertSingleWrite();
    }

    @Test
    void distinctKeysSerializeOnItemAndRollBackRejections() {
        var results = Flux.range(0, 6).flatMap(i -> service.execute(command("key-" + i, null)))
                .collectList().block();
        assertEquals(6, results.size());
        assertEquals(1, results.stream().filter(r -> r.isSuccess()).count());
        results.stream().filter(r -> r.isFailure()).forEach(r -> assertEquals(
                CreateManualLoanDomainError.ACTIVE_LOAN_EXISTS, r.match(v -> "", code -> code)));
        assertSingleWrite();
    }

    private List<ListedOrder> list(long actor, ListOrderQuery.Role role, String filter) {
        var reader = new R2dbcListOrderReader(db, ids, keys -> {
            assertFalse(keys.stream().anyMatch(java.util.Objects::isNull));
            return Mono.just(Map.of(1L, "owner", 2L, "applicant"));
        });
        return reader.findForUser(actor, new ListOrderQuery(role, filter, new PageSpec(0, 10)))
                .collectList().block();
    }

    @Test
    void httpRetryAuditAndReturnLifecycle() {
        var context = mock(ApplicationContext.class);
        when(context.getBean(CreateManualLoanAuditPolicy.class)).thenReturn(new CreateManualLoanAuditPolicy());
        var events = new java.util.concurrent.CopyOnWriteArrayList<Object>();
        var proxy = new AspectJProxyFactory(service);
        proxy.addAspect(new CommandAuditAspect(context, events::add));
        CreateManualLoanUseCase audited = proxy.getProxy();
        var http = WebTestClient.bindToController(
                new CreateManualLoanController(audited, new CreateManualLoanWebMapper(ids)))
                .controllerAdvice(new GlobalExceptionHandler()).build();
        var request = new CreateManualLoanRequest(ids.encode(Resource.ITEM, 100),
                ids.encode(Resource.BORROWER, 200), Instant.parse("2025-01-01T00:00:00Z"), null, "private");
        for (int i = 0; i < 2; i++) {
            http.post().uri("/api/v1/orders/manual").header("Idempotency-Key", "http")
                    .bodyValue(request).exchange().expectStatus().isCreated().expectBody()
                    .jsonPath("$.data.borrowerNameSnapshot").isEqualTo("王小明")
                    .jsonPath("$.data.note").doesNotHaveJsonPath();
        }
        assertEquals(2, events.size());
        events.forEach(event -> assertInstanceOf(AuditEvent.Success.class, event));
        assertSingleWrite();
        db.sql("UPDATE app_borrower.borrowers SET display_name = 'changed'").then()
                .then(db.sql("UPDATE app_item.items SET name = 'changed'").then()).block();
        var owner = ListOrderQuery.Role.LENDER;
        var loan = list(1, owner, "borrowed").getFirst();
        assertEquals("王小明", loan.borrowerDisplayName());
        assertEquals("相機", loan.itemName());
        assertNull(loan.requestedAt());
        assertNull(loan.borrowerId());
        assertNull(loan.borrowerUsername());
        assertEquals(request.borrowerId(), loan.borrowerRefId());
        assertEquals(request.borrowedAt(), loan.borrowedAt());
        assertTrue(list(2, owner, null).isEmpty());
        assertTrue(list(1, owner, "returned").isEmpty());
        var reader = new R2dbcReturnOrderReader(db, ids, new LoanItemLockerAdapter(new R2dbcLockItem(db)));
        var writer = new R2dbcReturnOrderWriter(db, new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        var returns = new ReturnOrderService(reader, writer, permissions, Instant::now);
        var command = new ReturnOrderCommand(loan.orderId());
        assertFalse(writer.returnOrder(ids.decode(Resource.LOAN, loan.orderId()), 2, 100, Instant.now()).block());
        assertTrue(returns.returnOrder(command).as(tx::transactional).block().isSuccess());
        assertTrue(returns.returnOrder(command).as(tx::transactional).block().isFailure());
        var returned = list(1, owner, "returned").getFirst();
        assertNotNull(returned.returnedAt());
        assertEquals("王小明", returned.borrowerDisplayName());
        assertEquals(1L, db.sql("""
                SELECT version FROM app_order.loan_records
                WHERE closed_at = returned_at AND borrower_id IS NULL AND requested_at IS NULL
                """).map((row, meta) -> row.get(0, Long.class)).one().block());
        assertTrue(service.execute(command("again", null)).block().isSuccess());
    }

    @Test
    void linkingPreservesManualPrivacyAndFutureRequestUsesSameReference() {
        db.sql("INSERT INTO app_user.users(id,username,email) VALUES (2,'applicant','user@example.com')")
                .then().block();
        assertTrue(service.execute(command("manual", null)).block().isSuccess());
        var repo = new R2dbcUpdateBorrowerRepository(db);
        var links = new LinkBorrowerService(repo,
                user -> Mono.just(onon1101.lendingsystem.borrower.domain.BorrowerDisplayName.of("applicant")),
                permissions, Instant::now, new R2dbcLinkBorrowerWriter(db));
        assertThrows(onon1101.lendingsystem.borrower.error.BorrowerNotFoundException.class,
                () -> links.link(BorrowerId.of(999), LinkedUserId.of(2)).as(tx::transactional).block());
        var id = BorrowerId.of(200);
        var user = LinkedUserId.of(2);
        assertEquals(LinkBorrowerService.Outcome.SELF, links.link(id, LinkedUserId.of(1)).as(tx::transactional).block());
        for (int i = 0; i < 2; i++) {
            assertEquals(LinkBorrowerService.Outcome.LINKED, links.link(id, user).as(tx::transactional).block());
        }
        assertEquals(LinkBorrowerService.Outcome.CONFLICT, links.link(id, LinkedUserId.of(3)).as(tx::transactional).block());
        db.sql("INSERT INTO app_borrower.borrowers(id,owner_id,display_name) VALUES(201,1,'另一筆'),(202,2,'其他人')")
                .then().block();
        assertThrows(onon1101.lendingsystem.borrower.error.BorrowerNotFoundException.class,
                () -> links.link(BorrowerId.of(202), user).as(tx::transactional).block());
        assertThrows(org.springframework.dao.DuplicateKeyException.class,
                () -> links.link(BorrowerId.of(201), user).as(tx::transactional).block());
        assertTrue(list(2, ListOrderQuery.Role.BORROWER, null).isEmpty());
        var resolve = new ResolveBorrowerService(new R2dbcResolveBorrowerRepository(db),
                ignored -> Mono.error(new AssertionError("Already linked")), Instant::now);
        assertEquals(id, resolve.execute(new ResolveBorrowerCommand(OwnerId.of(1), user))
                .as(tx::transactional).block().borrowerId());
        db.sql("""
                INSERT INTO app_order.loan_records(item_id, lender_id, borrower_id, item_name_snapshot,
                    borrower_ref_id, borrower_name_snapshot, status, requested_at, approved_at,
                    borrowed_at, returned_at, closed_at)
                VALUES(100,1,2,'相機',200,'私人稱呼','returned','2024-01-01','2024-01-02',
                    '2024-01-03','2024-01-04','2024-01-04')
                """).then().block();
        var applicant = list(2, ListOrderQuery.Role.BORROWER, null);
        assertEquals(1, applicant.size());
        assertEquals("applicant", applicant.getFirst().borrowerDisplayName());
        assertNull(applicant.getFirst().borrowerRefId());
        var owner = list(1, ListOrderQuery.Role.LENDER, null);
        assertEquals(List.of("王小明", "私人稱呼"), owner.stream().map(ListedOrder::borrowerDisplayName).toList());
        var history = new R2dbcLoanHistory(db);
        var page = new PageSpec(0, 10);
        assertEquals("私人稱呼", history.forLender(ItemId.of(100), LenderId.of(1), page)
                .block().getLast().borrowerName());
        assertTrue(history.forLender(ItemId.of(100), LenderId.of(2), page).block().isEmpty());
    }

    @Test
    void httpBackfillReplaysWithActualReturnAndClosesOnce() {
        var http = WebTestClient.bindToController(
                new CreateManualLoanController(service, new CreateManualLoanWebMapper(ids)))
                .controllerAdvice(new GlobalExceptionHandler()).build();
        var start = Instant.parse("2025-01-01T00:00:00Z");
        var end = start.plusSeconds(3600);
        var request = new CreateManualLoanRequest(ids.encode(Resource.ITEM, 100),
                ids.encode(Resource.BORROWER, 200), start, end, null);
        for (int i = 0; i < 2; i++) {
            http.post().uri("/api/v1/orders/manual").header("Idempotency-Key", "history")
                    .bodyValue(request).exchange().expectStatus().isCreated().expectBody()
                    .jsonPath("$.data.status").isEqualTo("returned")
                    .jsonPath("$.data.returnedAt").isEqualTo(end.toString());
        }
        assertThrows(IdempotencyConflictException.class, () -> service.execute(new CreateManualLoanCommand(
                "history", ItemId.of(100), BorrowerRefId.of(200), start, end.plusSeconds(1), null)).block());
        assertSingleWrite();
        assertEquals(end, list(1, ListOrderQuery.Role.LENDER, "returned").getFirst().returnedAt());
        assertTrue(db.sql("SELECT closed_at = returned_at AND created_at > returned_at FROM app_order.loan_records")
                .map((row, meta) -> row.get(0, Boolean.class)).one().block());
        http.post().uri("/api/v1/orders/manual").header("Idempotency-Key", "missing")
                .bodyValue(new CreateManualLoanRequest(request.itemId(), request.borrowerId(), null, end, null))
                .exchange().expectStatus().isBadRequest();
    }

    private CreateManualLoanCommand interval(String key, int start, Integer end) {
        return new CreateManualLoanCommand(key, ItemId.of(100), BorrowerRefId.of(200),
                Instant.ofEpochSecond(start), end == null ? null : Instant.ofEpochSecond(end), null);
    }

    @Test
    void historicalIntervalsCanTouchButCannotCrossActiveOrReturnedLoans() {
        assertTrue(service.execute(interval("active", 100, null)).block().isSuccess());
        assertTrue(service.execute(interval("later", 60, 100)).block().isSuccess());
        assertTrue(service.execute(interval("earlier", 20, 60)).block().isSuccess());
        for (var command : List.of(interval("activeOverlap", 101, 120),
                interval("inside", 30, 40), interval("enclosing", 10, 70),
                interval("partial", 10, 30), interval("open", 10, null))) {
            var result = service.execute(command).block();
            assertEquals(command.returnedAt() == null ? CreateManualLoanDomainError.ACTIVE_LOAN_EXISTS
                    : CreateManualLoanDomainError.HISTORY_OVERLAP, result.match(v -> "", code -> code));
        }
        assertEquals(1, list(1, ListOrderQuery.Role.LENDER, "borrowed").size());
        assertEquals(2, list(1, ListOrderQuery.Role.LENDER, "returned").size());
    }

    @Test
    void replaysReceiptWrittenBeforeReturnedAtWasAdded() {
        record LegacyPayload(long itemId, long borrowerResult, Instant borrowedAt, String note) {}
        var json = JsonMapper.builder().build();
        var original = command("legacy", "note");
        assertArrayEquals(json.writeValueAsBytes(new LegacyPayload(100, 200, null, "note")),
                json.writeValueAsBytes(CreateManualLoanPayload.from(original)));

        var first = service.execute(original).block();
        assertTrue(first.isSuccess());
        db.sql("UPDATE app_platform.idempotency_records SET response_body = response_body - 'returnedAt'")
                .then().block();
        assertEquals(first, service.execute(original).block());
        assertSingleWrite();
    }
}
