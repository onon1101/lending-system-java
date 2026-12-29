package onon1101.lendingsystem.integration.order.manual;

import onon1101.lendingsystem.integration.order.item.LoanItemLockerAdapter;
import onon1101.lendingsystem.item.lock.R2dbcLockItem;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Map;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration;
import onon1101.lendingsystem.order.list.*;
import onon1101.lendingsystem.order.returnOrder.*;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.r2dbc.connection.SingleConnectionFactory;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.ManualLoanConflict;
import onon1101.lendingsystem.order.manual.R2dbcManualLoanReader;
import onon1101.lendingsystem.order.manual.R2dbcManualLoanWriter;
import onon1101.lendingsystem.order.manual.port.ManualLoanReader;
import onon1101.lendingsystem.order.manual.port.ManualLoanWriter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class ManualLoanPersistenceTest {
    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant START = Instant.parse("2026-12-15T10:00:00Z");
    private static final ItemId ITEM = ItemId.of(100);
    private static final LenderId OWNER = LenderId.of(1);

    private SingleConnectionFactory factory;
    private ExternalIdCodec ids;
    private DatabaseClient db;
    private ManualLoanReader reader;
    private ManualLoanWriter writer;
    private TransactionalOperator tx;

    @BeforeEach
    void setUp() throws Exception {
        ids = new ExternalIdConfiguration().externalIdCodec(java.util.Base64.getEncoder().encodeToString(new byte[64]));
        factory = new SingleConnectionFactory("r2dbc:h2:mem:///manual_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", true);
        db = DatabaseClient.create(factory);
        reader = new R2dbcManualLoanReader(db, new LoanItemLockerAdapter(new R2dbcLockItem(db)));
        writer = new R2dbcManualLoanWriter(db, new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        tx = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql"))
                .populate(factory)
                .then(db.sql("""
                        INSERT INTO app_user.users (id, username, email) VALUES
                            (1, 'owner', 'owner@example.com'), (2, 'user2', 'user2@example.com')
                        """).then())
                .then(db.sql("INSERT INTO app_item.items (id, owner_id, name) VALUES (100, 1, '相機')").then())
                .then(db.sql("""
                        INSERT INTO app_borrower.borrowers (id, owner_id, display_name) VALUES
                            (200, 1, '王小明'), (201, 2, '其他借閱者')
                        """).then())
                .block();
    }

    @AfterEach
    void tearDown() {
        if (factory != null) {
            factory.destroy();
        }
    }

    @Test
    void locksOwnedItem() {
        StepVerifier.create(reader.lockOwnedItem(ITEM, OWNER).as(tx::transactional))
                .assertNext(item -> {
                    assertEquals(ITEM, item.itemId());
                    assertTrue(item.belongsTo(OWNER));
                    assertEquals("相機", item.nameSnapshot().value());
                    assertTrue(item.canBeBorrowed());
                }).verifyComplete();
    }

    @Test
    void missingItem() {
        StepVerifier.create(reader.lockOwnedItem(ItemId.of(999), OWNER).as(tx::transactional))
                .verifyComplete();
    }

    @Test
    void anotherOwner() {
        StepVerifier.create(reader.lockOwnedItem(ITEM, LenderId.of(2)).as(tx::transactional))
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(strings = {"unavailable", "archived"})
    void unavailableItem(String status) {
        StepVerifier.create(db.sql("UPDATE app_item.items SET status = :status WHERE id = 100")
                        .bind("status", status).then().then(reader.lockOwnedItem(ITEM, OWNER))
                        .as(tx::transactional))
                .assertNext(item -> assertFalse(item.canBeBorrowed()))
                .verifyComplete();
    }

    private ManualLoan loan(long ref) {
        return ManualLoan.create(ITEM, OWNER, OWNER,
                new BorrowerReference(BorrowerRefId.of(ref), BorrowerNameSnapshot.of("王小明")),
                ItemNameSnapshot.of("相機"), LoanNote.of("含電池及充電器"),
                BorrowedAt.of(START, NOW), null, NOW);
    }

    @Test
    void historicalLoanCanEndExactlyWhenTheNextLoanStarts() {
        var before = START.minusSeconds(60);
        var start = BorrowedAt.of(before, NOW);
        var adjacent = ReturnedAt.of(START, before, NOW);
        var overlap = ReturnedAt.of(START.plusSeconds(1), before, NOW);
        StepVerifier.create(reader.lockOwnedItem(ITEM, OWNER)
                        .flatMap(item -> insert())
                        .thenMany(reactor.core.publisher.Flux.concat(
                                reader.findConflict(ITEM, start, adjacent),
                                reader.findConflict(ITEM, start, overlap)))
                        .as(tx::transactional))
                .expectNext(ManualLoanConflict.NONE, ManualLoanConflict.HISTORY_OVERLAP)
                .verifyComplete();
    }

    private Mono<Long> insert() {
        return writer.insert(loan(200));
    }

    private Mono<Void> request(String status) {
        var sql = db.sql("""
                INSERT INTO app_order.loan_records (item_id, lender_id, borrower_id, item_name_snapshot,
                    source, status, requested_at, approved_at)
                VALUES (100, 1, 2, '相機', 'request', :status, :requested, :approved)
                """).bind("status", status)
                .bind("requested", START.minusSeconds(3600).atOffset(ZoneOffset.UTC));
        return ("approved".equals(status)
                ? sql.bind("approved", START.atOffset(ZoneOffset.UTC))
                : sql.bindNull("approved", OffsetDateTime.class)).then();
    }

    private Mono<Void> returned(Instant end) {
        return db.sql("""
                INSERT INTO app_order.loan_records (item_id, lender_id, borrower_id, borrower_ref_id,
                    borrower_name_snapshot, item_name_snapshot, source, status,
                    requested_at, approved_at, borrowed_at, returned_at, closed_at)
                VALUES (100, 1, NULL, 200, '王小明', '相機', 'manual', 'returned',
                    NULL, NULL, :start, :endTime, :closed)
                """).bind("start", end.minusSeconds(7200).atOffset(ZoneOffset.UTC))
                .bind("endTime", end.atOffset(ZoneOffset.UTC))
                .bind("closed", end.atOffset(ZoneOffset.UTC)).then();
    }

    private void checkConflict(Mono<?> setup, ManualLoanConflict expected) {
        StepVerifier.create(setup.then(reader.lockOwnedItem(ITEM, OWNER))
                        .flatMap(item -> reader.findConflict(item.itemId(), BorrowedAt.of(START, NOW), null))
                        .as(tx::transactional))
                .expectNext(expected).verifyComplete();
    }

    @Test
    void noLoan() {
        checkConflict(Mono.empty(), ManualLoanConflict.NONE);
    }

    @Test
    void activeBorrowed() {
        checkConflict(insert(), ManualLoanConflict.ACTIVE_LOAN);
    }

    @Test
    void approvedRequest() {
        checkConflict(request("approved"), ManualLoanConflict.ACTIVE_LOAN);
    }

    @Test
    void pendingAllowed() {
        checkConflict(request("pending"), ManualLoanConflict.NONE);
    }

    @Test
    void historyOverlap() {
        checkConflict(returned(START.plusSeconds(3600)), ManualLoanConflict.HISTORY_OVERLAP);
    }

    @Test
    void exactReturnAllowed() {
        checkConflict(returned(START), ManualLoanConflict.NONE);
    }

    @Test
    void afterReturnAllowed() {
        checkConflict(returned(START.minusSeconds(1)), ManualLoanConflict.NONE);
    }

    @Test
    void generatesId() {
        StepVerifier.create(insert()).assertNext(id -> assertTrue(id > 0)).verifyComplete();
    }

    private Mono<Void> verifyStored(long id) {
        return db.sql("SELECT * FROM app_order.loan_records WHERE id = :id").bind("id", id)
                .map((row, metadata) -> {
                    assertEquals(100L, row.get("item_id", Long.class));
                    assertEquals(1L, row.get("lender_id", Long.class));
                    assertEquals(200L, row.get("borrower_ref_id", Long.class));
                    assertEquals("王小明", row.get("borrower_name_snapshot"));
                    assertEquals("相機", row.get("item_name_snapshot"));
                    assertEquals("manual", row.get("source"));
                    assertEquals("borrowed", row.get("status"));
                    assertEquals("", row.get("request_note"));
                    assertEquals("含電池及充電器", row.get("manual_note"));
                    for (String field : new String[]{"borrower_id", "requested_at", "approved_at",
                            "returned_at", "closed_at", "planned_borrow_date", "planned_return_date"}) {
                        assertNull(row.get(field), field);
                    }
                    assertEquals(START, row.get("borrowed_at", OffsetDateTime.class).toInstant());
                    assertEquals(NOW, row.get("created_at", OffsetDateTime.class).toInstant());
                    assertEquals(NOW, row.get("updated_at", OffsetDateTime.class).toInstant());
                    assertEquals(0L, row.get("version", Long.class));
                    return id;
                }).one().single().then();
    }

    @Test
    void persistsAllFields() {
        StepVerifier.create(insert().flatMap(this::verifyStored)).verifyComplete();
    }

    @Test
    void preservesBorrowerName() {
        StepVerifier.create(insert().flatMap(id ->
                db.sql("UPDATE app_borrower.borrowers SET display_name = '王大明' WHERE id = 200")
                        .then().then(verifyStored(id)))).verifyComplete();
    }

    @Test
    void preservesItemName() {
        StepVerifier.create(insert().flatMap(id ->
                db.sql("UPDATE app_item.items SET name = '新相機' WHERE id = 100")
                        .then().then(verifyStored(id)))).verifyComplete();
    }

    @Test
    void linkedBorrowerHasNoApplicant() {
        StepVerifier.create(db.sql("UPDATE app_borrower.borrowers SET user_id = 2 WHERE id = 200")
                .then().then(insert()).flatMap(this::verifyStored)).verifyComplete();
    }

    @Test
    void rejectsDuplicateActiveLoan() {
        StepVerifier.create(insert().then(insert()))
                .expectError(DataIntegrityViolationException.class).verify();
    }

    @Test
    void rejectsOtherOwnersBorrower() {
        StepVerifier.create(writer.insert(loan(201)))
                .expectError(DataIntegrityViolationException.class).verify();
    }

    @Test
    void rollsBackInsert() {
        var failure = new IllegalStateException("Simulated failure");
        StepVerifier.create(reader.lockOwnedItem(ITEM, OWNER).flatMap(item -> insert())
                        .flatMap(id -> Mono.error(failure)).as(tx::transactional))
                .expectErrorMatches(error -> error == failure).verify();
        StepVerifier.create(db.sql("SELECT COUNT(*) FROM app_order.loan_records")
                        .map((row, metadata) -> row.get(0, Long.class)).one())
                .expectNext(0L).verifyComplete();
    }

    @Test
    void rejectsManualNoteOnRequest() {
        StepVerifier.create(request("pending").then(
                        db.sql("UPDATE app_order.loan_records SET manual_note = 'invalid' WHERE source = 'request'").then()))
                .expectError(DataIntegrityViolationException.class).verify();
    }

    private java.util.List<ListedOrder> orders(long actor, ListOrderQuery.Role role, String status) {
        var query = new ListOrderQuery(role, status, new PageSpec(0, 10));
        return new R2dbcListOrderReader(db, ids, keys -> Mono.just(Map.of(1L, "owner", 2L, "user2")))
                .findForUser(actor, query).collectList().block();
    }

    @Test
    void lenderSeesManualSnapshotsAfterRename() {
        insert().then(db.sql("UPDATE app_borrower.borrowers SET display_name = '新名稱'").then())
                .then(db.sql("UPDATE app_item.items SET name = '新物品'").then()).block();
        var order = orders(1, ListOrderQuery.Role.LENDER, "borrowed").getFirst();
        assertEquals("manual", order.source());
        assertEquals("王小明", order.borrowerDisplayName());
        assertEquals("相機", order.itemName());
        assertNull(order.borrowerId());
        assertNull(order.borrowerUsername());
        assertNull(order.requestedAt());
        assertEquals(START, order.borrowedAt());
        assertEquals(NOW, order.createdAt());
        assertEquals(ids.encode(ExternalIdCodec.Resource.BORROWER, 200), order.borrowerRefId());
        assertTrue(orders(1, ListOrderQuery.Role.LENDER, "returned").isEmpty());
        assertTrue(orders(2, ListOrderQuery.Role.LENDER, null).isEmpty());
    }

    @Test
    void linkingDoesNotMakeManualLoanAnApplication() {
        insert().block();
        assertTrue(orders(2, ListOrderQuery.Role.BORROWER, null).isEmpty());
        db.sql("UPDATE app_borrower.borrowers SET user_id = 2 WHERE id = 200").then().block();
        assertTrue(orders(2, ListOrderQuery.Role.BORROWER, null).isEmpty());
        request("pending").block();
        var rows = orders(2, ListOrderQuery.Role.BORROWER, null);
        assertEquals(1, rows.size());
        assertEquals("request", rows.getFirst().source());
        assertEquals("user2", rows.getFirst().borrowerDisplayName());
        assertNotNull(rows.getFirst().requestedAt());
        assertNull(rows.getFirst().borrowerRefId());
    }

    @Test
    void locksManualLoanForReturnWithoutRequestTime() {
        var returns = new R2dbcReturnOrderReader(db, ids, new LoanItemLockerAdapter(new R2dbcLockItem(db)));
        var token = ids.encode(ExternalIdCodec.Resource.LOAN, insert().block());
        StepVerifier.create(returns.lockItemForOrder(token, 1)
                        .flatMap(item -> returns.findOrderForUpdate(token, 1, item.id())).as(tx::transactional))
                .assertNext(order -> {
                    assertEquals("borrowed", order.status());
                    assertEquals(START, order.borrowedAt());
                    assertEquals(NOW, order.updatedAt());
                }).verifyComplete();
    }

    @Test
    void onlyOwnerReturnsOnceAndReleasesAtExactBoundary() {
        var returns = new R2dbcReturnOrderWriter(db, new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        var id = insert().block();
        var end = NOW.plusSeconds(60);
        assertFalse(returns.returnOrder(id, 2, 100, end).block());
        assertTrue(returns.returnOrder(id, 1, 100, end).block());
        assertFalse(returns.returnOrder(id, 1, 100, end.plusSeconds(1)).block());
        var row = orders(1, ListOrderQuery.Role.LENDER, "returned").getFirst();
        assertEquals("王小明", row.borrowerDisplayName());
        assertEquals(end, row.returnedAt());
        assertEquals(START, row.borrowedAt());
        assertEquals(1L, db.sql("""
                SELECT version FROM app_order.loan_records
                WHERE closed_at = returned_at AND borrower_id IS NULL AND requested_at IS NULL
                """).map((r, m) -> r.get(0, Long.class)).one().block());
        assertEquals(ManualLoanConflict.NONE, reader.lockOwnedItem(ITEM, OWNER)
                .flatMap(item -> reader.findConflict(item.itemId(), BorrowedAt.now(end), null))
                .as(tx::transactional).block());
    }
    @ParameterizedTest
    @ValueSource(strings = {"available", "unavailable"})
    void itemStatusTracksLoanAndRestoresItsOriginalSetting(String original) {
        db.sql("UPDATE app_item.items SET status = :status WHERE id = 100")
                .bind("status", original).then().block();
        var id = insert().as(tx::transactional).block();
        assertEquals("borrowed", itemStatus());
        assertReadStatuses("BORROWED");
        assertEquals(original, db.sql("SELECT status_before_borrow FROM app_item.items WHERE id = 100")
                .map((row, meta) -> row.get(0, String.class)).one().block());
        var returns = new R2dbcReturnOrderWriter(db,
                new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                        new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        assertTrue(returns.returnOrder(id, 1, 100, NOW.plusSeconds(1)).as(tx::transactional).block());
        assertEquals(original, itemStatus());
        assertReadStatuses(original.toUpperCase(java.util.Locale.ROOT));
    }

    @Test
    void completedHistoricalLoanDoesNotChangeTheCurrentItemStatus() {
        var history = ManualLoan.create(ITEM, OWNER, OWNER,
                new BorrowerReference(BorrowerRefId.of(200), BorrowerNameSnapshot.of("王小明")),
                ItemNameSnapshot.of("相機"), LoanNote.of(""), BorrowedAt.of(START, NOW),
                ReturnedAt.of(START.plusSeconds(10), START, NOW), NOW);
        writer.insert(history).as(tx::transactional).block();
        assertEquals("available", itemStatus());
    }

    @Test
    void itemUpdateFailureRollsBackTheLoanInsert() {
        db.sql("UPDATE app_item.items SET status = 'archived' WHERE id = 100").then().block();
        assertThrows(IllegalStateException.class, () -> insert().as(tx::transactional).block());
        assertEquals(0L, db.sql("SELECT COUNT(*) FROM app_order.loan_records")
                .map((row, meta) -> row.get(0, Long.class)).one().block());
        assertEquals("archived", itemStatus());
    }

    private String itemStatus() {
        return db.sql("SELECT status FROM app_item.items WHERE id = 100")
                .map((row, meta) -> row.get(0, String.class)).one().block();
    }

    private void assertReadStatuses(String expected) {
        onon1101.lendingsystem.item.query.ItemOwnerReader owners = values ->
                Mono.just(java.util.Map.of(1L, new onon1101.lendingsystem.item.query.ItemOwnerReader.Owner("owner", true)));
        var shared = new onon1101.lendingsystem.item.query.R2dbcVisibleItemReader(db, ids, owners);
        var visible = shared.findVisibleItem(ids.encode(ExternalIdCodec.Resource.ITEM, 100), 1).block();
        var detail = onon1101.lendingsystem.item.retrieve.RetrieveItemResponse.from(
                onon1101.lendingsystem.item.retrieve.RetrieveItemResult.from(
                        onon1101.lendingsystem.item.retrieve.RetrievedItem.from(visible)));
        assertEquals(expected, detail.availability().name());
        var listed = shared.findVisibleItems(1, new PageSpec(0, 20)).blockFirst();
        assertEquals(expected, onon1101.lendingsystem.item.list.ListItemResponse.ItemResponse.from(
                onon1101.lendingsystem.item.list.ListedItem.from(listed)).availability().name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"available", "unavailable"})
    void migrationReconcilesExistingUnreturnedLoans(String original) throws Exception {
        insert().as(tx::transactional).block();
        // Recreate the pre-migration state: loan exists but item still has its original setting.
        db.sql("UPDATE app_item.items SET status = :status, status_before_borrow = NULL WHERE id = 100")
                .bind("status", original).then().block();
        db.sql("ALTER TABLE app_item.items DROP COLUMN status_before_borrow").then().block();
        db.sql("ALTER TABLE app_item.items DROP CONSTRAINT ck_items_status").then().block();
        db.sql("ALTER TABLE app_item.items ADD CONSTRAINT ck_items_status CHECK (status IN ('available', 'unavailable', 'archived'))")
                .then().block();
        String sql = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/resources/db/migration/V11__track_borrowed_item_status.sql"));
        for (String statement : sql.split(";")) {
            if (!statement.isBlank()) db.sql(statement).then().block();
        }
        assertEquals("borrowed", itemStatus());
        assertEquals(original, db.sql("SELECT status_before_borrow FROM app_item.items WHERE id = 100")
                .map((row, meta) -> row.get(0, String.class)).one().block());
    }

    @Test
    void requestedBorrowAlsoSynchronizesTheItemStatus() {
        db.sql("UPDATE app_borrower.borrowers SET user_id = 2 WHERE id = 200").then().block();
        request("approved").block();
        db.sql("UPDATE app_order.loan_records SET created_at = :created, updated_at = :updated")
                .bind("created", START.minusSeconds(7200).atOffset(ZoneOffset.UTC))
                .bind("updated", START.atOffset(ZoneOffset.UTC)).then().block();
        var id = db.sql("SELECT id FROM app_order.loan_records").map((row, meta) -> row.get(0, Long.class))
                .one().block();
        var borrowing = new onon1101.lendingsystem.order.borrow.R2dbcBorrowOrderWriter(db,
                new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                        new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        var transition = new onon1101.lendingsystem.order.borrow.BorrowOrderWriter.BorrowTransition(
                id, OWNER, 100, onon1101.lendingsystem.order.domain.BorrowerUserId.of(2),
                BorrowerRefId.of(200), BorrowerNameSnapshot.of("王小明"), NOW);
        assertTrue(borrowing.borrow(transition).as(tx::transactional).block());
        assertEquals("borrowed", itemStatus());
        assertReadStatuses("BORROWED");
    }

    @Test
    void returningSoldItemNeverRestoresAvailability() {
        var id = insert().as(tx::transactional).block();
        db.sql("UPDATE app_item.items SET status = 'sold', status_before_borrow = NULL WHERE id = 100")
                .then().block();
        var returns = new R2dbcReturnOrderWriter(db,
                new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                        new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db)));
        assertTrue(returns.returnOrder(id, 1, 100, NOW.plusSeconds(1)).as(tx::transactional).block());
        assertEquals("sold", itemStatus());
        assertReadStatuses("SOLD");
    }

}
