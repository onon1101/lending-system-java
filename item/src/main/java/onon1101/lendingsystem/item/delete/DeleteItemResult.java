package onon1101.lendingsystem.item.delete;

import java.time.Instant;
import onon1101.lendingsystem.shared.command.CommandResult;

public record DeleteItemResult(String itemId, Instant archivedAt) implements CommandResult {}
