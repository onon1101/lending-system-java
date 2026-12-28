package onon1101.lendingsystem.order.list;

import static org.junit.jupiter.api.Assertions.*;
import static onon1101.lendingsystem.order.list.ListOrderQuery.Role.*;
import static onon1101.lendingsystem.order.list.BorrowerDisplayNameResolver.resolve;

import onon1101.lendingsystem.order.domain.LoanSource;
import onon1101.lendingsystem.order.domain.LoanStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BorrowerDisplayNameResolverTest {
    @ParameterizedTest
    @EnumSource(LoanStatus.class)
    void accountNameBeforeHandoffAndSnapshotAfterwards(LoanStatus status) {
        String name = resolve(LENDER, LoanSource.REQUEST, status, "account", "nickname");
        assertEquals(status == LoanStatus.BORROWED || status == LoanStatus.RETURNED ? "nickname" : "account", name);
    }

    @ParameterizedTest
    @EnumSource(value = LoanStatus.class, names = {"BORROWED", "RETURNED"})
    void manualWithoutAccount(LoanStatus status) {
        assertEquals("王小明", resolve(LENDER, LoanSource.MANUAL, status, null, "王小明"));
    }

    @Test
    void hidesNicknameFromApplicant() {
        assertEquals("account", resolve(BORROWER, LoanSource.REQUEST, LoanStatus.BORROWED, "account", "private"));
    }

    @Test
    void rejectsManualInBorrowerView() {
        assertThrows(IllegalStateException.class,
                () -> resolve(BORROWER, LoanSource.MANUAL, LoanStatus.BORROWED, null, "guest"));
    }

    @Test
    void requiresSnapshot() {
        assertThrows(IllegalStateException.class,
                () -> resolve(LENDER, LoanSource.MANUAL, LoanStatus.RETURNED, null, null));
    }

    @Test
    void requiresAccountName() {
        assertThrows(IllegalStateException.class,
                () -> resolve(LENDER, LoanSource.REQUEST, LoanStatus.PENDING, null, null));
    }
}
