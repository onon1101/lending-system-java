package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Mono;

import java.util.List;

public interface ItemLoanHistoryReader {

    default Mono<java.time.LocalDate> findPurchaseDate(String itemId, long viewerId) {
        return Mono.empty();
    }

    default Mono<java.time.Instant> findSoldAt(String itemId, long viewerId) {
        return Mono.empty();
    }

    Mono<List<ItemLoanHistoryEntry>> findVisible(String itemId, long viewerId, PageSpec page);
}
