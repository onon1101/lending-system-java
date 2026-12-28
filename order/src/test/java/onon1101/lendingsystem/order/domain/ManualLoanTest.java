package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.Instant;

class ManualLoanTest {
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");
    private final ItemId id = ItemId.of(1);
    private final LenderId lender = LenderId.of(2);
    private final BorrowerReference borrower = new BorrowerReference(
            BorrowerRefId.of(3), BorrowerNameSnapshot.of("小明"));
    private final ItemNameSnapshot name = ItemNameSnapshot.of("相機");
    private final LoanNote note = LoanNote.of("含電池");
    private final BorrowedAt time = BorrowedAt.of(now.minusSeconds(60), now);
    private final ManualLoan loan = ManualLoan.create(id, lender, lender, borrower, name, note, time, null, now);

    @Test
    void storesFields() {
        assertEquals(id, loan.itemId());
        assertEquals(lender, loan.lenderId());
        assertEquals(borrower, loan.borrower());
        assertEquals(note, loan.note());
        assertEquals(now, loan.createdAt());
    }

    @Test
    void manualSource() {
        assertSame(LoanSource.MANUAL, loan.source());
        assertFalse(loan.source().requiresApproval());
    }

    @Test
    void startsBorrowed() {
        assertSame(LoanStatus.BORROWED, loan.status());
        assertTrue(loan.status().isActive());
        assertTrue(loan.status().canReturn());
    }

    @Test
    void referencesBorrower() {
        assertEquals(BorrowerRefId.of(3), loan.borrower().borrowerRefId());
    }

    @Test
    void capturesBorrowerName() {
        assertEquals("小明", loan.borrower().nameSnapshot().value());
    }

    @Test
    void capturesItemName() {
        assertEquals("相機", loan.itemNameSnapshot().value());
    }

    @Test
    void allowsBackdating() {
        assertEquals(now.minusSeconds(60), loan.borrowedAt().value());
    }

    @Test
    void allowsEmptyNote() {
        var result = ManualLoan.create(id, lender, lender, borrower, name, LoanNote.empty(), time, null, now);
        assertTrue(result.note().isEmpty());
    }

    @Test
    void rejectsNonOwner() {
        var error = assertThrows(ManualLoanDomainException.class,
                () -> ManualLoan.create(id, lender, LenderId.of(4), borrower, name, note, time, null, now));
        assertEquals(ManualLoanDomainException.Reason.LENDER_NOT_ITEM_OWNER, error.reason());
    }

    @Test
    void requiresItemId() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(null, lender, lender, borrower, name, note, time, null, now));
    }

    @Test
    void requiresLender() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, null, lender, borrower, name, note, time, null, now));
    }

    @Test
    void requiresOwner() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, null, borrower, name, note, time, null, now));
    }

    @Test
    void requiresBorrower() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, lender, null, name, note, time, null, now));
    }

    @Test
    void requiresItemName() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, lender, borrower, null, note, time, null, now));
    }

    @Test
    void requiresNote() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, lender, borrower, name, null, time, null, now));
    }

    @Test
    void requiresBorrowedAt() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, lender, borrower, name, note, null, null, now));
    }

    @Test
    void requiresNow() {
        assertThrows(NullPointerException.class,
                () -> ManualLoan.create(id, lender, lender, borrower, name, note, time, null, null));
    }

    @Test
    void rejectsTimeAfterCreation() {
        var future = BorrowedAt.now(now.plusSeconds(1));
        var error = assertThrows(ManualLoanDomainException.class,
                () -> ManualLoan.create(id, lender, lender, borrower, name, note, future, null, now));
        assertEquals(ManualLoanDomainException.Reason.BORROWED_AT_IN_FUTURE, error.reason());
    }

    @Test
    void sameInstantReturnCreatesClosedLoan() {
        var end = ReturnedAt.of(time.value(), time.value(), now);
        var history = ManualLoan.create(id, lender, lender, borrower, name, note, time, end, now);
        assertEquals(LoanStatus.RETURNED, history.status());
        assertEquals(time.value(), history.returnedAt());
        assertFalse(history.status().canReturn());
        assertNull(loan.returnedAt());
    }
}
