package onon1101.lendingsystem.order.history;

import java.time.Instant;
import java.util.List;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface LoanHistoryUseCase {
    @org.springframework.modulith.NamedInterface("input")
    record Entry(long loanId, String borrowerName, String status, Instant borrowedAt, Instant returnedAt) {}
    Mono<List<Entry>> forLender(ItemId item, LenderId lender, PageSpec page);
}
