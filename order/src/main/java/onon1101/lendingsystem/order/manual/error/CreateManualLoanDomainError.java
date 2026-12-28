package onon1101.lendingsystem.order.manual.error;

import onon1101.lendingsystem.order.domain.ManualLoanDomainException;
import onon1101.lendingsystem.shared.domain.DomainError;

public final class CreateManualLoanDomainError
        extends DomainError {

    public static final String ITEM_NOT_FOUND =
            "Order.Manual.ItemNotFound";

    public static final String ITEM_UNAVAILABLE =
            "Order.Manual.ItemUnavailable";

    public static final String BORROWER_NOT_FOUND =
            "Order.Manual.BorrowerNotFound";

    public static final String ACTIVE_LOAN_EXISTS =
            "Order.Manual.ActiveLoanExists";

    public static final String HISTORY_OVERLAP =
            "Order.Manual.HistoryOverlap";

    public static final String BORROWED_AT_IN_FUTURE =
            "Order.Manual.BorrowedAtInFuture";

    public static final String NOTE_TOO_LONG =
            "Order.Manual.NoteTooLong";

    public static final String BORROWED_AT_REQUIRED = "Order.Manual.BorrowedAtRequired";
    public static final String RETURNED_AT_IN_FUTURE = "Order.Manual.ReturnedAtInFuture";
    public static final String RETURNED_AT_BEFORE_BORROWED_AT = "Order.Manual.ReturnedAtBeforeBorrowedAt";

    private CreateManualLoanDomainError(
            String code,
            String message
    ) {
        super(code, message);
    }

    public static CreateManualLoanDomainError itemNotFound() {
        return new CreateManualLoanDomainError(
                ITEM_NOT_FOUND,
                "The item was not found or is not accessible."
        );
    }

    public static CreateManualLoanDomainError itemUnavailable() {
        return new CreateManualLoanDomainError(
                ITEM_UNAVAILABLE,
                "The item is not available for borrowing."
        );
    }

    public static CreateManualLoanDomainError borrowerNotFound() {
        return new CreateManualLoanDomainError(
                BORROWER_NOT_FOUND,
                "The borrower was not found or is not accessible."
        );
    }

    public static CreateManualLoanDomainError activeLoanExists() {
        return new CreateManualLoanDomainError(
                ACTIVE_LOAN_EXISTS,
                "The item already has an active loan."
        );
    }

    public static CreateManualLoanDomainError historyOverlap() {
        return new CreateManualLoanDomainError(
                HISTORY_OVERLAP,
                "The borrowing time overlaps an existing loan."
        );
    }

    public static CreateManualLoanDomainError borrowedAtInFuture() {
        return new CreateManualLoanDomainError(
                BORROWED_AT_IN_FUTURE,
                "The borrowing time cannot be in the future."
        );
    }

    public static CreateManualLoanDomainError noteTooLong() {
        return new CreateManualLoanDomainError(
                NOTE_TOO_LONG,
                "The manual loan note is too long."
        );
    }

    public static CreateManualLoanDomainError from(
            ManualLoanDomainException exception
    ) {
        return switch (exception.reason()) {
            case BORROWED_AT_IN_FUTURE ->
                    borrowedAtInFuture();

            case BORROWED_AT_REQUIRED ->
                    new CreateManualLoanDomainError(BORROWED_AT_REQUIRED, exception.getMessage());
            case RETURNED_AT_IN_FUTURE ->
                    new CreateManualLoanDomainError(RETURNED_AT_IN_FUTURE, exception.getMessage());
            case RETURNED_AT_BEFORE_BORROWED_AT ->
                    new CreateManualLoanDomainError(RETURNED_AT_BEFORE_BORROWED_AT, exception.getMessage());
            case NOTE_TOO_LONG ->
                    noteTooLong();

            case LENDER_NOT_ITEM_OWNER ->
                    itemNotFound();
        };
    }
}
