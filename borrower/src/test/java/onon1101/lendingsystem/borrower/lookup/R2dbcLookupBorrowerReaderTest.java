package onon1101.lendingsystem.borrower.lookup;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.connection.SingleConnectionFactory;
import org.springframework.r2dbc.core.DatabaseClient;

class R2dbcLookupBorrowerReaderTest {
    private final SingleConnectionFactory factory = new SingleConnectionFactory(
            "r2dbc:h2:mem:///" + UUID.randomUUID() + ";MODE=PostgreSQL", true);
    private final DatabaseClient db = DatabaseClient.create(factory);
    private final R2dbcLookupBorrowerReader reader = new R2dbcLookupBorrowerReader(db);
    private final OwnerId owner = OwnerId.of(1);

    @BeforeEach
    void setUp() {
        db.sql("CREATE SCHEMA app_borrower").then().block();
        db.sql("""
                CREATE TABLE app_borrower.borrowers (
                    id BIGINT PRIMARY KEY, owner_id BIGINT NOT NULL,
                    user_id BIGINT, display_name VARCHAR(100) NOT NULL,
                    UNIQUE (owner_id, user_id)
                )
                """).then().block();
        db.sql("""
                INSERT INTO app_borrower.borrowers (id, owner_id, user_id, display_name) VALUES
                    (101, 1, NULL, '小明'), (102, 1, 2, '公司同事大衛'),
                    (103, 3, NULL, '王叔叔'), (104, 1, NULL, '小明')
                """).then().block();
    }

    @AfterEach
    void closeConnection() {
        factory.destroy();
    }

    private LookupBorrowerResult lookup(long id) {
        return reader.findByOwnerAndId(owner, BorrowerId.of(id)).blockOptional().orElseThrow();
    }

    @Test
    void returnsUnlinkedBorrower() {
        var result = lookup(101);
        assertEquals(BorrowerId.of(101), result.borrowerId());
        assertEquals("小明", result.displayName().value());
    }

    @Test
    void returnsLinkedBorrowerWithAlias() {
        var result = lookup(102);
        assertEquals(BorrowerId.of(102), result.borrowerId());
        assertEquals("公司同事大衛", result.displayName().value());
    }

    @Test
    void hidesOtherOwnersBorrower() {
        assertTrue(reader.findByOwnerAndId(owner, BorrowerId.of(103)).blockOptional().isEmpty());
    }

    @Test
    void missingBorrowerReturnsEmpty() {
        assertTrue(reader.findByOwnerAndId(owner, BorrowerId.of(999)).blockOptional().isEmpty());
    }

    @Test
    void distinguishesDuplicatesById() {
        var first = lookup(101);
        var second = lookup(104);
        assertEquals(first.displayName(), second.displayName());
        assertNotEquals(first.borrowerId(), second.borrowerId());
    }

    @Test
    void returnsLatestName() {
        db.sql("UPDATE app_borrower.borrowers SET display_name='前同事大衛' WHERE id=102").then().block();
        assertEquals("前同事大衛", lookup(102).displayName().value());
    }

    @Test
    void lookupDoesNotCreateBorrower() {
        reader.findByOwnerAndId(owner, BorrowerId.of(999)).block();
        Long count = db.sql("SELECT COUNT(*) FROM app_borrower.borrowers")
                .map((row, meta) -> row.get(0, Long.class)).one().block();
        assertEquals(4L, count);
    }
}
