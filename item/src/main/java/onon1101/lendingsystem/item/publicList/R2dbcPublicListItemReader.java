package onon1101.lendingsystem.item.publicList;

import io.r2dbc.spi.Row;
import java.time.Instant;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.item.query.ItemOwnerReader;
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
                item.owner_id,
                item.name,
                item.description,
                item.status,
                item.is_adult,
                item.purchase_currency,
                item.purchase_price,
                item.purchase_date,
                item.quantity,
                item.material,
                item.author,
                item.circle,
                item.created_at,
                item.updated_at,
                cover.object_key AS cover_object_key
            FROM app_item.items AS item
            LEFT JOIN app_item.item_media AS cover
                ON cover.item_id = item.id
                AND cover.sort_order = 0
                AND cover.media_type = 'image'
            WHERE (item.status = 'available'
                OR (item.status = 'borrowed' AND item.status_before_borrow = 'available'))
            """;

    private static final String PAGE_ORDER = """
            ORDER BY item.created_at DESC, item.id DESC
            LIMIT :limit
            """;

    private final ItemOwnerReader owners;
    private final DatabaseClient databaseClient;

    public R2dbcPublicListItemReader(DatabaseClient databaseClient, ExternalIdCodec externalIds,
            ItemOwnerReader owners) {
        this.owners = owners;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Flux<PublicListedItem> findAllPublicItems(PublicListItemsQuery query) {
        var page = query.pagination();
        return batch(null, query.username())
                .expand(rows -> rows.size() == BATCH_SIZE
                        ? batch(rows.getLast(), query.username())
                        : Mono.empty(), 1)
                .concatMap(this::activeItems, 0)
                .skip(page.offset())
                .take(page.fetchLimit());
    }

    private static final int BATCH_SIZE = 128;

    private Mono<List<Candidate>> batch(Candidate cursor, String username) {
        String ownerCondition = username == null ? "" : """
            AND EXISTS (
                SELECT 1
                FROM app_user.users AS owner
                WHERE owner.id = item.owner_id
                  AND owner.username = :username
                  AND owner.status = 'active'
            )
            """;

        String after = cursor == null ? "" : """
            AND (item.created_at < :created
                OR (item.created_at = :created AND item.id < :id))
            """;

        var statement = databaseClient
                .sql(SELECT_PUBLIC_ITEMS + ownerCondition + after + PAGE_ORDER)
                .bind("limit", BATCH_SIZE);

        if (username != null) {
            statement = statement.bind("username", username);
        }

        if (cursor != null) {
            statement = statement
                    .bind("created", cursor.created())
                    .bind("id", cursor.id());
        }

        return statement
                .map((row, metadata) -> mapItem(row))
                .all()
                .collectList();
    }

    private Flux<PublicListedItem> activeItems(List<Candidate> rows) {
        if (rows.isEmpty()) return Flux.empty();
        return owners.findOwners(rows.stream().map(Candidate::ownerId).distinct().toList())
                .flatMapMany(profiles -> Flux.fromIterable(rows).handle((row, sink) -> {
                    var owner = profiles.get(row.ownerId());
                    if (owner != null && owner.active()) {
                        sink.next(render(row, owner.username()));
                    }
                }));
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
                .all().collectList().flatMapMany(this::activeItems).singleOrEmpty();
    }

    private record Candidate(long id, long ownerId, String name, String description, ItemAvailability availability,
                             OffsetDateTime created, Instant updated, String cover, boolean isAdult, String purchaseCurrency,
                             BigDecimal purchasePrice, LocalDate purchaseDate, int quantity,
                             String material, String author, String circle) {}

    private Candidate mapItem(Row row) {
        return new Candidate(requiredColumn(row, "item_id", Long.class),
                requiredColumn(row, "owner_id", Long.class), requiredColumn(row, "name", String.class),
                row.get("description", String.class),
                ItemAvailability.valueOf(requiredColumn(row, "status", String.class).toUpperCase(Locale.ROOT)),
                requiredColumn(row, "created_at", OffsetDateTime.class),
                requiredColumn(row, "updated_at", OffsetDateTime.class).toInstant(),
                row.get("cover_object_key", String.class),
                requiredColumn(row, "is_adult", Boolean.class),
                row.get("purchase_currency", String.class),
                row.get("purchase_price", BigDecimal.class),
                row.get("purchase_date", LocalDate.class),
                requiredColumn(row, "quantity", Integer.class),
                row.get("material", String.class),
                row.get("author", String.class),
                row.get("circle", String.class));
    }

    private PublicListedItem render(Candidate row, String username) {
        return new PublicListedItem(externalIds.encode(Resource.ITEM, row.id()),
                externalIds.encode(Resource.USER, row.ownerId()), username, row.name(), row.description(),
                row.availability(), row.created().toInstant(), row.updated(), row.cover(), row.isAdult(),
                row.purchaseCurrency(), row.purchasePrice(), row.purchaseDate(), row.quantity(),
                row.material(), row.author(), row.circle());
    }

    private static <T> T requiredColumn(Row row, String column, Class<T> type) {
        T value = row.get(column, type);
        if (value == null) {
            throw new IllegalStateException("Required public item column was null: " + column);
        }
        return value;
    }
}
