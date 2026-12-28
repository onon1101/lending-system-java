package onon1101.lendingsystem.order.reject;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface RejectOrderUseCase {
    Mono<Result<RejectOrderResult>> reject(RejectOrderCommand command);
}
