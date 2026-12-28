package onon1101.lendingsystem.item.query;

import static org.assertj.core.api.Assertions.assertThat;

import io.r2dbc.spi.ConnectionFactories;
import java.util.UUID;
import java.util.Map;
import reactor.core.publisher.Mono;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration;
import onon1101.lendingsystem.item.list.ListItemsQuery;
import onon1101.lendingsystem.item.list.R2dbcListItemsReader;
import onon1101.lendingsystem.item.retrieve.R2dbcRetrieveItemReader;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.r2dbc.core.DatabaseClient;

class VisibleItemReaderTests {
    @ParameterizedTest
    @CsvSource({
        "available,active", "available,suspended", "available,deleted",
        "unavailable,active", "unavailable,suspended", "unavailable,deleted",
        "archived,active", "archived,suspended", "archived,deleted"
    })
    void listAndDetailApplyTheSameVisibility(String itemStatus, String ownerStatus)
            throws Exception {
        var db =
                DatabaseClient.create(
                        ConnectionFactories.get(
                                "r2dbc:h2:mem:///visible_"
                                        + UUID.randomUUID().toString().replace("-", "")
                                        + "?options=DB_CLOSE_DELAY=-1"));
        db.sql("CREATE SCHEMA app_item").then().block();
        execute(
                db,
                "CREATE TABLE app_item.items (id BIGINT PRIMARY KEY, owner_id BIGINT, name VARCHAR(100), description VARCHAR(100), status VARCHAR(20), created_at TIMESTAMP WITH TIME ZONE, updated_at TIMESTAMP WITH TIME ZONE)");
        execute(
                db,
                "CREATE TABLE app_item.item_media (item_id BIGINT, object_key VARCHAR(100), sort_order INT, media_type VARCHAR(20))");
        var codec =
                new ExternalIdConfiguration()
                        .externalIdCodec(
                                java.util.Base64.getEncoder().encodeToString(new byte[64]));
        String id = codec.encode(Resource.ITEM, 1L);
        db.sql(
                        "INSERT INTO app_item.items VALUES (1, 7, 'Item', NULL, :status, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
                .bind("status", itemStatus)
                .fetch()
                .rowsUpdated()
                .block();
        execute(db, "INSERT INTO app_item.item_media VALUES (1, 'gallery', 1, 'image')");
        ItemOwnerReader owners = ids -> Mono.just(ids.contains(7L)
                        ? Map.of(7L, new ItemOwnerReader.Owner("owner", "active".equals(ownerStatus)))
                        : Map.of());
        var shared = new R2dbcVisibleItemReader(db, codec, owners);
        var catalog = new onon1101.lendingsystem.item.publicList.R2dbcPublicListItemReader(db, codec, owners);
        var query = new onon1101.lendingsystem.item.publicList.PublicListItemsQuery(new PageSpec(0, 20));
        boolean published = itemStatus.equals("available") && ownerStatus.equals("active");
        assertThat(catalog.findAllPublicItems(query).collectList().block()).hasSize(published ? 1 : 0);
        assertThat(catalog.findPublicItem(id).hasElement().block()).isEqualTo(published);
        var listReader = new R2dbcListItemsReader(shared);
        var detailReader = new R2dbcRetrieveItemReader(shared);
        for (long viewerId : new long[] {7, 8}) {
            boolean expected =
                    viewerId == 7 && !itemStatus.equals("archived");
            var items =
                    listReader
                            .findVisibleItems(viewerId, new ListItemsQuery(new PageSpec(0, 20)))
                            .collectList()
                            .block();
            var detail = detailReader.findVisibleItem(id, viewerId).block();
            assertThat(items).hasSize(expected ? 1 : 0);
            if (expected) {
                assertThat(detail).isNotNull();
                assertThat(detail.itemId()).isEqualTo(items.getFirst().itemId());
                assertThat(detail.ownedByViewer()).isEqualTo(viewerId == 7);
                assertThat(detail.description()).isNull();
                assertThat(detail.coverObjectKey()).isNull();
                assertThat(items.getFirst().coverObjectKey()).isNull();
            } else {
                assertThat(detail).isNull();
            }
        }
        assertThat(detailReader.findVisibleItem(codec.encode(Resource.ITEM, 2L), 7).block())
                .isNull();
    }

    private static void execute(DatabaseClient db, String sql) {
        db.sql(sql).fetch().rowsUpdated().block();
    }
}
