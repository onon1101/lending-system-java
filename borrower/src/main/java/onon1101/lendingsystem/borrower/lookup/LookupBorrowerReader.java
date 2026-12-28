package onon1101.lendingsystem.borrower.lookup;

import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import reactor.core.publisher.Mono;

/**
 * 借閱者查詢資料來源。
 */
public interface LookupBorrowerReader {

    /**
     * 查詢指定擁有者名單中的借閱者。
     */
    Mono<LookupBorrowerResult> findByOwnerAndId(
            OwnerId ownerId,
            BorrowerId borrowerId
    );
}
