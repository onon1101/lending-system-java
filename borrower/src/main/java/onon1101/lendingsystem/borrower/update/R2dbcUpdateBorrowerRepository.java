package onon1101.lendingsystem.borrower.update;

import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;

import io.r2dbc.spi.Row;
import onon1101.lendingsystem.borrower.error.BorrowerNotFoundException;
import onon1101.lendingsystem.borrower.domain.Borrower;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Repository
public class R2dbcUpdateBorrowerRepository implements UpdateBorrowerRepository{

    private static final String SELECT_BORROWER = """
            SELECT
                id,
                owner_id,
                user_id,
                display_name,
                created_at,
                updated_at
            FROM app_borrower.borrowers
            WHERE id = :borrowerId
                AND owner_id = :ownerId
            FOR UPDATE;
            """;

    private static final String UPDATE_DISPLAY_NAME = """
            UPDATE app_borrower.borrowers
            SET
                display_name = :displayName,
                updated_at = :updatedAt
            WHERE id = :borrowerId
                AND owner_id = :ownerId
            """;

    private final DatabaseClient databaseClient;

    public R2dbcUpdateBorrowerRepository(
            DatabaseClient databaseClient
    ) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Borrower> findForUpdate(
            BorrowerId borrowerId,
            OwnerId ownerId
    ) {
        return databaseClient
                .sql(SELECT_BORROWER)
                .bind("borrowerId", borrowerId.value())
                .bind("ownerId", ownerId.value())
                .map((row, metadata) -> mapBorrower(row))
                .one();

    }

    @Override
    public Mono<Void> updateDisplayName(Borrower borrower) {
        return databaseClient
                .sql(UPDATE_DISPLAY_NAME)
                .bind("borrowerId", borrower.id().value())
                .bind("ownerId", borrower.ownerId().value())
                .bind("displayName", borrower.displayName().value())
                .bind("updatedAt", borrower.updatedAt().atOffset(ZoneOffset.UTC))
                .fetch()
                .rowsUpdated()
                .flatMap(rows -> {
                    if (rows == 0L) {
                        return Mono.<Void>error(
                                new BorrowerNotFoundException()
                        );
                    }

                    if (rows != 1L) {
                        return Mono.<Void>error(
                                new IllegalStateException(
                                        "Unexpected borrower update count."
                                )
                        );
                    }

                    return Mono.empty();
                });
    }

    private Borrower mapBorrower(Row row) {
        Long borrowerId = Objects.requireNonNull(
                row.get("id", Long.class)
        );

        Long ownerId = Objects.requireNonNull(
                row.get("owner_id", Long.class)
        );

        Long userId = row.get(
                "user_id",
                Long.class
        );

        String displayName = row.get(
                "display_name",
                String.class
        );

        return Borrower.restore(
                BorrowerId.of(borrowerId),
                OwnerId.of(ownerId),
                userId == null
                ? null
                        : LinkedUserId.of(userId),
                BorrowerDisplayName.of(displayName),
                readInstant(row, "created_at"),
                readInstant(row, "updated_at")
        );
    }

    private static Instant readInstant(Row row, String columnName) {
        return Objects.requireNonNull(
                row.get(columnName, OffsetDateTime.class)
        ).toInstant();
    }
}
