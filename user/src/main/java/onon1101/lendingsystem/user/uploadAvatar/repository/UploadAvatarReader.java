package onon1101.lendingsystem.user.uploadAvatar.repository;

import reactor.core.publisher.Mono;

import java.util.Optional;

public interface UploadAvatarReader {

    Mono<Optional<String>> findAvatarObjectKey(
            long userId
    );
}
