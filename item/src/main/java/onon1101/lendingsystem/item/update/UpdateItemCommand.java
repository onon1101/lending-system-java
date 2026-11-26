package onon1101.lendingsystem.item.update;

import onon1101.lendingsystem.shared.command.Command;

public record UpdateItemCommand(String itemId, String name, String description)
        implements Command {}
