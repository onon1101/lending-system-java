package onon1101.lendingsystem.item.loanState;

import java.time.Instant;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface ItemLoanStateUseCase {
    Mono<Void> markBorrowed(long itemId, long ownerId, Instant occurredAt);
    Mono<Void> restoreAfterReturn(long itemId, long ownerId, Instant occurredAt);
}
