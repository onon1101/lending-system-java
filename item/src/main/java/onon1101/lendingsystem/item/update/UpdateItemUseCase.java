package onon1101.lendingsystem.item.update;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface UpdateItemUseCase {
    Mono<Result<UpdateItemResult>> update(UpdateItemCommand command);
}
