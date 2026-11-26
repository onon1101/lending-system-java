package onon1101.lendingsystem.order.cancel;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface CancelOrderReader {

    Mono<OrderItem> lockItemForOrder(String orderId, long borrowerId);

    Mono<LockedOrder> findOrderForUpdate(String orderId, long borrowerId, long itemId);

    record OrderItem(long id, long ownerId, String status) {}

    record LockedOrder(
            long id, String status, Instant requestedAt, Instant updatedAt, Instant dueAt) {}
}
