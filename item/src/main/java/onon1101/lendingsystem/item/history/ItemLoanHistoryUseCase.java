package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Mono;

public interface ItemLoanHistoryUseCase {
    Mono<Result<ItemLoanHistoryResult>> list(String itemId, PageSpec page);
}
