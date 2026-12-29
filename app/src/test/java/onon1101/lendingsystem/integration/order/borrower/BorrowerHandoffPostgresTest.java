package onon1101.lendingsystem.integration.order.borrower;

import onon1101.lendingsystem.integration.order.item.LoanItemLockerAdapter;
import onon1101.lendingsystem.item.lock.R2dbcLockItem;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.r2dbc.spi.ConnectionFactories;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.borrower.resolve.*;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.integration.borrower.user.BorrowerAccountReaderAdapter;
import onon1101.lendingsystem.order.borrow.*;
import onon1101.lendingsystem.user.lookup.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

// Run against a disposable local PostgreSQL database using the postgres account.
@EnabledIfEnvironmentVariable(named = "BORROW_TEST_PG_PORT", matches = "[0-9]+")
class BorrowerHandoffPostgresTest {
    @Test
    void migratesAndResolvesBorrowersAtomically() throws Exception {
        String database = "handoff_" + UUID.randomUUID().toString().replace("-", "");
        String server = "127.0.0.1:" + System.getenv("BORROW_TEST_PG_PORT") + "/";
        String password = System.getenv("BORROW_TEST_PG_PASSWORD");
        // V7 owns several fixed schemas, so isolate the test in a disposable database.
        try (var admin = DriverManager.getConnection("jdbc:postgresql://" + server + "postgres",
                "postgres", password); var statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
            try {
                verifyHandoff(server + database, password);
            } finally {
                statement.execute("DROP DATABASE " + database + " WITH (FORCE)");
            }
        }
    }

    private void verifyHandoff(String server, String password) {
        var config = Flyway.configure().dataSource("jdbc:postgresql://" + server, "postgres", password);
        config.target("4").load().migrate();
        var factory = ConnectionFactories.get(io.r2dbc.spi.ConnectionFactoryOptions
                .parse("r2dbc:postgresql://postgres@" + server)
                .mutate().option(io.r2dbc.spi.ConnectionFactoryOptions.PASSWORD, password).build());
        var db = DatabaseClient.create(factory);
        db.sql("""
                INSERT INTO users(username,email)
                SELECT 'user'||n, 'u'||n||'@example.com' FROM generate_series(1,4) n
                """).then().block();
        db.sql("""
                INSERT INTO items(owner_id,name)
                SELECT 1, 'item'||n FROM generate_series(1,5) n
                """).then().block();
        db.sql("""
                INSERT INTO loan_records(item_id,lender_id,borrower_id,item_name_snapshot,status,approved_at)
                VALUES (1,1,2,'a','approved',now()), (2,1,2,'b','approved',now()),
                       (3,1,3,'c','approved',now()), (4,1,4,'d','approved',now()),
                       (5,1,2,'e','approved',now())
                """).then().block();
        db.sql("UPDATE loan_records SET status='borrowed', borrowed_at=now() WHERE id=4").then().block();
        config.target("6").load().migrate();
        var before = tableIds(db);
        var flyway = config.target("7").load();
        flyway.migrate();
        flyway.validate();
        assertEquals(0, flyway.migrate().migrationsExecuted);
        var after = tableIds(db);
        assertEquals(13, before.size());
        assertEquals(13, after.size());
        for (String table : new String[]{
                "app_user.users", "app_auth.user_auth_identities", "app_auth.user_password_credentials",
                "app_auth.roles", "app_auth.permissions", "app_auth.user_roles", "app_auth.role_permissions",
                "app_item.items", "app_item.item_media", "app_order.loan_records", "app_order.loan_media",
                "app_borrower.borrowers", "app_platform.idempotency_records"
        }) {
            String original = "public" + table.substring(table.indexOf('.'));
            assertNotNull(before.get(original), original);
            assertEquals(before.get(original), after.get(table), table);
        }
        assertEquals("user4", snapshot(db, 4));

        var names = new BorrowerAccountReaderAdapter(new LookupUserService(new R2dbcLookupUserReader(db)));
        var resolver = new BorrowerResolverAdapter(new ResolveBorrowerService(
                new R2dbcResolveBorrowerRepository(db), names, Instant::now));
        var ids = mock(ExternalIdCodec.class);
        when(ids.decode(eq(ExternalIdCodec.Resource.LOAN), anyString()))
                .thenAnswer(call -> Long.parseLong(call.getArgument(1, String.class)));
        var reader = new R2dbcBorrowOrderReader(db, ids, new LoanItemLockerAdapter(new R2dbcLockItem(db)));
        var tx = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        var actor = new CurrentUserContext(1, "owner", "user1", "u1@example.com", "active");
        var service = new BorrowOrderService(reader, new R2dbcBorrowOrderWriter(db, new onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter(
                new onon1101.lendingsystem.item.loanState.R2dbcItemLoanState(db))),
                resolver, permission -> Mono.just(actor), Instant::now, tx);
        var results = Mono.zip(service.borrow(new BorrowOrderCommand("1")),
                service.borrow(new BorrowOrderCommand("2"))).block();
        assertNotNull(results);
        assertTrue(results.getT1().isSuccess());
        assertTrue(results.getT2().isSuccess());
        assertEquals(1L, count(db, 2));
        db.sql("UPDATE app_borrower.borrowers SET display_name='小明' WHERE user_id=2").then().block();
        assertTrue(service.borrow(new BorrowOrderCommand("5")).block().isSuccess());
        assertEquals("小明", snapshot(db, 5));
        assertEquals("user2", snapshot(db, 1));
        assertEquals("user2", snapshot(db, 2));

        var failed = new BorrowOrderService(reader, change -> Mono.just(false),
                resolver, permission -> Mono.just(actor), Instant::now, tx);
        assertFalse(failed.borrow(new BorrowOrderCommand("3")).block().isSuccess());
        assertEquals(0L, count(db, 3));
    }

    private Map<String, Long> tableIds(DatabaseClient db) {
        return db.sql("""
                SELECT n.nspname || '.' || c.relname, c.oid::bigint
                FROM pg_catalog.pg_class c
                JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
                WHERE c.relkind = 'r' AND c.relname <> 'flyway_schema_history'
                    AND (n.nspname = 'public' OR left(n.nspname, 4) = 'app_')
                """)
                .map((row, meta) -> Map.entry(row.get(0, String.class), row.get(1, Long.class)))
                .all().collectMap(Map.Entry::getKey, Map.Entry::getValue).block();
    }

    private String snapshot(DatabaseClient db, long id) {
        return db.sql("SELECT borrower_name_snapshot FROM app_order.loan_records WHERE id=:id")
                .bind("id", id).map((row, meta) -> row.get(0, String.class)).one().block();
    }

    private long count(DatabaseClient db, long id) {
        return db.sql("SELECT count(*) FROM app_borrower.borrowers WHERE owner_id=1 AND user_id=:id")
                .bind("id", id).map((row, meta) -> row.get(0, Long.class)).one().block();
    }
}
