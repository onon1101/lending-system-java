package onon1101.lendingsystem.order.port;

import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface LoanItemLocker {
    Mono<Item> lock(ItemId id);
    Mono<Item> lockOwned(ItemId id, LenderId owner);

    @org.springframework.modulith.NamedInterface("output")
    record Item(ItemId id, LenderId owner, String name, String status) {}
}
