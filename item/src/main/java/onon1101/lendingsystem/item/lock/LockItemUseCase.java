package onon1101.lendingsystem.item.lock;

import onon1101.lendingsystem.item.domain.ItemId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface LockItemUseCase {
    /** Caller holds the transaction until the loan transition completes. */
    Mono<LockedItem> lock(ItemId id, Long requiredOwnerId);

    @org.springframework.modulith.NamedInterface("input")
    record LockedItem(ItemId id, long ownerId, String name, String status) {}
}
