package onon1101.lendingsystem.item.publicList;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PublicListItemReader {
    Flux<PublicListedItem> findAllPublicItems(PublicListItemsQuery query);
    Mono<PublicListedItem> findPublicItem(String itemId);
}
