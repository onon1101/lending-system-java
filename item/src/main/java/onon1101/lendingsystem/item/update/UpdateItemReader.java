package onon1101.lendingsystem.item.update;

import onon1101.lendingsystem.item.domain.Item;
import reactor.core.publisher.Mono;

public interface UpdateItemReader {

    Mono<Item> finOwnedItem(String itemId, long ownerId);
}
