package onon1101.lendingsystem.order.manual.error;

import java.util.Objects;

public final class ManualLoanRejectedException
        extends RuntimeException {

    private final CreateManualLoanDomainError error;

    public ManualLoanRejectedException(
            CreateManualLoanDomainError error
    ) {
        super(
                Objects.requireNonNull(
                        error,
                        "Domain error must not be null."
                ).message()
        );

        this.error = error;
    }

    public CreateManualLoanDomainError error() {
        return error;
    }
}
