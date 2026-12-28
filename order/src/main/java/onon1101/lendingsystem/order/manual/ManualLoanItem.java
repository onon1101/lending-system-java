package onon1101.lendingsystem.order.manual;

import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.ItemNameSnapshot;
import onon1101.lendingsystem.order.domain.LenderId;

import java.util.Objects;

public record ManualLoanItem(
        ItemId itemId,
        LenderId ownerId,
        ItemNameSnapshot nameSnapshot,
        boolean available
) {

    public ManualLoanItem {
        Objects.requireNonNull(
                itemId,
                "Item ID must not be null."
        );

        Objects.requireNonNull(
                ownerId,
                "Owner ID must not be null."
        );

        Objects.requireNonNull(
                nameSnapshot,
                "Name snapshot must not be null."
        );
    }

    public boolean belongsTo(LenderId lenderId) {
        return lenderId
                .equals(lenderId);
    }

    public boolean canBeBorrowed() {
        return available;
    }
}
