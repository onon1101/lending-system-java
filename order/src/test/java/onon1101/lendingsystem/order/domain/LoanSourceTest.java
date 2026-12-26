package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LoanSourceTest {
    @ParameterizedTest
    @EnumSource(LoanSource.class)
    void roundTripsDatabaseValue(LoanSource source) {
        assertSame(source, LoanSource.fromValue(source.value()));
    }

    @Test
    void requestRequiresApproval() {
        var source = LoanSource.fromValue("request");
        assertTrue(source.isRequest());
        assertFalse(source.isManual());
        assertTrue(source.requiresApproval());
    }

    @Test
    void manualSkipsApproval() {
        var source = LoanSource.fromValue("manual");
        assertTrue(source.isManual());
        assertFalse(source.isRequest());
        assertFalse(source.requiresApproval());
    }

    @Test
    void rejectsUnknownSource() {
        assertThrows(IllegalArgumentException.class, () -> LoanSource.fromValue("unknown"));
    }

    @Test
    void rejectsNullSource() {
        assertThrows(NullPointerException.class, () -> LoanSource.fromValue(null));
    }
}
