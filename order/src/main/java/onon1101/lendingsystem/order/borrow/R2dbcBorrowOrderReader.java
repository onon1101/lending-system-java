package onon1101.lendingsystem.order.borrow;

import io.r2dbc.spi.Row;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

@Repository
public class R2dbcBorrowOrderReader
        implements BorrowOrderReader {

    private static final String LOCK_ITEM = """
            SELECT
                item.id,
                item.owner_id,
                item.status
            FROM items AS item
            JOIN loan_records AS loan
                ON loan.item_id = item.id
            WHERE loan.id = :orderId
                AND loan.lender_id = :lenderId
                AND loan.source = 'request'
            FOR UPDATE OF item
            """;

    private static final String LOCK_ORDER = """
            SELECT
                id,
                borrower_id,
                status,
                requested_at,
                approved_at,
                updated_at
            FROM loan_records
            WHERE id = :orderId
                AND lender_id = :lenderId
                AND item_id = :itemId
                AND source = 'request'
            FOR UPDATE
            """;

    private final DatabaseClient databaseClient;
    private final ExternalIdCodec externalIds;

    public R2dbcBorrowOrderReader(
            DatabaseClient databaseClient,
            ExternalIdCodec externalIds
    ) {
        this.databaseClient = databaseClient;
        this.externalIds = externalIds;
    }

    @Override
    public Mono<OrderItem> lockItemForOrder(
            String orderId,
            LenderId lenderId
    ) {
        return databaseClient
                .sql(LOCK_ITEM)
                .bind(
                        "orderId",
                        externalIds.decode(
                                Resource.LOAN,
                                orderId
                        )
                )
                .bind("lenderId", lenderId.value())
                .map((row, metadata) ->
                        new OrderItem(
                                requiredLong(row, "id"),
                                LenderId.of(
                                        requiredLong(row, "owner_id")
                                ),
                                Objects.requireNonNull(
                                        row.get("status", String.class)
                                )
                        )
                )
                .one();
    }

    @Override
    public Mono<LockedOrder> findOrderForUpdate(
            String orderId,
            LenderId lenderId,
            long itemId
    ) {
        return databaseClient
                .sql(LOCK_ORDER)
                .bind(
                        "orderId",
                        externalIds.decode(
                                Resource.LOAN,
                                orderId
                        )
                )
                .bind("lenderId", lenderId.value())
                .bind("itemId", itemId)
                .map((row, metadata) ->
                        new LockedOrder(
                                requiredLong(row, "id"),
                                BorrowerUserId.of(
                                        requiredLong(
                                                row,
                                                "borrower_id"
                                        )
                                ),
                                Objects.requireNonNull(
                                        row.get("status", String.class)
                                ),
                                readInstant(row, "requested_at"),
                                readNullableInstant(row, "approved_at"),
                                readInstant(row, "updated_at")
                        )
                )
                .one();
    }

    private static long requiredLong(
            Row row,
            String column
    ) {
        return Objects.requireNonNull(
                row.get(column, Long.class)
        );
    }

    private static Instant readInstant(
            Row row,
            String column
    ) {
        return Objects.requireNonNull(
                row.get(column, OffsetDateTime.class)
        ).toInstant();
    }

    private static Instant readNullableInstant(
            Row row,
            String column
    ) {
        OffsetDateTime value = row.get(
                column,
                OffsetDateTime.class
        );

        return value == null
                ? null
                : value.toInstant();
    }
}
