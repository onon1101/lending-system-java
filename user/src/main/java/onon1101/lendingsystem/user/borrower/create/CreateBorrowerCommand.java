package onon1101.lendingsystem.user.borrower.create;

import onon1101.lendingsystem.shared.command.Command;

public record CreateBorrowerCommand(
        String idempotencyKey,
        String displayName
) implements Command {
}
