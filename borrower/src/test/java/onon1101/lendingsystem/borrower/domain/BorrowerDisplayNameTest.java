package onon1101.lendingsystem.borrower.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BorrowerDisplayNameTest {

    @Test
    void shouldAcceptName() {
        assertEquals("小明", BorrowerDisplayName.of("小明").value());
    }

    @Test
    void shouldStripWhitespace() {
        assertEquals("小明", BorrowerDisplayName.of("  小明  ").value());
    }

    @Test
    void shouldPreserveSpaces() {
        assertEquals("王 小明", BorrowerDisplayName.of("王 小明").value());
    }

    @Test
    void shouldAcceptLimit() {
        assertEquals(100, BorrowerDisplayName.of("a".repeat(100)).value().length());
    }

    @Test
    void shouldStripBeforeValidation() {
        assertEquals("a".repeat(100), BorrowerDisplayName.of(" " + "a".repeat(100) + " ").value());
    }

    @Test
    void shouldRejectNull() {
        assertThrows(BorrowerDomainException.class, () -> BorrowerDisplayName.of(null));
    }

    @Test
    void shouldRejectEmpty() {
        assertThrows(BorrowerDomainException.class, () -> BorrowerDisplayName.of(""));
    }

    @Test
    void shouldRejectBlank() {
        assertThrows(BorrowerDomainException.class, () -> BorrowerDisplayName.of("   "));
    }

    @Test
    void shouldRejectWhitespace() {
        assertThrows(BorrowerDomainException.class, () -> BorrowerDisplayName.of("\t\n"));
    }

    @Test
    void shouldRejectLongName() {
        assertThrows(BorrowerDomainException.class, () -> BorrowerDisplayName.of("a".repeat(101)));
    }
}
