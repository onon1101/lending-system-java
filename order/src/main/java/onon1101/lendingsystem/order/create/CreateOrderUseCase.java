package onon1101.lendingsystem.order.create;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface CreateOrderUseCase {
    Mono<Result<CreateOrderResult>> create(CreateOrderCommand command);
}
