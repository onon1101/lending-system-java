package onon1101.lendingsystem.borrower.update;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.borrower.domain.Borrower;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import reactor.core.publisher.Mono;

public interface UpdateBorrowerRepository {

    Mono<Borrower> findForUpdate(
            BorrowerId borrowerId,
            OwnerId ownerId
    );

    Mono<Void> updateDisplayName(
            Borrower borrower
    );
}
