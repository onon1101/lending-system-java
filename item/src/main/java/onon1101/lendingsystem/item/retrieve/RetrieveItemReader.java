package onon1101.lendingsystem.item.retrieve;

import reactor.core.publisher.Mono;

public interface RetrieveItemReader {

    Mono<RetrievedItem> findVisibleItem(String itemId, long viewId);
}
