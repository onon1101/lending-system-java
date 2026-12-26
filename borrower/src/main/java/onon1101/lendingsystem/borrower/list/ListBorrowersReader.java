package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.shared.domain.UserId;
import reactor.core.publisher.Flux;

public interface ListBorrowersReader {

    Flux<ListedBorrower> findByOwner(
            UserId ownerId,
            ListBorrowersQuery query
    );
}
