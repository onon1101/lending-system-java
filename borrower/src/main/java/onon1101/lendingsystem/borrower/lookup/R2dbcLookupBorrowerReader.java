package onon1101.lendingsystem.borrower.lookup;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.util.Objects;

@Repository
public class R2dbcLookupBorrowerReader implements LookupBorrowerReader {

    private static final String SELECT_BORROWER = """

            SELECT
                id,
                display_name
            FROM app_borrower.borrowers
            WHERE owner_id = :ownerId
                AND id = :borrowerId;
            """;

    private final DatabaseClient databaseClient;

    public R2dbcLookupBorrowerReader(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<LookupBorrowerResult> findByOwnerAndId(OwnerId ownerId,
                                                       BorrowerId borrowerId) {
        return databaseClient
                .sql(SELECT_BORROWER)
                .bind("ownerId", ownerId.value())
                .bind("borrowerId", borrowerId.value())
                .map(((row, metadata) -> new LookupBorrowerResult(BorrowerId.of(
                        Objects.requireNonNull(row.get("id", Long.class))),
                        BorrowerDisplayName.of(
                                row.get("display_name", String.class)))))
                .one();
    }
}
