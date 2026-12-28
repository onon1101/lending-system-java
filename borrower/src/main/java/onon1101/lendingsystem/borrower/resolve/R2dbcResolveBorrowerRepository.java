package onon1101.lendingsystem.borrower.resolve;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;

@Repository
public class R2dbcResolveBorrowerRepository
implements ResolveBorrowerRepository {

    private static final String SELECT_BORROWER = """
            SELECT
                id,
                display_name
            FROM app_borrower.borrowers
            WHERE owner_id = :ownerId
                AND user_id = :linkedUserId
            FOR UPDATE
            """;

    private static final String INSERT_BORROWER = """
            INSERT INTO app_borrower.borrowers (
                owner_id,
                user_id,
                display_name,
                created_at,
                updated_at
            )
            VALUES (
            :ownerId,
            :linkedUserId,
            :displayName,
            :createdAt,
            :updatedAt
            )
            ON CONFLICT (owner_id, user_id)
            DO NOTHING
            """;

    private final DatabaseClient databaseClient;

    public R2dbcResolveBorrowerRepository(
            DatabaseClient databaseClient
    ) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<ResolveBorrowerResult> findLinkedBorrower(OwnerId ownerId,
                                                          LinkedUserId linkedUserId) {
        return databaseClient
                .sql(SELECT_BORROWER)
                .bind("ownerId", ownerId.value())
                .bind("linkedUserId", linkedUserId.value())
                .map((row, metadata) -> new ResolveBorrowerResult(
                        BorrowerId.of(Objects.requireNonNull(row.get("id", Long.class))),
                        BorrowerDisplayName.of(row.get("display_name", String.class))
                ))
                .one();
    }

    @Override
    public Mono<Void> createIfAbsent(OwnerId ownerId, LinkedUserId linkedUserId,
                                     BorrowerDisplayName displayName,
                                     Instant now) {
        return databaseClient
                .sql(INSERT_BORROWER)
                .bind("ownerId", ownerId.value())
                .bind("linkedUserId", linkedUserId.value())
                .bind("displayName", displayName.value())
                .bind("createdAt", now.atOffset(ZoneOffset.UTC))
                .bind("updatedAt", now.atOffset(ZoneOffset.UTC))
                .fetch()
                .rowsUpdated()
                .then();
    }
}
