package onon1101.lendingsystem.order.manual.web;

import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;
import onon1101.lendingsystem.order.manual.CreateManualLoanResult;
import org.springframework.stereotype.Component;

@Component
public final class CreateManualLoanWebMapper {
    private final ExternalIdCodec externalIds;

    public CreateManualLoanWebMapper(ExternalIdCodec externalIds) {
        this.externalIds = Objects.requireNonNull(externalIds, "ExternalIdCodec must not be null.");
    }

    public CreateManualLoanCommand toCommand(
            String idempotencyKey,
            CreateManualLoanRequest request
    ) {
        Objects.requireNonNull(
                request,
                "Request must not be null."
        );

        return new CreateManualLoanCommand(
                idempotencyKey,
                ItemId.of(
                        externalIds.decode(
                                Resource.ITEM,
                                request.itemId()
                        )
                ),
                BorrowerRefId.of(
                        externalIds.decode(
                                Resource.BORROWER,
                                request.borrowerId()
                        )
                ),
                request.borrowedAt(),
                request.returnedAt(),
                request.note()
        );
    }

    public CreateManualLoanResponse toResponse(
            CreateManualLoanResult result
    ) {
        Objects.requireNonNull(
                result,
                "Result must not be null."
        );

        return new CreateManualLoanResponse(
                externalIds.encode(
                        Resource.LOAN,
                        result.orderId()
                ),
                externalIds.encode(
                        Resource.ITEM,
                        result.itemId().value()
                ),
                externalIds.encode(
                        Resource.BORROWER,
                        result.borrowerRefId().value()
                ),
                result.borrowerNameSnapshot().value(),
                result.itemNameSnapshot().value(),
                result.source().value(),
                result.status().value(),
                result.borrowedAt(),
                result.returnedAt(),
                result.createdAt()
        );
    }
}
