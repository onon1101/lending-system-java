package onon1101.lendingsystem.order.returnOrder;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface ReturnOrderUseCase {
    Mono<Result<ReturnOrderResult>> returnOrder(ReturnOrderCommand command);
}
