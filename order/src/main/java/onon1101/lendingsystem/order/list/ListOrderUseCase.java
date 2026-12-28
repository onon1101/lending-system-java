package onon1101.lendingsystem.order.list;

import reactor.core.publisher.Mono;

public interface ListOrderUseCase {
    Mono<ListOrderResult> list(ListOrderQuery query);
}
