package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import io.r2dbc.spi.Row;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;

import onon1101.lendingsystem.shared.pagination.PageSpec;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;

@Repository
public class R2dbcListBorrowersReader
        implements ListBorrowersReader {

    private static final String SELECT_BORROWERS = """
            SELECT
                id,
                display_name,
                user_id IS NOT NULL AS linked,
                created_at,
                updated_at
            FROM app_borrower.borrowers
            WHERE owner_id = :ownerId
            ORDER BY created_at DESC, id DESC
            LIMIT :limit OFFSET :offset
            """;

    private final DatabaseClient databaseClient;
    private final ExternalIdCodec externalIds;

    public R2dbcListBorrowersReader(
            DatabaseClient databaseClient,
            ExternalIdCodec externalIds
    ) {
        this.databaseClient = databaseClient;
        this.externalIds = externalIds;
    }

    @Override
    public Flux<ListedBorrower> findByOwner(
            OwnerId ownerId,
            ListBorrowersQuery query
    ) {
        PageSpec pagination = query.pagination();

        return databaseClient
                .sql(SELECT_BORROWERS)
                .bind("ownerId", ownerId.value())
                .bind("limit", pagination.fetchLimit())
                .bind("offset", pagination.offset())
                .map((row, metadata) -> mapBorrower(row))
                .all();
    }

    private ListedBorrower mapBorrower(Row row) {
        Long borrowerId = Objects.requireNonNull(
                row.get("id", Long.class)
        );

        return new ListedBorrower(
                externalIds.encode(ExternalIdCodec.Resource.BORROWER,
                        borrowerId),
                Objects.requireNonNull(
                        row.get("display_name", String.class)
                ),
                Boolean.TRUE.equals(
                        row.get("linked", Boolean.class)
                ),
                readInstant(row, "created_at"),
                readInstant(row, "updated_at")
        );
    }

    private static Instant readInstant(
            Row row,
            String column
    ) {
        return Objects.requireNonNull(row.get(column, OffsetDateTime.class)).toInstant();
    }
}
