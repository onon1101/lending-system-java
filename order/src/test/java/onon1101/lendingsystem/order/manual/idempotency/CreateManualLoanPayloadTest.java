package onon1101.lendingsystem.order.manual.idempotency;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;
import org.junit.jupiter.api.Test;

class CreateManualLoanPayloadTest {
    private CreateManualLoanPayload payload(String key, Instant time, String note) {
        return CreateManualLoanPayload.from(new CreateManualLoanCommand(
                key, ItemId.of(100), BorrowerRefId.of(200), time, null, note));
    }

    @Test
    void excludesKey() {
        assertEquals(payload("a", null, "note"), payload("b", null, "note"));
    }

    @Test
    void preservesMissingTime() {
        assertNull(payload("a", null, null).borrowedAt());
    }

    @Test
    void normalizesMissingNote() {
        assertEquals("", payload("a", null, null).note());
    }

    @Test
    void normalizesWhitespace() {
        assertEquals(payload("a", null, " note "), payload("a", null, "note"));
    }

    @Test
    void distinguishesNotes() {
        assertNotEquals(payload("a", null, "a"), payload("a", null, "b"));
    }

    @Test
    void distinguishesTimes() {
        assertNotEquals(payload("a", Instant.EPOCH, null), payload("a", Instant.EPOCH.plusSeconds(1), null));
    }

    @Test
    void preservesIds() {
        assertEquals(new CreateManualLoanPayload(100, 200, null, "", null), payload("a", null, null));
    }
}
