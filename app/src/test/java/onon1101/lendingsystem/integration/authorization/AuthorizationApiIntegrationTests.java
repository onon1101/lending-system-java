package onon1101.lendingsystem.integration.authorization;

import onon1101.lendingsystem.auth.login.token.AccessTokenService;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.integration.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.r2dbc.core.DatabaseClient;

class AuthorizationApiIntegrationTests extends AbstractApiIntegrationTest {
    @Autowired DatabaseClient db;
    @Autowired AccessTokenService tokens;
    @Autowired ExternalIdCodec externalIds;

    @Test
    void protectedApiObservesRoleAssignmentRevocationAndAccountStatus() {
        long userId =
                db.sql("INSERT INTO app_user.users (username, email) VALUES ('rbac', 'rbac@test')")
                        .filter(statement -> statement.returnGeneratedValues("id"))
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .block();
        String token = tokens.createToken(externalIds.encode(Resource.USER, userId), "rbac");
        getItems(token, 403);
        db.sql(
                        "INSERT INTO app_auth.user_roles (user_id, role_id) SELECT :id, id FROM app_auth.roles WHERE code = 'MEMBER'")
                .bind("id", userId)
                .fetch()
                .rowsUpdated()
                .block();
        getItems(token, 200);
        db.sql("DELETE FROM app_auth.user_roles WHERE user_id = :id")
                .bind("id", userId)
                .fetch()
                .rowsUpdated()
                .block();
        getItems(token, 403);
        db.sql("UPDATE app_user.users SET status = 'suspended' WHERE id = :id")
                .bind("id", userId)
                .fetch()
                .rowsUpdated()
                .block();
        http.get()
                .uri("/api/v1/user/whoami")
                .headers(h -> h.setBearerAuth(token))
                .exchange()
                .expectStatus()
                .isForbidden();
    }

    private void getItems(String token, int status) {
        http.get()
                .uri("/api/v1/items")
                .headers(h -> h.setBearerAuth(token))
                .exchange()
                .expectStatus()
                .isEqualTo(status);
    }
}
