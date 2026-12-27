package onon1101.lendingsystem.integration.order.borrower;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.r2dbc.spi.ConnectionFactories;
import java.time.Instant;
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
    void migratesAndResolvesBorrowersAtomically() {
        String schema = "handoff_" + UUID.randomUUID().toString().replace("-", "");
        String server = "127.0.0.1:" + System.getenv("BORROW_TEST_PG_PORT") + "/postgres";
        String password = System.getenv("BORROW_TEST_PG_PASSWORD");
        var config = Flyway.configure().dataSource("jdbc:postgresql://" + server, "postgres", password)
                .schemas(schema).defaultSchema(schema);
        config.target("4").load().migrate();
        var factory = ConnectionFactories.get(io.r2dbc.spi.ConnectionFactoryOptions
                .parse("r2dbc:postgresql://postgres@" + server + "?schema=" + schema)
                .mutate().option(io.r2dbc.spi.ConnectionFactoryOptions.PASSWORD, password).build());
        var db = DatabaseClient.create(factory);
        try {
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
            config.target("5").load().migrate();
            assertEquals("user4", snapshot(db, 4));

            var names = new BorrowerAccountReaderAdapter(new LookupUserService(new R2dbcLookupUserReader(db)));
            var resolver = new BorrowerResolverAdapter(new ResolveBorrowerService(
                    new R2dbcResolveBorrowerRepository(db), names, Instant::now));
            var ids = mock(ExternalIdCodec.class);
            when(ids.decode(eq(ExternalIdCodec.Resource.LOAN), anyString()))
                    .thenAnswer(call -> Long.parseLong(call.getArgument(1, String.class)));
            var reader = new R2dbcBorrowOrderReader(db, ids);
            var tx = TransactionalOperator.create(new R2dbcTransactionManager(factory));
            var actor = new CurrentUserContext(1, "owner", "user1", "u1@example.com", "active");
            var service = new BorrowOrderService(reader, new R2dbcBorrowOrderWriter(db),
                    resolver, permission -> Mono.just(actor), Instant::now, tx);
            var results = Mono.zip(service.borrow(new BorrowOrderCommand("1")),
                    service.borrow(new BorrowOrderCommand("2"))).block();
            assertNotNull(results);
            assertTrue(results.getT1().isSuccess());
            assertTrue(results.getT2().isSuccess());
            assertEquals(1L, count(db, 2));
            db.sql("UPDATE borrowers SET display_name='小明' WHERE user_id=2").then().block();
            assertTrue(service.borrow(new BorrowOrderCommand("5")).block().isSuccess());
            assertEquals("小明", snapshot(db, 5));
            assertEquals("user2", snapshot(db, 1));
            assertEquals("user2", snapshot(db, 2));

            var failed = new BorrowOrderService(reader, change -> Mono.just(false),
                    resolver, permission -> Mono.just(actor), Instant::now, tx);
            assertFalse(failed.borrow(new BorrowOrderCommand("3")).block().isSuccess());
            assertEquals(0L, count(db, 3));
        } finally {
            db.sql("DROP SCHEMA " + schema + " CASCADE").then().block();
        }
    }

    private String snapshot(DatabaseClient db, long id) {
        return db.sql("SELECT borrower_name_snapshot FROM loan_records WHERE id=:id")
                .bind("id", id).map((row, meta) -> row.get(0, String.class)).one().block();
    }

    private long count(DatabaseClient db, long id) {
        return db.sql("SELECT count(*) FROM borrowers WHERE owner_id=1 AND user_id=:id")
                .bind("id", id).map((row, meta) -> row.get(0, Long.class)).one().block();
    }
}
