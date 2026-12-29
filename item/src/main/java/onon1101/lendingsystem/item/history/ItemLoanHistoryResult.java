package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.shared.pagination.PageSpec;
import onon1101.lendingsystem.shared.pagination.Slice;

import java.util.List;

public record ItemLoanHistoryResult(
        PageSpec page,
        Slice<ItemLoanHistoryEntry> history,
        java.time.Instant soldAt,
        java.time.LocalDate purchaseDate) {

    public static ItemLoanHistoryResult from(
            List<ItemLoanHistoryEntry> fetchedEntries, PageSpec page) {
        return new ItemLoanHistoryResult(page, Slice.from(fetchedEntries, page), null, null);
    }
}
