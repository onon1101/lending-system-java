package onon1101.lendingsystem.auth.login;

import java.time.OffsetDateTime;
import onon1101.lendingsystem.auth.commons.IdentityProvider;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcLoginAccountReader implements LoginAccountReader {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    private final LoginUserReader users;

    public R2dbcLoginAccountReader(DatabaseClient databaseClient, ExternalIdCodec externalIds,
                                   LoginUserReader users) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
        this.users = users;
    }

    @Override
    public Mono<LoginAccount> findByUsername(String username) {
        return users.findActive(username).flatMap(user -> databaseClient.sql("""
                SELECT c.password_hash, c.auth_identity_id, c.locked_until
                FROM app_auth.user_auth_identities i
                JOIN app_auth.user_password_credentials c ON c.auth_identity_id = i.id
                WHERE i.user_id = :userId AND i.provider = :provider
                """)
                .bind("userId", user.id())
                .bind("provider", IdentityProvider.PASSWORD.value())
                .map((row, meta) -> {
                    var until = row.get("locked_until", OffsetDateTime.class);
                    return new LoginAccount(user.id(), externalIds.encode(Resource.USER, user.id()),
                            user.username(), require(row.get("password_hash", String.class)), user.email(),
                            require(row.get("auth_identity_id", Long.class)),
                            until == null ? null : until.toInstant());
                }).one());
    }

    private static <T> T require(T value) {
        if (value == null) throw new IllegalStateException("Required login column was null");
        return value;
    }
}
