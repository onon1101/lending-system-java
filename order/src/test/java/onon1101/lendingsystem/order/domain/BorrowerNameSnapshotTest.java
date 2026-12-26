package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class BorrowerNameSnapshotTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectsMissingName(String name) {
        assertThrows(IllegalArgumentException.class, () -> BorrowerNameSnapshot.of(name));
    }

    @Test
    void preservesInternalSpaces() {
        assertEquals("同事 小明", BorrowerNameSnapshot.of("  同事 小明  ").value());
    }

    @Test
    void checksLengthAfterStripping() {
        String name = "王".repeat(100);
        assertEquals(name, BorrowerNameSnapshot.of(" " + name + " ").value());
        assertThrows(IllegalArgumentException.class, () -> BorrowerNameSnapshot.of(name + "王"));
    }

    @Test
    void comparesByCapturedName() {
        var original = BorrowerNameSnapshot.of("小明");
        assertEquals(original, BorrowerNameSnapshot.of(" 小明 "));
        assertNotEquals(original, BorrowerNameSnapshot.of("前同事小明"));
    }
}
