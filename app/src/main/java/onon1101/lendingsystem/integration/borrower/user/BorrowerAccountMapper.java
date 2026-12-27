package onon1101.lendingsystem.integration.borrower.user;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.user.domain.UserId;
import onon1101.lendingsystem.user.lookup.LookupUserQuery;
import onon1101.lendingsystem.user.lookup.LookupUserResult;

public final class BorrowerAccountMapper {

    private BorrowerAccountMapper() {}

    public static LookupUserQuery toQuery(
            LinkedUserId linkedUserId
    ) {
        return new LookupUserQuery(
                UserId.of(
                        linkedUserId.value()
                )
        );
    }

    public static BorrowerDisplayName toDisplayName(
            LookupUserResult result
    ) {
        return BorrowerDisplayName.of(
                result.username()
        );
    }
}
