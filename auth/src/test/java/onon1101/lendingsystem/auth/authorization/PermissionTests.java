package onon1101.lendingsystem.auth.authorization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.r2dbc.spi.ConnectionFactories;
import java.util.UUID;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

class PermissionTests {
    @Test
    void combinesRolesAndObservesRevocationAndSuspension() {
        var db =
                DatabaseClient.create(
                        ConnectionFactories.get(
                                "r2dbc:h2:mem:///permissions_"
                                        + UUID.randomUUID()
                                        + ";DB_CLOSE_DELAY=-1"));
        db.sql("CREATE SCHEMA app_auth").then().block();
        execute(db, "CREATE TABLE app_auth.user_roles (user_id BIGINT, role_id BIGINT)");
        execute(db, "CREATE TABLE app_auth.role_permissions (role_id BIGINT, permission_id BIGINT)");
        execute(db, "CREATE TABLE app_auth.permissions (id BIGINT, code VARCHAR(64))");
        execute(db, "INSERT INTO app_auth.user_roles VALUES (1, 10), (1, 20)");
        execute(db, "INSERT INTO app_auth.permissions VALUES (100, 'item:read'), (200, 'item:create')");
        execute(db, "INSERT INTO app_auth.role_permissions VALUES (10, 100), (20, 200)");
        var active = mock(ActiveUserReader.class);
        when(active.isActive(1)).thenReturn(Mono.just(true));
        when(active.isActive(999)).thenReturn(Mono.empty());
        var reader = new R2dbcPermissionReader(db, active);
        assertTrue(reader.hasPermission(1, "item:read").block());
        assertTrue(reader.hasPermission(1, "item:create").block());
        assertFalse(reader.hasPermission(1, "role:delete").block());
        assertFalse(reader.hasPermission(999, "item:read").block());
        execute(db, "DELETE FROM app_auth.user_roles WHERE role_id = 20");
        assertFalse(reader.hasPermission(1, "item:create").block());
        when(active.isActive(1)).thenReturn(Mono.just(false));
        assertFalse(reader.hasPermission(1, "item:read").block());
    }

    @Test
    void deniesMissingPermissionAndPropagatesDatabaseFailure() {
        var users = mock(CurrentUserProvider.class);
        var reader = mock(PermissionReader.class);
        var user = new CurrentUserContext(1, "public", "member", "member@test", "active");
        when(users.getCurrentUser()).thenReturn(Mono.just(user));
        var checker = new DefaultPermissionChecker(users, reader);
        when(reader.hasPermission(1, "item:read")).thenReturn(Mono.just(false));
        assertThrows(AccessDeniedException.class, () -> checker.require("item:read").block());
        when(reader.hasPermission(1, "item:read")).thenReturn(Mono.just(true));
        assertSame(user, checker.require("item:read").block());
        var failure = new IllegalStateException("database unavailable");
        when(reader.hasPermission(1, "item:read")).thenReturn(Mono.error(failure));
        assertSame(
                failure,
                assertThrows(
                        IllegalStateException.class, () -> checker.require("item:read").block()));
        assertThrows(IllegalArgumentException.class, () -> checker.require(" ").block());
    }

    private void execute(DatabaseClient db, String sql) {
        db.sql(sql).fetch().rowsUpdated().block();
    }
}
