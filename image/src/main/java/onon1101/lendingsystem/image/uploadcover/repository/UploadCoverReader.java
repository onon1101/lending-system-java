package onon1101.lendingsystem.image.uploadcover.repository;

import onon1101.lendingsystem.image.uploadcover.OwnedItemCover;
import reactor.core.publisher.Mono;

public interface UploadCoverReader {

    Mono<OwnedItemCover> findOwnedItem(String itemId, long ownerId);
}
