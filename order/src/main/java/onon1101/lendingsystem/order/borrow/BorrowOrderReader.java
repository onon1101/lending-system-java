package onon1101.lendingsystem.order.borrow;

import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;

import reactor.core.publisher.Mono;

import java.time.Instant;

public interface BorrowOrderReader {

    Mono<OrderItem> lockItemForOrder(
            String orderId,
            LenderId lenderId
    );

    Mono<LockedOrder> findOrderForUpdate(
            String orderId,
            LenderId lenderId,
            long itemId
    );

    record OrderItem(
            long id,
            LenderId ownerId,
            String status
    ) {}

    record LockedOrder(
            long id,
            BorrowerUserId borrowerUserId,
            String status,
            Instant requestedAt,
            Instant approvedAt,
            Instant updatedAt
    ) {}
}
