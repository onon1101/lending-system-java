package onon1101.lendingsystem.order.borrow;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface BorrowOrderUseCase {
    Mono<Result<BorrowOrderResult>> borrow(
            BorrowOrderCommand command
    );
}
