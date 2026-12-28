package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.Instant;

class BorrowedAtTest {
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void defaultsToNow() {
        assertEquals(now, BorrowedAt.of(null, now).value());
    }

    @Test
    void acceptsNow() {
        assertEquals(now, BorrowedAt.of(now, now).value());
    }

    @Test
    void acceptsPast() {
        assertEquals(now.minusSeconds(1), BorrowedAt.of(now.minusSeconds(1), now).value());
    }

    @Test
    void rejectsFuture() {
        var error = assertThrows(ManualLoanDomainException.class,
                () -> BorrowedAt.of(now.plusSeconds(1), now));
        assertEquals(ManualLoanDomainException.Reason.BORROWED_AT_IN_FUTURE, error.reason());
    }

    @Test
    void rejectsFutureNano() {
        assertThrows(ManualLoanDomainException.class, () -> BorrowedAt.of(now.plusNanos(1), now));
    }

    @Test
    void requiresNow() {
        assertThrows(NullPointerException.class, () -> BorrowedAt.of(now, null));
    }

    @Test
    void factory() {
        assertEquals(now, BorrowedAt.now(now).value());
    }

    @Test
    void valueEquality() {
        var a = BorrowedAt.now(now);
        var b = BorrowedAt.of(now, now.plusSeconds(1));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(now.toString(), a.toString());
    }
}
