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

    public CreateManualLoanWebMapper(
            ExternalIdCodec externalIds
    ) {
        this.externalIds = Objects.requireNonNull(
                externalIds,
                "ExternalIdCodec must not be null."
        );
    }

    // ========================================================
    // Request -> Command
    // ========================================================

    public CreateManualLoanCommand toCommand(
            CreateManualLoanRequest request
    ) {
        Objects.requireNonNull(
                request,
                "Request must not be null."
        );

        ItemId itemId = ItemId.of(
                externalIds.decode(
                        Resource.ITEM,
                        request.itemId()
                )
        );

        BorrowerRefId borrowerRefId = BorrowerRefId.of(
                externalIds.decode(
                        Resource.BORROWER,
                        request.borrowerId()
                )
        );

        return new CreateManualLoanCommand(
                itemId,
                borrowerRefId,
                request.borrowedAt(),
                request.note()
        );
    }

    // ========================================================
    // Result -> Response
    // ========================================================

    public CreateManualLoanResponse toResponse(
            CreateManualLoanResult result
    ) {
        Objects.requireNonNull(
                result,
                "Result must not be null."
        );

        String orderId = externalIds.encode(
                Resource.LOAN,
                result.orderId()
        );

        String itemId = externalIds.encode(
                Resource.ITEM,
                result.itemId().value()
        );

        String borrowerId = externalIds.encode(
                Resource.BORROWER,
                result.borrowerRefId().value()
        );

        return new CreateManualLoanResponse(
                orderId,
                itemId,
                borrowerId,
                result.borrowerNameSnapshot().value(),
                result.itemNameSnapshot().value(),
                result.source().value(),
                result.status().value(),
                result.borrowedAt(),
                result.createdAt()
        );
    }
}
