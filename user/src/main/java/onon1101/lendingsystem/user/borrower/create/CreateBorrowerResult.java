package onon1101.lendingsystem.user.borrower.create;

import onon1101.lendingsystem.application.idempotency.IdempotencyResult;
import onon1101.lendingsystem.shared.command.CommandResult;

public record CreateBorrowerResult(
        String borrowerId
) implements CommandResult, IdempotencyResult {
}
