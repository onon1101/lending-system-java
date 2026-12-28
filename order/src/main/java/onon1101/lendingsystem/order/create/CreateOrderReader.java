package onon1101.lendingsystem.order.create;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface CreateOrderReader {

    Mono<OrderItem> findItemForUpdate(String itemId);

    record OrderItem(long id, long ownerId, String name, boolean acceptsRequests) {}
}
