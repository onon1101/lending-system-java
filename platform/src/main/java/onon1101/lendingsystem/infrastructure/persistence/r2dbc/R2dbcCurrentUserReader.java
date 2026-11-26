package onon1101.lendingsystem.infrastructure.persistence.r2dbc;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserReader;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCurrentUserReader implements CurrentUserReader {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcCurrentUserReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<CurrentUserContext> findByPrivateId(long privateUserId) {
        String sql =
                """
                SELECT
                    users.id AS private_user_id,
                    users.username,
                    users.status,
                    users.email
                FROM users
                WHERE users.id = :privateUserId
                LIMIT 1
                """;

        return databaseClient
                .sql(sql)
                .bind("privateUserId", privateUserId)
                .map(
                        (row, metadata) ->
                                new CurrentUserContext(
                                        require(row.get("private_user_id", Long.class)),
                                        externalIds.encode(
                                                Resource.USER,
                                                require(row.get("private_user_id", Long.class))),
                                        require(row.get("username", String.class)),
                                        require(row.get("email", String.class)),
                                        require(row.get("status", String.class))))
                .one();
    }

    private static <T> T require(T value) {
        if (value == null) {
            throw new IllegalStateException("Required current-user column was null");
        }
        return value;
    }
}
