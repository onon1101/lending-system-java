package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import reactor.core.publisher.Flux;

public interface ListBorrowersReader {

    Flux<ListedBorrower> findByOwner(
            OwnerId ownerId,
            ListBorrowersQuery query
    );
}
