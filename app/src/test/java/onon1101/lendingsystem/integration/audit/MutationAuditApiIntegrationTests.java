package onon1101.lendingsystem.integration.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.auth.login.token.AccessTokenService;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.integration.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.PayloadApplicationEvent;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;

class MutationAuditApiIntegrationTests extends AbstractApiIntegrationTest {
    @Autowired DatabaseClient db;
    @Autowired AccessTokenService tokens;
    @Autowired ExternalIdCodec ids;
    @Autowired ConfigurableApplicationContext context;

    @Test
    void updateSellAndDeletePublishAuditAfterDatabaseChanges() {
        long userId =
                db.sql(
                                "INSERT INTO app_user.users (username, email) VALUES ('audit', 'audit@test')")
                        .filter(statement -> statement.returnGeneratedValues("id"))
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .block();
        db.sql(
                        "INSERT INTO app_auth.user_roles (user_id, role_id) SELECT :id, id FROM app_auth.roles WHERE code = 'MEMBER'")
                .bind("id", userId)
                .fetch()
                .rowsUpdated()
                .block();
        long itemId =
                db.sql("INSERT INTO app_item.items (owner_id, name) VALUES (:owner, 'Original')")
                        .bind("owner", userId)
                        .filter(statement -> statement.returnGeneratedValues("id"))
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .block();
        long archivedItemId =
                db.sql("INSERT INTO app_item.items (owner_id, name) VALUES (:owner, 'ToArchive')")
                        .bind("owner", userId)
                        .filter(statement -> statement.returnGeneratedValues("id"))
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .block();
        String token = tokens.createToken(ids.encode(Resource.USER, userId), "audit");
        String path = "/api/v1/items/" + ids.encode(Resource.ITEM, itemId);
        List<AuditEvent> events = new java.util.concurrent.CopyOnWriteArrayList<>();
        ApplicationListener<ApplicationEvent> listener =
                event -> {
                    if (event instanceof PayloadApplicationEvent<?> payload
                            && payload.getPayload() instanceof AuditEvent audit) {
                        events.add(audit);
                    }
                };
        context.addApplicationListener(listener);
        try {
            http.put()
                    .uri(path)
                    .headers(headers -> headers.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(
                            "{\"name\":\"Updated\",\"description\":\"\",\"quantity\":1,\"isAdult\":false}")
                    .exchange()
                    .expectStatus()
                    .isOk();
            http.post()
                    .uri(path + "/sell")
                    .headers(headers -> headers.setBearerAuth(token))
                    .exchange()
                    .expectStatus()
                    .isOk();
            http.delete()
                    .uri("/api/v1/items/" + ids.encode(Resource.ITEM, archivedItemId))
                    .headers(headers -> headers.setBearerAuth(token))
                    .exchange()
                    .expectStatus()
                    .isOk();
            assertThat(events).allMatch(event -> event instanceof AuditEvent.Success);
            assertThat(
                            events.stream()
                                    .map(event -> ((AuditEvent.Success) event).eventType())
                                    .toList())
                    .containsExactly("item_updated", "item_sold", "item_deleted");
            assertThat(
                            db.sql("SELECT status FROM app_item.items WHERE id = :id")
                                    .bind("id", archivedItemId)
                                    .map((row, metadata) -> row.get("status", String.class))
                                    .one()
                                    .block())
                    .isEqualTo("archived");
            assertThat(((AuditEvent.Success) events.getFirst()).attribute())
                    .anyMatch(
                            attribute ->
                                    attribute.Key().equals("target")
                                            && attribute.Value()
                                                    .equals(ids.encode(Resource.ITEM, itemId)));
        } finally {
            context.removeApplicationListener(listener);
        }
    }
}
