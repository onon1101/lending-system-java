package onon1101.lendingsystem.item.uploadImage.repository;

import reactor.core.publisher.Mono;

public interface UploadImageReader {
    Mono<Boolean> isOwnedItem(String itemId, long ownerId);
}
