package onon1101.lendingsystem.item.create;

import onon1101.lendingsystem.application.idempotency.IdempotencyResult;
import onon1101.lendingsystem.shared.command.CommandResult;

public record CreateItemResult(String itemId) implements CommandResult, IdempotencyResult {}
