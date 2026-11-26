package onon1101.lendingsystem.order.cancel;

import java.time.OffsetDateTime;
import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCancelOrderReader implements CancelOrderReader {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcCancelOrderReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<OrderItem> lockItemForOrder(String orderId, long borrowerId) {
        return databaseClient
                .sql(
                        """
                        SELECT i.id, i.owner_id, i.status
                        FROM items i
                        JOIN loan_records lr ON lr.item_id = i.id
                        WHERE lr.id = :orderId
                          AND lr.borrower_id = :borrowerId
                        FOR UPDATE OF i
                        """)
                .bind("orderId", externalIds.decode(Resource.LOAN, orderId))
                .bind("borrowerId", borrowerId)
                .map(
                        (row, metadata) ->
                                new OrderItem(
                                        Objects.requireNonNull(row.get("id", Long.class)),
                                        Objects.requireNonNull(row.get("owner_id", Long.class)),
                                        Objects.requireNonNull(row.get("status", String.class))))
                .one();
    }

    @Override
    public Mono<LockedOrder> findOrderForUpdate(String orderId, long borrowerId, long itemId) {
        return databaseClient
                .sql(
                        """
                        SELECT id, status, requested_at, updated_at, due_at
                        FROM loan_records
                        WHERE id = :orderId
                          AND borrower_id = :borrowerId
                          AND item_id = :itemId
                        FOR UPDATE
                        """)
                .bind("orderId", externalIds.decode(Resource.LOAN, orderId))
                .bind("borrowerId", borrowerId)
                .bind("itemId", itemId)
                .map(
                        (row, metadata) ->
                                new LockedOrder(
                                        Objects.requireNonNull(row.get("id", Long.class)),
                                        Objects.requireNonNull(row.get("status", String.class)),
                                        Objects.requireNonNull(
                                                        row.get(
                                                                "requested_at",
                                                                OffsetDateTime.class))
                                                .toInstant(),
                                        Objects.requireNonNull(
                                                        row.get("updated_at", OffsetDateTime.class))
                                                .toInstant(),
                                        row.get("due_at", OffsetDateTime.class) == null
                                                ? null
                                                : row.get("due_at", OffsetDateTime.class)
                                                        .toInstant()))
                .one();
    }
}
