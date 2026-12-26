package onon1101.lendingsystem.user.borrower.list;

import onon1101.lendingsystem.user.domain.UserId;
import reactor.core.publisher.Flux;

public interface ListBorrowersReader {

    Flux<ListedBorrower> findByOwner(
            UserId ownerId,
            ListBorrowersQuery query
    );
}
