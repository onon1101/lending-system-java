package onon1101.lendingsystem.order.manual.idempotency;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.CreateManualLoanResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CreateManualLoanReceiptTest {
    private final Instant start = Instant.EPOCH;
    private final Instant now = start.plusSeconds(1);
    private final CreateManualLoanResult result = new CreateManualLoanResult(
            900, ItemId.of(100), BorrowerRefId.of(200), BorrowerNameSnapshot.of("王小明"),
            ItemNameSnapshot.of("相機"), LoanSource.MANUAL, LoanStatus.BORROWED, start, null, now);
    private final CreateManualLoanReceipt receipt = CreateManualLoanReceipt.from(result);
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void mapsStorageValues() {
        assertEquals(new CreateManualLoanReceipt(900, 100, 200, "王小明", "相機",
                "manual", "borrowed", start, null, now), receipt);
    }

    @Test
    void restoresResult() {
        assertEquals(result, receipt.toResult());
    }

    @Test
    void roundTripsJson() {
        var restored = mapper.readValue(mapper.writeValueAsString(receipt), CreateManualLoanReceipt.class);
        assertEquals(result, restored.toResult());
    }

    @Test
    void excludesPrivateFields() {
        var json = mapper.readTree(mapper.writeValueAsString(receipt));
        assertFalse(json.has("note") || json.has("manualNote") || json.has("idempotencyKey"));
    }
}
