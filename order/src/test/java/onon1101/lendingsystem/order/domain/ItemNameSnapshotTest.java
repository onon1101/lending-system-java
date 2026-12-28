package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class ItemNameSnapshotTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsBlank(String name) {
        assertThrows(IllegalArgumentException.class, () -> ItemNameSnapshot.of(name));
    }

    @Test
    void storesName() {
        assertEquals("相機", ItemNameSnapshot.of("相機").value());
    }

    @Test
    void stripsWhitespace() {
        assertEquals("相機", ItemNameSnapshot.of(" 相機 ").value());
    }

    @Test
    void acceptsLimit() {
        assertEquals(100, ItemNameSnapshot.of("a".repeat(100)).value().length());
    }

    @Test
    void rejectsOverflow() {
        assertThrows(IllegalArgumentException.class, () -> ItemNameSnapshot.of("a".repeat(101)));
    }

    @Test
    void valueEquality() {
        assertEquals(ItemNameSnapshot.of("A"), new ItemNameSnapshot(" A "));
    }
}
