package onon1101.lendingsystem.item.history;

import java.time.Instant;

public record ItemLoanHistoryEntry(
        String orderId,
        String borrowerUsername,
        String status,
        Instant borrowedAt,
        Instant dueAt,
        Instant returnedAt
) {
}
