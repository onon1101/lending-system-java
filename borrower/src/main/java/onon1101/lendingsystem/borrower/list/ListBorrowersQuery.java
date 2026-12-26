package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.shared.pagination.PageSpec;

public record ListBorrowersQuery(
        PageSpec pagination
) {
}
