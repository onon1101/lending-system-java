package onon1101.lendingsystem.auth.authorization;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcPermissionReader implements PermissionReader {

    private final DatabaseClient databaseClient;

    private final ActiveUserReader users;

    public R2dbcPermissionReader(DatabaseClient databaseClient, ActiveUserReader users) {
        this.users = users;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> hasPermission(long userId, String permission) {
        return users.isActive(userId).filter(Boolean.TRUE::equals)
                .flatMap(active -> databaseClient
                .sql(
                        """
                        SELECT EXISTS (
                            SELECT 1
                            FROM app_auth.user_roles ur
                            JOIN app_auth.role_permissions rp ON rp.role_id = ur.role_id
                            JOIN app_auth.permissions p ON p.id = rp.permission_id
                            WHERE ur.user_id = :userId
                                AND p.code = :permission
                        ) AS allowed
                        """)
                .bind("userId", userId)
                .bind("permission", permission)
                .map(((row, metadata) -> Boolean.TRUE.equals(row.get("allowed", Boolean.class))))
                .one())
                .defaultIfEmpty(false);
    }
}
