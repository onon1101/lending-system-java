package onon1101.lendingsystem.user.lookup;

import onon1101.lendingsystem.user.domain.UserId;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.util.Objects;

@Repository
public class R2dbcLookupUserReader implements LookupUserReader {
    private static final String SELECT_USER = """
            SELECT
                id,
                username
            FROM app_user.users
            WHERE id = :userId
            """;

    private final DatabaseClient databaseClient;

    public R2dbcLookupUserReader(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<LookupUserResult> findById(UserId userId) {
        return databaseClient
                .sql(SELECT_USER)
                .bind("userId", userId.value())
                .map(((row, metadata) ->
                                new LookupUserResult(UserId.of(Objects.requireNonNull(
                                        row.get("id", Long.class))),
                                        row.get("username", String.class))
                        )
                )
                .one();
    }
}
