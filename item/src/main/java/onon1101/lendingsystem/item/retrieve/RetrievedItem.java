package onon1101.lendingsystem.item.retrieve;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.item.query.VisibleItem;

public record RetrievedItem(
        String itemId,
        String ownerId,
        String ownerUsername,
        String name,
        String description,
        ItemAvailability availability,
        boolean ownedByViewer,
        Instant createdAt,
        Instant updatedAt,
        String coverObjectKey,
        String purchaseCurrency,
        BigDecimal purchasePrice,
        int quantity,
        boolean isAdult,
        String material,
        String author,
        String circle,
        LocalDate purchaseDate) {

    public static RetrievedItem from(VisibleItem item) {
        return new RetrievedItem(
                item.itemId(),
                item.ownerId(),
                item.ownerUsername(),
                item.name(),
                item.description(),
                item.availability(),
                item.ownedByViewer(),
                item.createdAt(),
                item.updatedAt(),
                item.coverObjectKey(),
                item.purchaseCurrency(),
                item.purchasePrice(),
                item.quantity(),
                item.isAdult(),
                item.material(),
                item.author(),
                item.circle(),
                item.purchaseDate());
    }

    public boolean canRequestBorrow() {
        return availability == ItemAvailability.AVAILABLE && !ownedByViewer;
    }
}
