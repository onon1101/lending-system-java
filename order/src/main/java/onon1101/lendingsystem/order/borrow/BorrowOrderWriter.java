package onon1101.lendingsystem.order.borrow;

import java.time.Instant;
import java.util.Objects;

import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;
import reactor.core.publisher.Mono;

public interface BorrowOrderWriter {

    Mono<Boolean> borrow(
            BorrowTransition transition
    );

    record BorrowTransition(
            long orderId,
            LenderId lenderId,
            long itemId,
            BorrowerUserId borrowerUserId,
            BorrowerRefId borrowerRefId,
            BorrowerNameSnapshot borrowerNameSnapshot,
            Instant borrowedAt
    ) {
        public BorrowTransition {
            if (orderId <= 0 || itemId <= 0) {
                throw new IllegalArgumentException(
                        "Order ID and item ID must be positive."
                );
            }

            Objects.requireNonNull(lenderId);
            Objects.requireNonNull(borrowerUserId);
            Objects.requireNonNull(borrowerRefId);
            Objects.requireNonNull(borrowerNameSnapshot);
            Objects.requireNonNull(borrowedAt);
        }
    }
}
