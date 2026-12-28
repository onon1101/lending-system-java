package onon1101.lendingsystem.order.manual.idempotency;


import onon1101.lendingsystem.application.idempotency.IdempotencyResult;
import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.ItemNameSnapshot;
import onon1101.lendingsystem.order.domain.LoanSource;
import onon1101.lendingsystem.order.domain.LoanStatus;
import onon1101.lendingsystem.order.manual.CreateManualLoanResult;

import java.time.Instant;

public record CreateManualLoanReceipt(
        long orderId,
        long itemId,
        long borrowerRefId,
        String borrowerNameSnapshot,
        String itemNameSnapshot,
        String source,
        String status,
        Instant borrowedAt,
        Instant returnedAt,
        Instant createdAt
) implements IdempotencyResult {

    public static CreateManualLoanReceipt from(
            CreateManualLoanResult result
    ) {
        return new CreateManualLoanReceipt(
                result.orderId(),
                result.itemId().value(),
                result.borrowerRefId().value(),
                result.borrowerNameSnapshot().value(),
                result.itemNameSnapshot().value(),
                result.source().value(),
                result.status().value(),
                result.borrowedAt(),
                result.returnedAt(),
                result.createdAt()
        );
    }

    public CreateManualLoanResult toResult() {
        return new CreateManualLoanResult(
                orderId,
                ItemId.of(itemId),
                BorrowerRefId.of(borrowerRefId),
                BorrowerNameSnapshot.of(
                        borrowerNameSnapshot
                ),
                ItemNameSnapshot.of(
                        itemNameSnapshot
                ),
                LoanSource.fromValue(source),
                LoanStatus.fromValue(status),
                borrowedAt,
                returnedAt,
                createdAt
        );
    }
}
