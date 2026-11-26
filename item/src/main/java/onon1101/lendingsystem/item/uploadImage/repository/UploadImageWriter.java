package onon1101.lendingsystem.item.uploadImage.repository;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface UploadImageWriter {
    Mono<SavedImage> append(
            String itemId, long ownerId, String objectKey, String contentType, Instant now);
}
