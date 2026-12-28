package onon1101.lendingsystem.order.cancel;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface CancelOrderUseCase {
    Mono<Result<CancelOrderResult>> cancel(CancelOrderCommand command);
}
