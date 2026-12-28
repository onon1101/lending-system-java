package onon1101.lendingsystem.borrower.lookup;

import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;

import java.util.Objects;

/**
 * 查詢借閱者。
 *
 * @param ownerId 借閱者名單擁有者
 * @param borrowerId 借閱者識別碼
 */
@org.springframework.modulith.NamedInterface("contracts")
public record LookupBorrowerQuery(
        OwnerId ownerId,
        BorrowerId borrowerId
) {

    public LookupBorrowerQuery {
        Objects.requireNonNull(
                ownerId,
                "Owner ID must not be null."
        );

        Objects.requireNonNull(
                borrowerId,
                "Borrower ID must not be null."
        );
    }
}
