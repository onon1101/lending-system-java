package onon1101.lendingsystem.integration.image;

import java.time.Instant;
import onon1101.lendingsystem.application.media.CoverAccess;
import onon1101.lendingsystem.item.uploadCover.ManageCoverUseCase;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("adapters")
public record ItemCoverAdapter(ManageCoverUseCase items) implements CoverAccess {
    @Override
    public Mono<Cover> findOwnedItem(String itemId, long ownerId) {
        return items.findOwnedItem(itemId, ownerId).map(cover -> new Cover(cover.objectKey()));
    }

    @Override
    public Mono<Boolean> replace(String itemId, long ownerId, String expected, String next, Instant at) {
        return items.replace(itemId, ownerId, expected, next, at);
    }
}
