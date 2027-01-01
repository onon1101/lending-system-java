package onon1101.lendingsystem.item.update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.item.domain.Item;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemDetails;
import onon1101.lendingsystem.item.domain.ItemId;
import onon1101.lendingsystem.item.domain.ItemName;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcUpdateItemRepository implements UpdateItemReader, UpdateItemWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcUpdateItemRepository(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Item> finOwnedItem(String itemId, long ownerId) {
        return databaseClient
                .sql(
                        """
                        SELECT
                            id,
                            owner_id,
                            name,
                            description,
                            purchase_currency,
                            purchase_price,
                            quantity,
                            is_adult,
                            material,
                            author,
                            circle,
                            purchase_date,
                            status,
                            created_at,
                            updated_at
                        FROM app_item.items
                        WHERE id = :itemId
                            AND owner_id = :ownerId
                            AND status <> 'archived'
                        """)
                .bind("itemId", externalIds.decode(Resource.ITEM, itemId))
                .bind("ownerId", ownerId)
                .map(
                        (row, metadata) ->
                                Item.reconstitute(
                                        ItemId.of(require(row.get("id", Long.class))),
                                        require(row.get("owner_id", Long.class)),
                                        ItemName.of(require(row.get("name", String.class))),
                                        ItemDescription.of(row.get("description", String.class)),
                                        new ItemDetails(
                                                row.get("purchase_currency", String.class),
                                                row.get("purchase_price", BigDecimal.class),
                                                require(row.get("quantity", Integer.class)),
                                                require(row.get("is_adult", Boolean.class)),
                                                row.get("material", String.class),
                                                row.get("author", String.class),
                                                row.get("circle", String.class),
                                                row.get("purchase_date", LocalDate.class)),
                                        ItemAvailability.valueOf(
                                                require(row.get("status", String.class))
                                                        .toUpperCase(Locale.ROOT)),
                                        require(row.get("created_at", OffsetDateTime.class))
                                                .toInstant(),
                                        require(row.get("updated_at", OffsetDateTime.class))
                                                .toInstant()))
                .one();
    }

    @Override
    public Mono<Boolean> update(Item item, ItemAvailability expectedAvailability) {
        ItemDetails details = item.details();

        DatabaseClient.GenericExecuteSpec spec =
                databaseClient
                        .sql(
                                """
                        UPDATE app_item.items
                        SET status = :status,
                            name = :name,
                            description = :description,
                            purchase_currency = :purchaseCurrency,
                            purchase_price = :purchasePrice,
                            quantity = :quantity,
                            is_adult = :isAdult,
                            material = :material,
                            author = :author,
                            circle = :circle,
                            purchase_date = :purchaseDate,
                            updated_at = :updatedAt
                        WHERE id = :itemId
                            AND owner_id = :ownerId
                            AND status = :expectedStatus
                            AND status NOT IN ('archived', 'sold')
                        """)
                        .bind("status", item.availability().name().toLowerCase(Locale.ROOT))
                        .bind(
                                "expectedStatus",
                                expectedAvailability.name().toLowerCase(Locale.ROOT))
                        .bind("name", item.name().value())
                        .bind("description", item.description().value())
                        .bind("quantity", details.quantity())
                        .bind("isAdult", details.isAdult())
                        .bind("updatedAt", item.updatedAt().atOffset(ZoneOffset.UTC))
                        .bind("itemId", item.id().value())
                        .bind("ownerId", item.ownerId());

        spec = bindNullable(spec, "purchaseCurrency", details.purchaseCurrency(), String.class);
        spec = bindNullable(spec, "purchasePrice", details.purchasePrice(), BigDecimal.class);
        spec = bindNullable(spec, "material", details.material(), String.class);
        spec = bindNullable(spec, "author", details.author(), String.class);
        spec = bindNullable(spec, "circle", details.circle(), String.class);
        spec = bindNullable(spec, "purchaseDate", details.purchaseDate(), LocalDate.class);

        return spec.fetch().rowsUpdated().map(rows -> rows == 1);
    }

    private static <T> DatabaseClient.GenericExecuteSpec bindNullable(
            DatabaseClient.GenericExecuteSpec spec, String parameter, T value, Class<T> type) {

        return value == null ? spec.bindNull(parameter, type) : spec.bind(parameter, value);
    }

    private static <T> T require(T value) {
        if (value == null) throw new IllegalStateException("Required item column was null");
        return value;
    }
}
