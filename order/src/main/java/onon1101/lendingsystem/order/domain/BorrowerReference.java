package onon1101.lendingsystem.order.domain;

import java.util.Objects;

@org.springframework.modulith.NamedInterface("contracts")
public record BorrowerReference (
    BorrowerRefId borrowerRefId,
    BorrowerNameSnapshot borrowerNameSnapshot
) {

    public BorrowerReference {
        Objects.requireNonNull(
                borrowerRefId,
                "Borrower reference must not be null."
        );

        Objects.requireNonNull(
                borrowerNameSnapshot,
                "Borrower name snapshot must not be null."
        );
    }

    public BorrowerNameSnapshot nameSnapshot() {
        return borrowerNameSnapshot;
    }
}
