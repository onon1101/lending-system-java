package onon1101.lendingsystem.borrower.link;

import onon1101.lendingsystem.borrower.domain.Borrower;
import reactor.core.publisher.Mono;

public interface LinkBorrowerWriter {
    Mono<Void> link(Borrower borrower);
}
