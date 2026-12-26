package onon1101.lendingsystem.user.borrower.update;

import onon1101.lendingsystem.shared.command.Command;

public record UpdateBorrowerCommand(
        String idempotencyKey,
        String borrowerId,
        String displayName
) implements Command {
}
