package onon1101.lendingsystem.order.domain;

import java.util.Objects;

/**
 * 手動借閱領域規則例外。
 */
public final class ManualLoanDomainException
        extends RuntimeException {

    public enum Reason {

        BORROWED_AT_IN_FUTURE,

        BORROWED_AT_REQUIRED,

        RETURNED_AT_IN_FUTURE,

        RETURNED_AT_BEFORE_BORROWED_AT,

        NOTE_TOO_LONG,

        LENDER_NOT_ITEM_OWNER
    }

    private final Reason reason;

    private ManualLoanDomainException(
            Reason reason,
            String message
    ) {
        super(message);

        this.reason = Objects.requireNonNull(
                reason,
                "Reason must not be null."
        );
    }

    public Reason reason() {
        return reason;
    }

    public static ManualLoanDomainException borrowedAtInFuture() {
        return new ManualLoanDomainException(
                Reason.BORROWED_AT_IN_FUTURE,
                "Borrowed time must not be in the future."
        );
    }

    public static ManualLoanDomainException noteTooLong(
            int maxLength
    ) {
        return new ManualLoanDomainException(
                Reason.NOTE_TOO_LONG,
                "Loan note must not exceed "
                        + maxLength
                        + " characters."
        );
    }

    public static ManualLoanDomainException lenderNotItemOwner() {
        return new ManualLoanDomainException(
                Reason.LENDER_NOT_ITEM_OWNER,
                "Lender must be the owner of the item."
        );
    }

    public static ManualLoanDomainException borrowedAtRequired() {
        return new ManualLoanDomainException(
                Reason.BORROWED_AT_REQUIRED,
                "Borrowed time is required when returned time is provided."
        );
    }

    public static ManualLoanDomainException returnedAtInFuture() {
        return new ManualLoanDomainException(
                Reason.RETURNED_AT_IN_FUTURE,
                "Returned time must not be in the future."
        );
    }

    public static ManualLoanDomainException returnedAtBeforeBorrowedAt() {
        return new ManualLoanDomainException(
                Reason.RETURNED_AT_BEFORE_BORROWED_AT,
                "Returned time must not be before borrowed time."
        );
    }
}
