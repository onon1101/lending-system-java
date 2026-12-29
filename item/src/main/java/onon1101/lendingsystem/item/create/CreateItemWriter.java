package onon1101.lendingsystem.item.create;

import java.time.Instant;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemDetails;
import onon1101.lendingsystem.item.domain.ItemName;
import reactor.core.publisher.Mono;

public interface CreateItemWriter {

    Mono<String> create(
            long ownerId,
            ItemName name,
            ItemDescription description,
            ItemDetails details,
            Instant now);
}
