package onon1101.lendingsystem.integration.order.borrower;

import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerCommand;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerResult;
import onon1101.lendingsystem.order.borrow.port.BorrowerReference;
import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;

public final class BorrowerMapper {

    private BorrowerMapper() {}

    public static ResolveBorrowerCommand toCommand(
            LenderId lenderId,
            BorrowerUserId borrowerUserId
    ) {
        return new ResolveBorrowerCommand(
                OwnerId.of(lenderId.value()),
                LinkedUserId.of(borrowerUserId.value())
        );
    }

    public static BorrowerReference toReference(
            ResolveBorrowerResult result
    ) {
        return new BorrowerReference(
                BorrowerRefId.of(result.borrowerId().value()),
                BorrowerNameSnapshot.of(result.displayName().value())
        );
    }
}
