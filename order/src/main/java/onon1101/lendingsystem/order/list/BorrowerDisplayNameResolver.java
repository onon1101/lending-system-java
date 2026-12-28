package onon1101.lendingsystem.order.list;

import java.util.Objects;
import onon1101.lendingsystem.order.domain.LoanSource;
import onon1101.lendingsystem.order.domain.LoanStatus;

public final class BorrowerDisplayNameResolver {
    private BorrowerDisplayNameResolver() {}

    public static String resolve(ListOrderQuery.Role role, LoanSource source, LoanStatus status,
                                 String username, String snapshot) {
        Objects.requireNonNull(role);
        Objects.requireNonNull(source);
        Objects.requireNonNull(status);
        if (role == ListOrderQuery.Role.BORROWER && source.isManual()) {
            throw new IllegalStateException("Manual loans cannot appear in borrower queries.");
        }
        boolean useSnapshot = role == ListOrderQuery.Role.LENDER
                && (source.isManual() || status.hasBeenBorrowed());
        String name = useSnapshot ? snapshot : username;
        if (name == null || name.isBlank()) {
            throw new IllegalStateException(useSnapshot ? "Missing borrower snapshot." : "Missing username.");
        }
        return name;
    }
}
