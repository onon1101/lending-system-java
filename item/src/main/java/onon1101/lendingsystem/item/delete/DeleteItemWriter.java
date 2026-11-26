package onon1101.lendingsystem.item.delete;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface DeleteItemWriter {

    Mono<Boolean> archiveOwnedItem(String itemId, long ownerId, Instant archivedAt);
}
