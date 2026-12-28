package onon1101.lendingsystem.item.list;

import reactor.core.publisher.Mono;

public interface ListItemsUseCase {
    Mono<ListItemsResult> list(ListItemsQuery query);
}
