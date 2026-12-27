package onon1101.lendingsystem.integration.borrower.user;

import static org.junit.jupiter.api.Assertions.assertEquals;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.user.domain.UserId;
import onon1101.lendingsystem.user.lookup.LookupUserResult;
import org.junit.jupiter.api.Test;

class BorrowerAccountMapperTest {
    @Test
    void mapsAccountId() {
        assertEquals(UserId.of(2), BorrowerAccountMapper.toQuery(LinkedUserId.of(2)).userId());
    }

    @Test
    void mapsDefaultName() {
        var user = new LookupUserResult(UserId.of(2), "david");
        assertEquals(BorrowerDisplayName.of("david"), BorrowerAccountMapper.toDisplayName(user));
    }
}
