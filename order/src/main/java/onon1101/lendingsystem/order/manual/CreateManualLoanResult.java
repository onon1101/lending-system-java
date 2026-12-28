package onon1101.lendingsystem.order.manual;

import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.ItemNameSnapshot;
import onon1101.lendingsystem.order.domain.LoanSource;
import onon1101.lendingsystem.order.domain.LoanStatus;
import onon1101.lendingsystem.order.domain.ManualLoan;

import java.time.Instant;
import java.util.Objects;

public record CreateManualLoanResult(
        long orderId,
        ItemId itemId,
        BorrowerRefId borrowerRefId,
        BorrowerNameSnapshot borrowerNameSnapshot,
        ItemNameSnapshot itemNameSnapshot,
        LoanSource source,
        LoanStatus status,
        Instant borrowedAt,
        Instant returnedAt,
        Instant createdAt
) {

    public CreateManualLoanResult {
        if (orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be positive."
            );
        }

        Objects.requireNonNull(itemId, "itemId");

        Objects.requireNonNull(
                borrowerRefId,
                "borrowerRefId"
        );

        Objects.requireNonNull(
                borrowerNameSnapshot,
                "borrowerNameSnapshot"
        );

        Objects.requireNonNull(
                itemNameSnapshot,
                "itemNameSnapshot"
        );

        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(borrowedAt, "borrowedAt");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static CreateManualLoanResult from(
            long orderId,
            ManualLoan loan
    ) {
        Objects.requireNonNull(loan, "loan");

        return new CreateManualLoanResult(
                orderId,
                loan.itemId(),
                loan.borrower().borrowerRefId(),
                loan.borrower().borrowerNameSnapshot(),
                loan.itemNameSnapshot(),
                loan.source(),
                loan.status(),
                loan.borrowedAt().value(),
                loan.returnedAt(),
                loan.createdAt()
        );
    }
}
