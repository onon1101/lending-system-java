package onon1101.lendingsystem.item.publicList;

import java.time.Instant;
import onon1101.lendingsystem.item.domain.ItemAvailability;

public record PublicListedItem(
        String itemId,
        String ownerId,
        String ownerUsername,
        String name,
        String description,
        ItemAvailability availability,
        Instant createdAt,
        Instant updatedAt,
        String coverObjectKey,
        boolean isAdult) {}
