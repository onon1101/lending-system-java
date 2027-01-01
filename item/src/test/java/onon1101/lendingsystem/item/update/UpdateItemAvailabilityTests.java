package onon1101.lendingsystem.item.update;

import static org.assertj.core.api.Assertions.assertThat;

import io.r2dbc.spi.ConnectionFactories;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.item.error.ItemExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class UpdateItemAvailabilityTests {
    private static final Instant NOW = Instant.parse("2026-12-02T00:00:00Z");
    private DatabaseClient db;
    private R2dbcUpdateItemRepository repository;
    private WebTestClient client;
    private String itemId;

    @BeforeEach
    void setup() throws Exception {
        db =
                DatabaseClient.create(
                        ConnectionFactories.get(
                                "r2dbc:h2:mem:///availability_"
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
                INSERT INTO app_item.items (id, owner_id, name, description, status, created_at, updated_at)
                VALUES (1, 7, 'Original', '', 'available', :now, :now)
                """)
                .bind("now", OffsetDateTime.parse("2026-12-01T00:00:00Z"))
                .then()
                .block();
        var codec =
                new ExternalIdConfiguration()
                        .externalIdCodec(Base64.getEncoder().encodeToString(new byte[64]));
        itemId = codec.encode(Resource.ITEM, 1L);
        repository = new R2dbcUpdateItemRepository(db, codec);
        var service =
                new UpdateItemService(
                        repository,
                        repository,
                        permission -> {
                            assertThat(permission).isEqualTo("item:update:own");
                            return Mono.just(
                                    new CurrentUserContext(
                                            7L, "owner-id", "owner", "owner@test", "active"));
                        },
                        () -> NOW);
        client =
                WebTestClient.bindToController(new UpdateItemController(service))
                        .controllerAdvice(new ItemExceptionHandler())
                        .build();
    }

    @Test
    void putCanDisableAndReenableAnOwnedItem() {
        put("\"UNAVAILABLE\"")
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("data.itemId")
                .isEqualTo(itemId);
        assertThat(status()).isEqualTo("unavailable");
        assertThat(repository.finOwnedItem(itemId, 7).block().canReceiveBorrowRequest()).isFalse();
        put("\"AVAILABLE\"").expectStatus().isOk();
        var item = repository.finOwnedItem(itemId, 7).block();
        assertThat(item.availability()).isEqualTo(ItemAvailability.AVAILABLE);
        assertThat(item.canReceiveBorrowRequest()).isTrue();
        assertThat(item.name().value()).isEqualTo("Updated");
        assertThat(item.updatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @ValueSource(strings = {"available", "unavailable", "borrowed"})
    void omittedAndNullAvailabilityPreserveCurrentState(String status) {
        setStatus(status);
        put(null).expectStatus().isOk();
        assertThat(status()).isEqualTo(status);
        put("null").expectStatus().isOk();
        assertThat(status()).isEqualTo(status);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "\"BORROWED\"",
                "\"SOLD\"",
                "\"ARCHIVED\"",
                "\"available\"",
                "\"invalid\"",
                "\"\"",
                "0",
                "true",
                "{}"
            })
    void invalidAvailabilityIsRejectedBeforeWriting(String value) {
        put(value).expectStatus().isBadRequest();
        assertThat(status()).isEqualTo("available");
        assertThat(repository.finOwnedItem(itemId, 7).block().name().value()).isEqualTo("Original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"borrowed", "sold", "archived"})
    void terminalAndBorrowedItemsCannotBeChangedToAvailableOrUnavailable(String status) {
        setStatus(status);
        for (String value : new String[] {"\"AVAILABLE\"", "\"UNAVAILABLE\""}) {
            var response = put(value).expectStatus();
            if (status.equals("archived")) response.isNotFound();
            else response.isBadRequest();
            assertThat(status()).isEqualTo(status);
            assertThat(name()).isEqualTo("Original");
        }
    }

    @Test
    void anotherOwnersItemCannotBeUpdated() {
        db.sql("UPDATE app_item.items SET owner_id = 8 WHERE id = 1").then().block();
        put("\"UNAVAILABLE\"").expectStatus().isNotFound();
        assertThat(status()).isEqualTo("available");
        assertThat(name()).isEqualTo("Original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"borrowed", "sold", "archived", "unavailable"})
    void concurrentStateChangePreventsStaleStatusAndDetailsFromBeingWritten(
            String concurrentStatus) {
        var item = repository.finOwnedItem(itemId, 7).block();
        var previousStatus = item.availability();
        item.makeUnavailable(NOW);
        setStatus(concurrentStatus);
        assertThat(repository.update(item, previousStatus).block()).isFalse();
        assertThat(status()).isEqualTo(concurrentStatus);
        assertThat(name()).isEqualTo("Original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"borrowed", "sold", "archived"})
    void concurrentStateChangeAlsoProtectsUpdatesThatOmitAvailability(String concurrentStatus) {
        var item = repository.finOwnedItem(itemId, 7).block();
        item.updateDetails(item.name(), item.description(), item.details(), NOW);
        setStatus(concurrentStatus);
        assertThat(repository.update(item, ItemAvailability.AVAILABLE).block()).isFalse();
        assertThat(status()).isEqualTo(concurrentStatus);
    }

    private WebTestClient.ResponseSpec put(String availabilityJson) {
        String availability =
                availabilityJson == null ? "" : ",\"availability\":" + availabilityJson;
        return client.put()
                .uri("/api/v1/items/" + itemId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(
                        "{\"name\":\"Updated\",\"description\":\"\",\"quantity\":1,\"isAdult\":false"
                                + availability
                                + "}")
                .exchange();
    }

    private void setStatus(String status) {
        db.sql("UPDATE app_item.items SET status = :status WHERE id = 1")
                .bind("status", status)
                .then()
                .block();
    }

    private String status() {
        return db.sql("SELECT status FROM app_item.items WHERE id = 1")
                .map((row, metadata) -> row.get("status", String.class))
                .one()
                .block();
    }

    private String name() {
        return db.sql("SELECT name FROM app_item.items WHERE id = 1")
                .map((row, metadata) -> row.get("name", String.class))
                .one()
                .block();
    }
}
