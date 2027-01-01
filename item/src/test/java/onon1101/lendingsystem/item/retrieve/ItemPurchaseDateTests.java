package onon1101.lendingsystem.item.retrieve;

import static org.assertj.core.api.Assertions.assertThat;

import io.r2dbc.spi.ConnectionFactories;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration;
import onon1101.lendingsystem.item.create.CreateItemRequest;
import onon1101.lendingsystem.item.domain.ItemDetails;
import onon1101.lendingsystem.item.query.ItemOwnerReader;
import onon1101.lendingsystem.item.query.R2dbcVisibleItemReader;
import onon1101.lendingsystem.item.update.R2dbcUpdateItemRepository;
import onon1101.lendingsystem.item.update.UpdateItemRequest;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

class ItemPurchaseDateTests {
    @Test
    void createAndUpdateRequestsCarryAnOptionalPurchaseDate() {
        LocalDate date = LocalDate.of(2026, 11, 28);
        var create =
                new CreateItemRequest("Item", "", null, null, null, null, null, null, null, date);
        var update =
                new UpdateItemRequest(
                        "Item", "", null, null, 1, false, null, null, null, date, null);
        assertThat(create.toDetails().purchaseDate()).isEqualTo(date);
        assertThat(update.toDetails().purchaseDate()).isEqualTo(date);
        assertThat(ItemDetails.empty().purchaseDate()).isNull();
    }

    @Test
    void purchaseDateSurvivesDatabaseMappingAndCanBeUpdatedAndCleared() throws Exception {
        var db =
                DatabaseClient.create(
                        ConnectionFactories.get(
                                "r2dbc:h2:mem:///purchase_"
                                        + UUID.randomUUID().toString().replace("-", "")
                                        + "?options=DB_CLOSE_DELAY=-1"));
        db.sql("CREATE SCHEMA app_item").then().block();
        db.sql(
                        """
                CREATE TABLE app_item.items (
                    id BIGINT PRIMARY KEY, owner_id BIGINT, name VARCHAR(100),
                    description VARCHAR(2000), status VARCHAR(20),
                    purchase_currency VARCHAR(3), purchase_price DECIMAL(10,2),
                    quantity INT NOT NULL DEFAULT 1, is_adult BOOLEAN NOT NULL DEFAULT FALSE,
                    material VARCHAR(255), author VARCHAR(255), circle VARCHAR(255),
                    purchase_date DATE, created_at TIMESTAMP WITH TIME ZONE,
                    updated_at TIMESTAMP WITH TIME ZONE
                )
                """)
                .then()
                .block();
        db.sql(
                        """
                CREATE TABLE app_item.item_media (
                    item_id BIGINT, object_key VARCHAR(100), sort_order INT, media_type VARCHAR(20)
                )
                """)
                .then()
                .block();
        db.sql(
                        """
                INSERT INTO app_item.items (
                    id, owner_id, name, description, status, purchase_date, created_at, updated_at
                ) VALUES (1, 7, 'Item', '', 'available', :date, :now, :now)
                """)
                .bind("date", LocalDate.of(2026, 11, 28))
                .bind("now", java.time.OffsetDateTime.parse("2026-12-01T00:00:00Z"))
                .then()
                .block();
        var codec =
                new ExternalIdConfiguration()
                        .externalIdCodec(Base64.getEncoder().encodeToString(new byte[64]));
        String id = codec.encode(Resource.ITEM, 1L);
        var repository = new R2dbcUpdateItemRepository(db, codec);
        ItemOwnerReader owners =
                ids -> Mono.just(Map.of(7L, new ItemOwnerReader.Owner("owner", true)));
        var reader = new R2dbcRetrieveItemReader(new R2dbcVisibleItemReader(db, codec, owners));

        var loaded = repository.finOwnedItem(id, 7).block();
        assertThat(loaded).isNotNull();
        assertThat(loaded.details().purchaseDate()).isEqualTo(LocalDate.of(2026, 11, 28));
        var response =
                RetrieveItemResponse.from(
                        RetrieveItemResult.from(reader.findVisibleItem(id, 7).block()));
        assertThat(response.purchaseDate()).isEqualTo(LocalDate.of(2026, 11, 28));

        loaded.updateDetails(
                loaded.name(),
                loaded.description(),
                new ItemDetails(null, null, 1, false, null, null, null, LocalDate.of(2024, 2, 29)),
                Instant.parse("2026-12-02T00:00:00Z"));
        assertThat(repository.update(loaded, loaded.availability()).block()).isTrue();
        assertThat(reader.findVisibleItem(id, 7).block().purchaseDate())
                .isEqualTo(LocalDate.of(2024, 2, 29));

        loaded.updateDetails(
                loaded.name(),
                loaded.description(),
                ItemDetails.empty(),
                Instant.parse("2026-12-03T00:00:00Z"));
        assertThat(repository.update(loaded, loaded.availability()).block()).isTrue();
        assertThat(repository.finOwnedItem(id, 7).block().details().purchaseDate()).isNull();
        assertThat(reader.findVisibleItem(id, 7).block().purchaseDate()).isNull();
    }
}
