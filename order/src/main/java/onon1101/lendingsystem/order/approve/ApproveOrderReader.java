package onon1101.lendingsystem.order.approve;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface ApproveOrderReader {

    Mono<OrderItem> lockItemForOrder(String orderId, long lenderId);

    Mono<PendingOrder> findOrderForUpdate(String orderId, long lenderId, long itemId);

    record OrderItem(long id, long ownerId, String status) {}

    record PendingOrder(long id, String status, Instant requestedAt) {}
}
