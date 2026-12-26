package onon1101.lendingsystem.user.borrower.list;

import java.time.Instant;

public record ListedBorrower(
        String borrowerId,
        String displayName,
        boolean linked,
        Instant createdAt,
        Instant updatedAt
) {
}
