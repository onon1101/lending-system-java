package onon1101.lendingsystem.application.media;

import java.time.Instant;
import reactor.core.publisher.Mono;

/** Media metadata contract. Empty means no accessible target, a null key means no cover yet. */
public interface CoverAccess {
    record Cover(String objectKey) {}
    Mono<Cover> findOwnedItem(String itemId, long ownerId);
    Mono<Boolean> replace(String itemId, long ownerId, String expected, String next, Instant at);
}
