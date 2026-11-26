package onon1101.lendingsystem.item.history;


import onon1101.lendingsystem.web.pagination.PaginationResponse;

import java.time.Instant;
import java.util.List;

public record ItemLoanHistoryResponse(
        List<EntryResponse> entries,
        PaginationResponse pagination) {

    public static ItemLoanHistoryResponse from(ItemLoanHistoryResult result) {
        var history = result.history();
        var page = result.page();

        List<EntryResponse> entries = history.items().stream()
                .map(EntryResponse::from)
                .toList();

        return new ItemLoanHistoryResponse(
                entries,
                new PaginationResponse(page.page(), page.size(), history.hasNext()));
    }

    public record EntryResponse(
            String orderId,
            String borrowerUsername,
            String status,
            Instant borrowedAt,
            Instant dueAt,
            Instant returnedAt) {

        private static EntryResponse from(ItemLoanHistoryEntry entry) {
            return new EntryResponse(
                    entry.orderId(),
                    entry.borrowerUsername(),
                    entry.status(),
                    entry.borrowedAt(),
                    entry.dueAt(),
                    entry.returnedAt());
        }
    }
}
