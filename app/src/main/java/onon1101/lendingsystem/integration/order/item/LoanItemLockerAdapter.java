package onon1101.lendingsystem.integration.order.item;

import onon1101.lendingsystem.item.lock.LockItemUseCase;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.port.LoanItemLocker;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("adapters")
public record LoanItemLockerAdapter(LockItemUseCase items) implements LoanItemLocker {
    @Override
    public Mono<Item> lock(ItemId id) {
        return acquire(id, null);
    }

    @Override
    public Mono<Item> lockOwned(ItemId id, LenderId owner) {
        return acquire(id, owner.value());
    }

    private Mono<Item> acquire(ItemId id, Long owner) {
        return items.lock(onon1101.lendingsystem.item.domain.ItemId.of(id.value()), owner)
                .map(item -> new Item(ItemId.of(item.id().value()), LenderId.of(item.ownerId()),
                        item.name(), item.status()));
    }
}
