package onon1101.lendingsystem.auth.forgotPassword;

import onon1101.lendingsystem.auth.commons.UserStatus;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcForgotPasswordAccountReader implements ForgotPasswordAccountReader {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcForgotPasswordAccountReader(
            DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<ForgotPasswordAccount> findByEmail(String email) {
        String sql =
                """
                SELECT
                    users.id,
                    users.username
                FROM users
                WHERE users.email = :email
                    AND users.email_verified = TRUE
                    AND users.status = :active
                LIMIT 1;
                """;

        return databaseClient
                .sql(sql)
                .bind("email", email)
                .bind("active", UserStatus.ACTIVE.value())
                .map(
                        (row, metadata) ->
                                new ForgotPasswordAccount(
                                        externalIds.encode(
                                                Resource.USER, require(row.get("id", Long.class))),
                                        require(row.get("username", String.class))))
                .one();
    }

    private static <T> T require(T value) {
        if (value == null) throw new IllegalStateException("Required account column was null");
        return value;
    }
}
