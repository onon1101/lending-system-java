package onon1101.lendingsystem.item.publicList;

import reactor.core.publisher.Mono;

public interface PublicListItemUseCase {
    Mono<PublicListItemsResult> listPublic(PublicListItemsQuery query);

    Mono<PublicListItemsResult.ItemPreview> retrievePublic(String itemId);
}
