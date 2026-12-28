package onon1101.lendingsystem.item.history;

import java.time.Instant;

@org.springframework.modulith.NamedInterface("contracts")
public record ItemLoanHistoryEntry(
        String orderId,
        String borrowerUsername,
        String status,
        Instant borrowedAt,
        Instant returnedAt
) {
}
