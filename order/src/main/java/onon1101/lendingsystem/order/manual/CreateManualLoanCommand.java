package onon1101.lendingsystem.order.manual;

import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.ItemId;

import java.time.Instant;
import java.util.Objects;

public record CreateManualLoanCommand(
        ItemId itemId,
        BorrowerRefId borrowerRefId,
        Instant borrowedAt,
        String note
) {

    public CreateManualLoanCommand {
        Objects.requireNonNull(
                itemId,
                "Item ID must not be null."
        );

        Objects.requireNonNull(
                borrowerRefId,
                "Borrower ID must not be null."
        );
    }
}
