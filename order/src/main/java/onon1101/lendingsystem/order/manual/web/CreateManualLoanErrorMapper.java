package onon1101.lendingsystem.order.manual.web;

import java.util.Objects;

import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;

import org.springframework.http.HttpStatus;

public final class CreateManualLoanErrorMapper {

    private CreateManualLoanErrorMapper() {
    }

    public static HttpStatus statusFor(
            String errorCode
    ) {
        Objects.requireNonNull(
                errorCode,
                "Error code must not be null."
        );

        return switch (errorCode) {

            case CreateManualLoanDomainError.ITEM_NOT_FOUND,
                 CreateManualLoanDomainError.BORROWER_NOT_FOUND ->

                    HttpStatus.NOT_FOUND;

            case CreateManualLoanDomainError.ITEM_UNAVAILABLE,
                 CreateManualLoanDomainError.ACTIVE_LOAN_EXISTS,
                 CreateManualLoanDomainError.HISTORY_OVERLAP ->

                    HttpStatus.CONFLICT;

            case CreateManualLoanDomainError.BORROWED_AT_IN_FUTURE,
                 CreateManualLoanDomainError.BORROWED_AT_REQUIRED,
                 CreateManualLoanDomainError.RETURNED_AT_IN_FUTURE,
                 CreateManualLoanDomainError.RETURNED_AT_BEFORE_BORROWED_AT,
                 CreateManualLoanDomainError.NOTE_TOO_LONG ->

                    HttpStatus.BAD_REQUEST;

            default -> throw new IllegalStateException(
                    "Unexpected manual loan error code: "
                            + errorCode
            );
        };
    }
}
