package onon1101.lendingsystem.order.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class ItemIdTest {
    @ParameterizedTest
    @ValueSource(longs = {0, -1, -100})
    void rejectsNonPositive(long value) {
        assertThrows(IllegalArgumentException.class, () -> ItemId.of(value));
    }

    @Test
    void positive() {
        assertEquals(1L, ItemId.of(1).value());
    }

    @Test
    void valueEquality() {
        assertEquals(ItemId.of(1), new ItemId(1));
    }
}
