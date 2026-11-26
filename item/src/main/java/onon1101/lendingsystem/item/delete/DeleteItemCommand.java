package onon1101.lendingsystem.item.delete;

import onon1101.lendingsystem.shared.command.Command;

public record DeleteItemCommand(String itemId) implements Command {}
