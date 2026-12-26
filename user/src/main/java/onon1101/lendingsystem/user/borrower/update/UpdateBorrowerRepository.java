package onon1101.lendingsystem.user.borrower.update;

import onon1101.lendingsystem.user.domain.Borrower;
import onon1101.lendingsystem.user.domain.BorrowerId;
import onon1101.lendingsystem.user.domain.UserId;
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
