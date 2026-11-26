package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Mono;

import java.util.List;

public interface ItemLoanHistoryReader {

    Mono<List<ItemLoanHistoryEntry>> findForOwner(
            String itemId,
            long ownerId,
            PageSpec page
    );
}
