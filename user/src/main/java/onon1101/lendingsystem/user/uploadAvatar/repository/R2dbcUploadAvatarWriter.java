package onon1101.lendingsystem.user.uploadAvatar.repository;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

@Repository
public class R2dbcUploadAvatarWriter
        implements UploadAvatarWriter {

    private final DatabaseClient databaseClient;

    public R2dbcUploadAvatarWriter(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> replace(
            long userId,
            Optional<String> expectedKey,
            String newKey,
            Instant updatedAt
    ) {
        var statement = databaseClient
                .sql("""
                        UPDATE app_user.users
                        SET avatar_object_key = :newKey,
                            updated_at = :updatedAt
                        WHERE id = :userId
                            AND status = 'active'
                            AND avatar_object_key
                                IS NOT DISTINCT FROM :expectedKey
                        """)
                .bind("userId", userId)
                .bind("newKey", newKey)
                .bind("updatedAt", updatedAt.atOffset(ZoneOffset.UTC));

        if (expectedKey.isPresent()) {
            statement = statement.bind("expectedKey", expectedKey.get());
        } else {
            statement = statement.bindNull(
                    "expectedKey",
                    String.class
            );
        }

        return statement
                .fetch()
                .rowsUpdated()
                .map(count -> count == 1L);
    }
}
