package onon1101.lendingsystem.item.retrieve;

import java.time.Instant;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.shared.command.CommandResult;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RetrieveItemResult(
        String itemId,
        String ownerId,
        String ownerUsername,
        String name,
        String description,
        ItemAvailability availability,
        boolean ownedByCurrentUser,
        boolean canRequestBorrow,
        Instant createdAt,
        Instant updatedAt,
        String imageUrl,
        String purchaseCurrency,
        BigDecimal purchasePrice,
        int quantity,
        boolean isAdult,
        String material,
        String author,
        String circle,
        LocalDate purchaseDate)
        implements CommandResult {

    public static RetrieveItemResult from(RetrievedItem item) {
        return from(item, null);
    }

    public static RetrieveItemResult from(RetrievedItem item, String imageUrl) {
        return new RetrieveItemResult(
                item.itemId(),
                item.ownerId(),
                item.ownerUsername(),
                item.name(),
                item.description(),
                item.availability(),
                item.ownedByViewer(),
                item.canRequestBorrow(),
                item.createdAt(),
                item.updatedAt(),
                imageUrl,
                item.purchaseCurrency(),
                item.purchasePrice(),
                item.quantity(),
                item.isAdult(),
                item.material(),
                item.author(),
                item.circle(),
                item.purchaseDate());
    }
}
