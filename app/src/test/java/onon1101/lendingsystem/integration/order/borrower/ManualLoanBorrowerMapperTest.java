package onon1101.lendingsystem.integration.order.borrower;

import static org.junit.jupiter.api.Assertions.*;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerResult;
import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.LenderId;
import org.junit.jupiter.api.Test;

class ManualLoanBorrowerMapperTest {
    @Test
    void mapsOwnerAndBorrowerId() {
        var query = ManualLoanBorrowerMapper.toQuery(LenderId.of(1), BorrowerRefId.of(101));
        assertEquals(OwnerId.of(1), query.ownerId());
        assertEquals(BorrowerId.of(101), query.borrowerId());
    }

    @Test
    void mapsReference() {
        var result = new LookupBorrowerResult(BorrowerId.of(101), BorrowerDisplayName.of("大衛"));
        var ref = ManualLoanBorrowerMapper.toReference(result);
        assertEquals(BorrowerRefId.of(101), ref.borrowerRefId());
        assertEquals(BorrowerNameSnapshot.of("大衛"), ref.nameSnapshot());
    }

    @Test
    void preservesAlias() {
        var result = new LookupBorrowerResult(BorrowerId.of(101), BorrowerDisplayName.of("公司同事大衛"));
        assertEquals("公司同事大衛", ManualLoanBorrowerMapper.toReference(result).nameSnapshot().value());
    }

    @Test
    void rejectsNullLender() {
        assertThrows(NullPointerException.class, () -> ManualLoanBorrowerMapper.toQuery(null, BorrowerRefId.of(1)));
    }

    @Test
    void rejectsNullReferenceId() {
        assertThrows(NullPointerException.class, () -> ManualLoanBorrowerMapper.toQuery(LenderId.of(1), null));
    }

    @Test
    void rejectsNullResult() {
        assertThrows(NullPointerException.class, () -> ManualLoanBorrowerMapper.toReference(null));
    }
}
