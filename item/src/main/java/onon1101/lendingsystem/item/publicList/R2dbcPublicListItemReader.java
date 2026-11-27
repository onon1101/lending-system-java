package onon1101.lendingsystem.item.publicList;

import io.r2dbc.spi.Row;
import java.time.OffsetDateTime;
import java.util.Locale;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcPublicListItemReader implements PublicListItemReader {

    private final ExternalIdCodec externalIds;
    private static final String SELECT_PUBLIC_ITEMS =
            """
            SELECT
                item.id AS item_id,
                owner.id AS owner_id,
                owner.username AS owner_username,
                item.name,
                item.description,
                item.status,
                item.created_at,
                item.updated_at,
                cover.object_key AS cover_object_key
            FROM items AS item
            INNER JOIN users AS owner
                ON owner.id = item.owner_id
            LEFT JOIN item_media AS cover
                ON cover.item_id = item.id
                AND cover.sort_order = 0
                AND cover.media_type = 'image'
            WHERE item.status = 'available'
                AND owner.status = 'active'
            """;

    private static final String FIND_ALL_PUBLIC_ITEMS = SELECT_PUBLIC_ITEMS + """
            ORDER BY item.created_at DESC, item.id DESC
            LIMIT :limit
            OFFSET :offset
            """;

    private final DatabaseClient databaseClient;

    public R2dbcPublicListItemReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Flux<PublicListedItem> findAllPublicItems(PublicListItemsQuery query) {
        return databaseClient
                .sql(FIND_ALL_PUBLIC_ITEMS)
                .bind("limit", query.pagination().fetchLimit())
                .bind("offset", query.pagination().offset())
                .map((row, metadata) -> mapItem(row))
                .all();
    }

    @Override
    public Mono<PublicListedItem> findPublicItem(String itemId) {
        final long id;
        try {
            id = externalIds.decode(Resource.ITEM, itemId);
        } catch (InvalidExternalIdException exception) {
            return Mono.empty();
        }

        return databaseClient
                .sql(SELECT_PUBLIC_ITEMS + " AND item.id = :itemId")
                .bind("itemId", id)
                .map((row, metadata) -> mapItem(row))
                .one();
    }

    private PublicListedItem mapItem(Row row) {
        var status = requiredColumn(row, "status", String.class);
        var availability = ItemAvailability.valueOf(status.toUpperCase(Locale.ROOT));
        return new PublicListedItem(
                externalIds.encode(Resource.ITEM, requiredColumn(row, "item_id", Long.class)),
                externalIds.encode(Resource.USER, requiredColumn(row, "owner_id", Long.class)),
                requiredColumn(row, "owner_username", String.class),
                requiredColumn(row, "name", String.class),
                row.get("description", String.class),
                availability,
                requiredColumn(row, "created_at", OffsetDateTime.class).toInstant(),
                requiredColumn(row, "updated_at", OffsetDateTime.class).toInstant(),
                row.get("cover_object_key", String.class));
    }

    private static <T> T requiredColumn(Row row, String column, Class<T> type) {
        T value = row.get(column, type);
        if (value == null) {
            throw new IllegalStateException("Required public item column was null: " + column);
        }
        return value;
    }
}
