package onon1101.lendingsystem.shared.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserIdTest {

    @Test
    void shouldCreatePositiveId() {
        assertEquals(1L, UserId.of(1L).value());
    }

    @Test
    void shouldRejectZero() {
        assertThrows(IllegalArgumentException.class, () -> UserId.of(0));
    }

    @Test
    void shouldRejectNegative() {
        assertThrows(IllegalArgumentException.class, () -> UserId.of(-1));
    }

    @Test
    void shouldCompareByValue() {
        assertEquals(UserId.of(1), UserId.of(1));
    }
}
