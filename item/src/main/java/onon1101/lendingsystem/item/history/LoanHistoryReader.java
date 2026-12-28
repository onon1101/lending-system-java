package onon1101.lendingsystem.item.history;

import java.util.List;
import onon1101.lendingsystem.item.domain.ItemId;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface LoanHistoryReader {
    Mono<List<ItemLoanHistoryEntry>> forOwner(ItemId item, long ownerId, PageSpec page);
}
