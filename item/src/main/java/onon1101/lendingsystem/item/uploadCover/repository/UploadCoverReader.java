package onon1101.lendingsystem.item.uploadCover.repository;

import reactor.core.publisher.Mono;

public interface UploadCoverReader {

    Mono<OwnedItemCover> findOwnedItem(String itemId, long ownerId);
}
