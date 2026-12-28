package onon1101.lendingsystem.integration.order.borrower;

import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerQuery;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerResult;
import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;

import java.util.Objects;

/**
 * 手動借閱流程的跨模組模型轉換。
 */
public final class ManualLoanBorrowerMapper {

    private ManualLoanBorrowerMapper() {}

    /**
     * 將 Order Domain 的查詢條件轉換為
     * Borrower Module 的查詢模型。
     */
    public static LookupBorrowerQuery toQuery(
            LenderId lenderId,
            BorrowerRefId borrowerRefId
    ) {
        Objects.requireNonNull(lenderId,
                "Lender ID must not be null");
        Objects.requireNonNull(borrowerRefId,
                "Borrower Ref ID must not be null");

        return new LookupBorrowerQuery(
                OwnerId.of(lenderId.value()),
                BorrowerId.of(borrowerRefId.value())
        );
    }

    /**
     * 將 Borrower Module 的查詢結果轉換為
     * Order Domain 的借閱者引用。
     */
    public static BorrowerReference toReference(
            LookupBorrowerResult result
    ) {
        Objects.requireNonNull(
                result,
                "Lookup borrower result must not be null."
        );

        return new BorrowerReference(
                BorrowerRefId.of(result.borrowerId().value()),
                BorrowerNameSnapshot.of(result.displayName().value())
        );
    }
}
