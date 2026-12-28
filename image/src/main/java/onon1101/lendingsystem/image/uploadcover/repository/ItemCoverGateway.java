package onon1101.lendingsystem.image.uploadcover.repository;

import java.time.Instant;
import onon1101.lendingsystem.application.media.CoverAccess;
import onon1101.lendingsystem.image.uploadcover.OwnedItemCover;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class ItemCoverGateway implements UploadCoverReader, UploadCoverWriter {
    private final CoverAccess covers;

    public ItemCoverGateway(CoverAccess covers) {
        this.covers = covers;
    }

    @Override
    public Mono<OwnedItemCover> findOwnedItem(String itemId, long ownerId) {
        return covers.findOwnedItem(itemId, ownerId).map(cover -> new OwnedItemCover(cover.objectKey()));
    }

    @Override
    public Mono<Boolean> replace(String itemId, long ownerId, String expected, String next, Instant at) {
        return covers.replace(itemId, ownerId, expected, next, at);
    }
}
