package onon1101.lendingsystem.auth.authorization;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcPermissionReader {

    private final DatabaseClient databaseClient;

    public R2dbcPermissionReader(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Mono<Boolean> hasPermission(long userId, String permission) {
        return databaseClient
                .sql(
                        """
                        SELECT EXISTS (
                            SELECT 1
                            FROM users u
                            JOIN user_roles ur ON ur.user_id = u.id
                            JOIN role_permissions rp ON rp.role_id = ur.role_id
                            JOIN permissions p ON p.id = rp.permission_id
                            WHERE u.id = :userId
                                AND u.status = 'active'
                                AND p.code = :permission
                        ) AS allowed
                        """)
                .bind("userId", userId)
                .bind("permission", permission)
                .map(((row, metadata) -> Boolean.TRUE.equals(row.get("allowed", Boolean.class))))
                .one()
                .defaultIfEmpty(false);
    }
}
