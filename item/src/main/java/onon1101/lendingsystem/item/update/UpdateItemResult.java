package onon1101.lendingsystem.item.update;

import java.time.Instant;
import onon1101.lendingsystem.shared.command.CommandResult;

public record UpdateItemResult(String itemId, String name, String description, Instant updatedAt)
        implements CommandResult {}
