package onon1101.lendingsystem.order.borrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.springframework.dao.DataIntegrityViolationException;
import onon1101.lendingsystem.order.domain.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.connection.SingleConnectionFactory;
import org.springframework.r2dbc.core.DatabaseClient;

class R2dbcBorrowOrderWriterTests {
    private DatabaseClient database;
    private SingleConnectionFactory connectionFactory;
    private R2dbcBorrowOrderWriter writer;
    private final Instant now = Instant.parse("2026-10-13T04:00:00Z");

    @BeforeEach
    void setUp() {
        connectionFactory =
                new SingleConnectionFactory("r2dbc:h2:mem:///" + UUID.randomUUID(), true);
        database = DatabaseClient.create(connectionFactory);
        writer = new R2dbcBorrowOrderWriter(database, new onon1101.lendingsystem.order.port.LoanItemStateWriter() {
            public reactor.core.publisher.Mono<Void> markBorrowed(long id, long owner, Instant at) {
                return reactor.core.publisher.Mono.empty();
            }
            public reactor.core.publisher.Mono<Void> restoreAfterReturn(long id, long owner, Instant at) {
                return reactor.core.publisher.Mono.empty();
            }
        });
        database.sql("CREATE SCHEMA app_borrower").then().block();
        database.sql("CREATE SCHEMA app_order").then().block();
        database.sql("""
                CREATE TABLE app_borrower.borrowers (
                    id BIGINT PRIMARY KEY, owner_id BIGINT, user_id BIGINT, display_name VARCHAR(100),
                    UNIQUE(owner_id, id), UNIQUE(owner_id, id, user_id))
                """).then().block();
        database.sql("""
                INSERT INTO app_borrower.borrowers VALUES
                    (101,10,11,'大衛'),(102,10,12,'小明'),(103,99,11,'其他名單')
                """).then().block();
        database.sql(
                        """
                CREATE TABLE app_order.loan_records (
                    id BIGINT PRIMARY KEY, item_id BIGINT, lender_id BIGINT, borrower_id BIGINT,
                    status VARCHAR(20) CHECK (status IN ('pending','approved','borrowed','returned','rejected','cancelled')),
                    closed_at TIMESTAMP WITH TIME ZONE, borrowed_at TIMESTAMP WITH TIME ZONE,
                    returned_at TIMESTAMP WITH TIME ZONE, updated_at TIMESTAMP WITH TIME ZONE,
                    source VARCHAR(20) DEFAULT 'request',
                    borrower_ref_id BIGINT, borrower_name_snapshot VARCHAR(100),
                    version BIGINT,
                    FOREIGN KEY(lender_id, borrower_ref_id) REFERENCES app_borrower.borrowers(owner_id, id),
                    FOREIGN KEY(lender_id, borrower_ref_id, borrower_id) REFERENCES app_borrower.borrowers(owner_id, id, user_id)
                )
                """)
                .fetch()
                .rowsUpdated()
                .block();
        database.sql(
                        "INSERT INTO app_order.loan_records (id,item_id,lender_id,borrower_id,status,version) VALUES (30,20,10,11,'approved',0)")
                .fetch()
                .rowsUpdated()
                .block();
    }

    @AfterEach
    void closeConnection() {
        connectionFactory.destroy();
    }

    @Test
    void writesExpectedStatusTimeAndVersion() {
        assertTrue(writer.borrow(transition(10, 101)).block());
        database.sql("SELECT status, borrowed_at, borrower_ref_id, borrower_name_snapshot, version FROM app_order.loan_records WHERE id=30")
                .map(
                        (row, metadata) -> {
                            assertEquals("borrowed", row.get("status", String.class));
                            assertEquals(
                                    now, row.get("borrowed_at", OffsetDateTime.class).toInstant());
                            assertEquals(1L, row.get("version", Long.class));
                            assertEquals(101L, row.get("borrower_ref_id", Long.class));
                            assertEquals("大衛", row.get("borrower_name_snapshot", String.class));
                            return true;
                        })
                .one()
                .block();
    }

    @Test
    void wrongActorCannotWrite() {
        assertFalse(writer.borrow(transition(99, 101)).block());
    }

    @Test
    void cannotRepeatTransition() {
        assertTrue(writer.borrow(transition(10, 101)).block());
        assertFalse(writer.borrow(transition(10, 101)).block());
    }

    private BorrowOrderWriter.BorrowTransition transition(long owner, long ref) {
        return new BorrowOrderWriter.BorrowTransition(30, LenderId.of(owner), 20,
                BorrowerUserId.of(11), BorrowerRefId.of(ref), BorrowerNameSnapshot.of("大衛"), now);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(longs = {102, 103, 999})
    void rejectsWrongAccountOwnerOrUnknownReference(long ref) {
        assertThrows(DataIntegrityViolationException.class,
                () -> writer.borrow(transition(10, ref)).block());
    }

    @Test
    void rejectsPending() {
        database.sql("UPDATE app_order.loan_records SET status='pending'").then().block();
        assertFalse(writer.borrow(transition(10, 101)).block());
    }

    @Test
    void renameDoesNotChangeSnapshot() {
        assertTrue(writer.borrow(transition(10, 101)).block());
        database.sql("UPDATE app_borrower.borrowers SET display_name='新名稱'").then().block();
        assertEquals("大衛", database.sql("SELECT borrower_name_snapshot FROM app_order.loan_records")
                .map((row, metadata) -> row.get(0, String.class)).one().block());
    }
}
