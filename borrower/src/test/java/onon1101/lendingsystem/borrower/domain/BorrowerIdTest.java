package onon1101.lendingsystem.borrower.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BorrowerIdTest {

    @Test
    void shouldCreatePositiveId() {
        assertEquals(1L, BorrowerId.of(1L).value());
    }

    @Test
    void shouldRejectZero() {
        assertThrows(IllegalArgumentException.class, () -> BorrowerId.of(0));
    }

    @Test
    void shouldRejectNegative() {
        assertThrows(IllegalArgumentException.class, () -> BorrowerId.of(-1));
    }

    @Test
    void shouldCompareByValue() {
        assertEquals(BorrowerId.of(1), BorrowerId.of(1));
    }
}
