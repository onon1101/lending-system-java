package onon1101.lendingsystem.order.port;

import java.time.Instant;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface LoanItemStateWriter {
    Mono<Void> markBorrowed(long itemId, long ownerId, Instant occurredAt);
    Mono<Void> restoreAfterReturn(long itemId, long ownerId, Instant occurredAt);
}
