package onon1101.lendingsystem.borrower.resolve;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.shared.command.CommandResult;

import java.util.Objects;

@org.springframework.modulith.NamedInterface("contracts")
public record ResolveBorrowerResult(
        BorrowerId borrowerId,
        BorrowerDisplayName displayName
) implements CommandResult {

    public ResolveBorrowerResult {
        Objects.requireNonNull(
                borrowerId,
                "Borrower ID must not be null."
        );

        Objects.requireNonNull(
                displayName,
                "Display name must not be null."
        );
    }
}
