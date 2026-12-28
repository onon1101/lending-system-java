package onon1101.lendingsystem.item.retrieve;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface RetrieveItemUseCase {
    Mono<Result<RetrieveItemResult>> retrieve(String itemId);
}
