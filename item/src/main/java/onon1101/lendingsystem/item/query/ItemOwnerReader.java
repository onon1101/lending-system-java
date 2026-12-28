package onon1101.lendingsystem.item.query;

import java.util.Collection;
import java.util.Map;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface ItemOwnerReader {
    @org.springframework.modulith.NamedInterface("output")
    record Owner(String username, boolean active) {}
    Mono<Map<Long, Owner>> findOwners(Collection<Long> ids);
}
