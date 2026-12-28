package onon1101.lendingsystem.item.uploadCover;

import java.time.Instant;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface ManageCoverUseCase {
    record Cover(String objectKey) {}
    Mono<Cover> findOwnedItem(String itemId, long ownerId);
    Mono<Boolean> replace(String itemId, long ownerId, String expected, String next, Instant at);
}
