package onon1101.lendingsystem.item.create;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemDetails;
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
            long ownerId,
            ItemName name,
            ItemDescription description,
            ItemDetails details,
            Instant now) {

        String sql =
                """
                INSERT INTO app_item.items (
                    owner_id,
                    name,
                    description,
                    status,
                    purchase_currency,
                    purchase_price,
                    quantity,
                    is_adult,
                    material,
                    author,
                    circle,
                    purchase_date,
                    created_at,
                    updated_at
                )
                VALUES (
                    :ownerId,
                    :name,
                    :description,
                    :status,
                    :purchaseCurrency,
                    :purchasePrice,
                    :quantity,
                    :isAdult,
                    :material,
                    :author,
                    :circle,
                    :purchaseDate,
                    :createdAt,
                    :updatedAt
                )
                RETURNING id
                """;

        DatabaseClient.GenericExecuteSpec spec = databaseClient
                .sql(sql)
                .bind("ownerId", ownerId)
                .bind("name", name.value())
                .bind("description", description.value())
                .bind("status", "available")
                .bind("quantity", details.quantity())
                .bind("isAdult", details.isAdult())
                .bind("createdAt", now.atOffset(ZoneOffset.UTC))
                .bind("updatedAt", now.atOffset(ZoneOffset.UTC));

        spec = bindNullable(
                spec, "purchaseCurrency",
                details.purchaseCurrency(), String.class);
        spec = bindNullable(
                spec, "purchasePrice",
                details.purchasePrice(), BigDecimal.class);
        spec = bindNullable(
                spec, "material", details.material(), String.class);
        spec = bindNullable(
                spec, "author", details.author(), String.class);
        spec = bindNullable(
                spec, "circle", details.circle(), String.class);
        spec = bindNullable(
                spec, "purchaseDate", details.purchaseDate(), LocalDate.class);

        return spec
                .map((row, metadata) -> externalIds.encode(
                        Resource.ITEM,
                        Objects.requireNonNull(row.get("id", Long.class))))
                .one()
                .switchIfEmpty(Mono.error(
                        new IllegalStateException(
                                "Item insert did not return an ID")));
    }

    private static <T> DatabaseClient.GenericExecuteSpec bindNullable(
            DatabaseClient.GenericExecuteSpec spec,
            String parameter,
            T value,
            Class<T> type) {

        return value == null
                ? spec.bindNull(parameter, type)
                : spec.bind(parameter, value);
    }
}
