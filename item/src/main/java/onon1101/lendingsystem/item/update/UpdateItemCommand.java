package onon1101.lendingsystem.item.update;

import java.util.Objects;
import onon1101.lendingsystem.item.domain.ItemDetails;
import onon1101.lendingsystem.shared.command.Command;

public record UpdateItemCommand(
        String itemId,
        String name,
        String description,
        ItemDetails details,
        UpdateItemAvailability availability)
        implements Command {

    public UpdateItemCommand {
        Objects.requireNonNull(details, "Item details must not be null.");
    }
}
