package onon1101.lendingsystem.borrower.update;

import onon1101.lendingsystem.borrower.domain.Borrower;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.shared.domain.UserId;
import reactor.core.publisher.Mono;

public interface UpdateBorrowerRepository {

    Mono<Borrower> findForUpdate(
            BorrowerId borrowerId,
            UserId ownerId
    );

    Mono<Void> updateDisplayName(
            Borrower borrower
    );
}
