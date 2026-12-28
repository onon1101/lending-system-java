package onon1101.lendingsystem.order.cancel;

import java.time.OffsetDateTime;
import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.port.LoanItemLocker;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCancelOrderReader implements CancelOrderReader {

    private final ExternalIdCodec externalIds;

    private final LoanItemLocker items;
    private final DatabaseClient databaseClient;

    public R2dbcCancelOrderReader(DatabaseClient databaseClient, ExternalIdCodec externalIds, LoanItemLocker items) {
        this.items = items;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<OrderItem> lockItemForOrder(String orderId, long borrowerId) {
        return databaseClient.sql("""
                SELECT item_id FROM app_order.loan_records
                WHERE id = :orderId AND borrower_id = :actor
                """)
                .bind("orderId", externalIds.decode(Resource.LOAN, orderId))
                .bind("actor", borrowerId)
                .map((row, meta) -> ItemId.of(row.get("item_id", Long.class)))
                .one()
                .flatMap(items::lock)
                .map(item -> new OrderItem(item.id().value(), item.owner().value(), item.status()));
    }

    @Override
    public Mono<LockedOrder> findOrderForUpdate(String orderId, long borrowerId, long itemId) {
        return databaseClient
                .sql(
                        """
                        SELECT id, status, requested_at, updated_at
                        FROM app_order.loan_records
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
                                                .toInstant()))
                .one();
    }
}
