package onon1101.lendingsystem.order.port;

import java.util.Collection;
import java.util.Map;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface ParticipantNames {
    Mono<Map<Long, String>> findNames(Collection<Long> ids);
}
