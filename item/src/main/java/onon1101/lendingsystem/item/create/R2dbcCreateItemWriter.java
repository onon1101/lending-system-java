package onon1101.lendingsystem.item.create;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemName;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCreateItemWriter implements CreateItemWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcCreateItemWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<String> create(
            long ownerId, ItemName name, ItemDescription description, Instant now) {
        String sql =
                """
                INSERT INTO app_item.items (
                    owner_id,
                    name,
                    description,
                    status,
                    created_at,
                    updated_at
                )
                VALUES (
                    :ownerId,
                    :name,
                    :description,
                    :status,
                    :createdAt,
                    :updatedAt
                )
                RETURNING id
                """;

        return databaseClient
                .sql(sql)
                .bind("ownerId", ownerId)
                .bind("name", name.value())
                .bind("description", description.value())
                .bind("status", "available")
                .bind("createdAt", now.atOffset(ZoneOffset.UTC))
                .bind("updatedAt", now.atOffset(ZoneOffset.UTC))
                .map(
                        (row, metadata) ->
                                externalIds.encode(
                                        Resource.ITEM,
                                        Objects.requireNonNull(row.get("id", Long.class))))
                .one()
                .switchIfEmpty(
                        Mono.error(new IllegalStateException("Item insert did not return an ID")));
    }
}
