package onon1101.lendingsystem.order.create;

import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCreateOrderReader implements CreateOrderReader {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcCreateOrderReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<OrderItem> findItemForUpdate(String itemId) {
        return databaseClient
                .sql(
                        """
                        SELECT id,
                            owner_id,
                            name,
                            status
                        FROM items
                        WHERE id = :itemId
                        FOR UPDATE;
                        """)
                .bind("itemId", externalIds.decode(Resource.ITEM, itemId))
                .map(
                        (row, metadata) ->
                                new OrderItem(
                                        Objects.requireNonNull(row.get("id", Long.class)),
                                        Objects.requireNonNull(row.get("owner_id", Long.class)),
                                        Objects.requireNonNull(row.get("name", String.class)),
                                        "available".equals(row.get("status", String.class))))
                .one();
    }
}
