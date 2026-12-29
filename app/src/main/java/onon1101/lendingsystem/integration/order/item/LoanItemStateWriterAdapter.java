package onon1101.lendingsystem.integration.order.item;

import java.time.Instant;
import onon1101.lendingsystem.item.loanState.ItemLoanStateUseCase;
import onon1101.lendingsystem.order.port.LoanItemStateWriter;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("adapters")
public record LoanItemStateWriterAdapter(ItemLoanStateUseCase items) implements LoanItemStateWriter {
    @Override
    public Mono<Void> markBorrowed(long itemId, long ownerId, Instant occurredAt) {
        return items.markBorrowed(itemId, ownerId, occurredAt);
    }

    @Override
    public Mono<Void> restoreAfterReturn(long itemId, long ownerId, Instant occurredAt) {
        return items.restoreAfterReturn(itemId, ownerId, occurredAt);
    }
}
