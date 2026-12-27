package onon1101.lendingsystem.integration.order.borrower;

import static org.junit.jupiter.api.Assertions.assertEquals;

import onon1101.lendingsystem.borrower.domain.*;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerResult;
import onon1101.lendingsystem.order.domain.*;
import org.junit.jupiter.api.Test;

class BorrowerMapperTest {
    @Test
    void mapsRoles() {
        var command = BorrowerMapper.toCommand(LenderId.of(1), BorrowerUserId.of(2));
        assertEquals(OwnerId.of(1), command.ownerId());
        assertEquals(LinkedUserId.of(2), command.linkedUserId());
    }

    @Test
    void capturesReferenceAndName() {
        var ref = BorrowerMapper.toReference(new ResolveBorrowerResult(
                BorrowerId.of(101), BorrowerDisplayName.of("大衛")));
        assertEquals(BorrowerRefId.of(101), ref.borrowerRefId());
        assertEquals(BorrowerNameSnapshot.of("大衛"), ref.nameSnapshot());
    }
}
