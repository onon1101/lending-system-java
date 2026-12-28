package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class LoanStatusTest {
    @ParameterizedTest
    @EnumSource(LoanStatus.class)
    void roundTrips(LoanStatus status) {
        assertSame(status, LoanStatus.fromValue(status.value()));
    }

    @ParameterizedTest
    @CsvSource({
            "pending, false, false, false, false",
            "approved, true, false, false, false",
            "borrowed, true, false, true, true",
            "returned, false, true, true, false",
            "rejected, false, true, false, false",
            "cancelled, false, true, false, false"
    })
    void flags(String value, boolean active, boolean closed, boolean borrowed, boolean returnable) {
        var status = LoanStatus.fromValue(value);
        assertEquals(active, status.isActive());
        assertEquals(closed, status.isClosed());
        assertEquals(borrowed, status.hasBeenBorrowed());
        assertEquals(returnable, status.canReturn());
    }

    @Test
    void rejectsUnknown() {
        assertThrows(IllegalArgumentException.class, () -> LoanStatus.fromValue("BORROWED"));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> LoanStatus.fromValue(null));
    }
}
