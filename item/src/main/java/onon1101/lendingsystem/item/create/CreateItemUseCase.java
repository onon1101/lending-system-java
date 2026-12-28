package onon1101.lendingsystem.item.create;

import reactor.core.publisher.Mono;

public interface CreateItemUseCase {
    Mono<CreateItemResult> create(CreateItemCommand command);
}
