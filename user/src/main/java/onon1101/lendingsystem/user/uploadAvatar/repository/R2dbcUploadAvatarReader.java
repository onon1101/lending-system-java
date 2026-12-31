package onon1101.lendingsystem.user.uploadAvatar.repository;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.util.Optional;

@Repository
public class R2dbcUploadAvatarReader
implements UploadAvatarReader{

    private final DatabaseClient databaseClient;
    public R2dbcUploadAvatarReader(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Optional<String>> findAvatarObjectKey(
            long userId
    ) {
        return databaseClient
                .sql("""
                        SELECT avatar_object_key
                        FROM app_user.users
                        WHERE id = :userId
                            AND status = 'active'
                        """)
                .bind("userId", userId)
                .map((row, metadata) -> Optional.ofNullable(
                        row.get("avatar_object_key", String.class)
                ))
                .one();
    }
}
