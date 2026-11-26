package onon1101.lendingsystem.order.create;

import java.time.Instant;
import java.time.LocalDate;
import reactor.core.publisher.Mono;

public interface CreateOrderWriter {

    Mono<String> create(NewOrder order);

    record NewOrder(
            long itemId,
            long borrowerId,
            long lenderId,
            String itemNameSnapshot,
            LocalDate plannedBorrowDate,
            LocalDate plannedReturnDate,
            Instant requestedAt) {}
}
