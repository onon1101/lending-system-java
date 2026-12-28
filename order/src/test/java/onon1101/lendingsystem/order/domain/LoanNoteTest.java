package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class LoanNoteTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void normalizesBlank(String value) {
        assertSame(LoanNote.EMPTY, LoanNote.of(value));
        assertEquals("", new LoanNote(value).value());
    }

    @Test
    void stripsWhitespace() {
        assertEquals("a", LoanNote.of(" a ").value());
    }

    @Test
    void keepsLines() {
        assertEquals("a\nb", LoanNote.of("a\nb").value());
    }

    @Test
    void acceptsLimit() {
        assertEquals(2000, LoanNote.of("a".repeat(2000)).value().length());
    }

    @Test
    void rejectsOverflow() {
        var error = assertThrows(ManualLoanDomainException.class,
                () -> LoanNote.of("a".repeat(2001)));
        assertEquals(ManualLoanDomainException.Reason.NOTE_TOO_LONG, error.reason());
    }

    @Test
    void empty() {
        assertTrue(LoanNote.empty().isEmpty());
    }

    @Test
    void valueEquality() {
        assertEquals(LoanNote.of("a"), new LoanNote(" a "));
    }
}
