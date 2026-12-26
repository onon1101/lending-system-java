package onon1101.lendingsystem.user.borrower.list;

import java.util.List;

public record ListBorrowersResult(
        List<ListedBorrower> borrowers,
        int page,
        int size,
        boolean hasNext
) {
    public ListBorrowersResult {
        borrowers = List.copyOf(borrowers);
    }
}
