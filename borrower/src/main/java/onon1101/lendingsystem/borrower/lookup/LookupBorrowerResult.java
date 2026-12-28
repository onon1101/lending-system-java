package onon1101.lendingsystem.borrower.lookup;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;

import java.util.Objects;

/**
 * 借閱者查詢結果。
 *
 * @param borrowerId 借閱者識別碼
 * @param displayName 借閱者目前的顯示名稱
 */
@org.springframework.modulith.NamedInterface("contracts")
public record LookupBorrowerResult(
        BorrowerId borrowerId,
        BorrowerDisplayName displayName
) {

    public LookupBorrowerResult {
        Objects.requireNonNull(
                borrowerId,
                "Borrower ID must not be null."
        );

        Objects.requireNonNull(
                displayName,
                "Display name must not be null."
        );
    }
}
