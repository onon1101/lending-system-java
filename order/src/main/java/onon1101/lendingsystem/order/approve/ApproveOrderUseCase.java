package onon1101.lendingsystem.order.approve;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface ApproveOrderUseCase {
    Mono<Result<ApproveOrderResult>> approve(ApproveOrderCommand command);
}
