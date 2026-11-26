package onon1101.lendingsystem.order.reject;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface RejectOrderReader {

    Mono<OrderItem> lockItemForOrder(String orderId, long lenderId);

    Mono<LockedOrder> findOrderForUpdate(String orderId, long lenderId, long itemId);

    record OrderItem(long id, long ownerId) {}

    record LockedOrder(long id, String status, Instant requestedAt, Instant updatedAt) {}
}
