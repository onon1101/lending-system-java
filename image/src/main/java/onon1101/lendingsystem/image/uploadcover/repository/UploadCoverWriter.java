package onon1101.lendingsystem.image.uploadcover.repository;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface UploadCoverWriter {

    Mono<Boolean> replace(
            String itemId, long ownerId, String expectedKey, String newKey, Instant updateAt);
}
