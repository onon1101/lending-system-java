package onon1101.lendingsystem.order.borrow.port;

import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;

import java.util.Objects;

public record BorrowerReference(
        BorrowerRefId borrowerRefId,
        BorrowerNameSnapshot nameSnapshot
) {

    public BorrowerReference {
        Objects.requireNonNull(
                borrowerRefId, "Borrower reference must not be null"
        );

        Objects.requireNonNull(
                nameSnapshot, "Borrower name snapshot must not be null"
        );
    }
}
