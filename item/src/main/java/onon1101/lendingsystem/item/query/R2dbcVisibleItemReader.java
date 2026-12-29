package onon1101.lendingsystem.item.query;

import io.r2dbc.spi.Row;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.shared.pagination.PageSpec;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcVisibleItemReader {

    private final ExternalIdCodec externalIds;

    private static final String VISIBLE_ITEMS_SQL =
            """
                    SELECT
                        item.id AS item_id,
                        item.owner_id,
                        item.name,
                        item.description,
                        item.status,
                        (item.owner_id = :viewerId) AS owned_by_viewer,
                        item.created_at,
                        item.updated_at,
                        cover.object_key AS cover_object_key,
                        item.purchase_currency,
                        item.purchase_price,
                        item.quantity,
                        item.is_adult,
                        item.material,
                        item.author,
                        item.circle,
                        item.purchase_date
                    FROM app_item.items AS item
                    LEFT JOIN app_item.item_media AS cover
                        ON cover.item_id = item.id
                        AND cover.sort_order = 0
                        AND cover.media_type = 'image'
                    WHERE item.status <> 'archived'
                        AND item.owner_id = :viewerId
                    """;

    private static final String LIST_SQL =
            VISIBLE_ITEMS_SQL
                    + """
                    ORDER BY item.created_at DESC, item.id DESC
                    LIMIT :limit
                    OFFSET :offset
                    """;

    private static final String DETAIL_SQL =
            VISIBLE_ITEMS_SQL
                    + """
                    AND item.id = :itemId
                    """;
    private final ItemOwnerReader owners;
    private final DatabaseClient databaseClient;

    public R2dbcVisibleItemReader(DatabaseClient databaseClient,
                                  ExternalIdCodec externalIds,
                                  ItemOwnerReader owners) {
        this.owners = owners;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    public Flux<VisibleItem> findVisibleItems(long viewerId,
                                              PageSpec pagination) {
        return owner(viewerId).flatMapMany(owner -> databaseClient
                .sql(LIST_SQL)
                .bind("viewerId", viewerId)
                .bind("limit", pagination.fetchLimit())
                .bind("offset", pagination.offset())
                .map((row, metadata) -> mapItem(row, owner))
                .all());
    }

    public Mono<VisibleItem> findVisibleItem(String itemId, long viewerId) {
        return owner(viewerId).flatMap(owner -> databaseClient
                .sql(DETAIL_SQL)
                .bind("viewerId", viewerId)
                .bind("itemId", externalIds.decode(Resource.ITEM, itemId))
                .map((row, metadata) -> mapItem(row, owner))
                .one());
    }

    private Mono<String> owner(long viewerId) {
        return owners
                .findOwners(List.of(viewerId))
                .flatMap(found -> Mono.justOrEmpty(found.get(viewerId)))
                .map(ItemOwnerReader.Owner::username);
    }

    private VisibleItem mapItem(Row row, String username) {
        return new VisibleItem(
                externalIds.encode(
                        Resource.ITEM, requiredColumn(row, "item_id", Long.class)),
                externalIds.encode(
                        Resource.USER, requiredColumn(row, "owner_id", Long.class)),
                username,
                requiredColumn(row, "name", String.class),
                row.get("description", String.class),
                ItemAvailability.valueOf(
                        requiredColumn(row, "status", String.class)
                                .toUpperCase(Locale.ROOT)),
                requiredColumn(row, "owned_by_viewer", Boolean.class),
                requiredColumn(row, "created_at", OffsetDateTime.class).toInstant(),
                requiredColumn(row, "updated_at", OffsetDateTime.class).toInstant(),
                row.get("cover_object_key", String.class),
                row.get("purchase_currency", String.class),
                row.get("purchase_price", BigDecimal.class),
                requiredColumn(row, "quantity", Integer.class),
                requiredColumn(row, "is_adult", Boolean.class),
                row.get("material", String.class),
                row.get("author", String.class),
                row.get("circle", String.class),
                row.get("purchase_date", LocalDate.class));
    }

    private static <T> T requiredColumn(Row row, String column, Class<T> type) {
        T value = row.get(column, type);
        if (value == null) {
            throw new IllegalStateException(
                    "Required item column was null: " + column);
        }
        return value;
    }
}
