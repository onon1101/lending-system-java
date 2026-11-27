package onon1101.lendingsystem.item.history;

import io.r2dbc.spi.Row;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;

import onon1101.lendingsystem.shared.pagination.PageSpec;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class R2dbcItemHistoryReader implements ItemLoanHistoryReader {

    private static final String SELECT_HISTORY = """
            SELECT
                history.id AS order_id,
                borrower.username AS borrower_username,
                history.status,
                history.borrowed_at,
                history.returned_at
            FROM items AS item
            LEFT JOIN LATERAL (
                SELECT
                    loan.id,
                    loan.borrower_id,
                    loan.status,
                    loan.borrowed_at,
                    loan.returned_at
                FROM loan_records AS loan
                WHERE loan.item_id = item.id
                    AND loan.borrowed_at IS NOT NULL
                ORDER BY loan.borrowed_at DESC, loan.id DESC
                LIMIT :limit OFFSET :offset
            ) AS history ON TRUE
            LEFT JOIN users AS borrower ON borrower.id = history.borrower_id
            WHERE item.id = :itemId
                AND item.owner_id = :ownerId
            ORDER BY history.borrowed_at DESC, history.id DESC;
            """;

    private final DatabaseClient databaseClient;
    private final ExternalIdCodec externalIds;

    public R2dbcItemHistoryReader(
            DatabaseClient databaseClient,
            ExternalIdCodec externalIdCodec
    ) {
        this.databaseClient = databaseClient;
        this.externalIds = externalIdCodec;
    }

    @Override
    public Mono<List<ItemLoanHistoryEntry>> findForOwner(
            String itemId, long ownerId, PageSpec page
    ) {
        long privateItemId = externalIds.decode(ExternalIdCodec.Resource.ITEM,
                itemId);

        return databaseClient
                .sql(SELECT_HISTORY)
                .bind("itemId", privateItemId)
                .bind("ownerId", ownerId)
                .bind("limit", page.fetchLimit())
                .bind("offset", page.offset())
                .map((row, metadata) -> mapEntry(row))
                .all()
                .collectList()
                .filter(rows -> !rows.isEmpty())
                .map(rows -> rows
                        .stream()
                        .flatMap(Optional::stream)
                        .toList());
    }

    private Optional<ItemLoanHistoryEntry> mapEntry(Row row) {
        Long orderId = row.get("order_id", Long.class);

        if (orderId == null) {
            return Optional.empty();
        }

        return Optional.of(new ItemLoanHistoryEntry(
                externalIds.encode(ExternalIdCodec.Resource.LOAN, orderId),
                row.get("borrower_username", String.class),
                row.get("status", String.class),
                readInstant(row, "borrowed_at"),
                readInstant(row, "returned_at")
        ));
    }

    private static Instant readInstant(Row row, String column) {
        OffsetDateTime value = row.get(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}
