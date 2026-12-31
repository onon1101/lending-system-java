package onon1101.lendingsystem.user.uploadAvatar.repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Optional;

public interface UploadAvatarWriter {

    Mono<Boolean> replace(
            long userId,
            Optional<String> expectedKey,
            String newKey,
            Instant updatedAt
    );
}
