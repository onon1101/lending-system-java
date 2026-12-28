package onon1101.lendingsystem.item.delete;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface DeleteItemUseCase {
    Mono<Result<DeleteItemResult>> delete(DeleteItemCommand command);
}
