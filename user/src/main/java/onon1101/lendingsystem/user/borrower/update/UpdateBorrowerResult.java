package onon1101.lendingsystem.user.borrower.update;

import onon1101.lendingsystem.application.idempotency.IdempotencyResult;
import onon1101.lendingsystem.shared.command.CommandResult;

public record UpdateBorrowerResult(
        String borrowerId,
        String displayName
) implements CommandResult, IdempotencyResult {
}
