package onon1101.lendingsystem.order.manual.idempotency;

import onon1101.lendingsystem.order.domain.LoanNote;
import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

public record CreateManualLoanPayload(
        long itemId,
        long borrowerResult,
        Instant borrowedAt,
        String note,
        @JsonInclude(JsonInclude.Include.NON_NULL) Instant returnedAt
) {

    public static CreateManualLoanPayload from(
            CreateManualLoanCommand command
    ) {
        LoanNote note = LoanNote.of(
                command.note()
        );

        return new CreateManualLoanPayload(
                command.itemId().value(),
                command.borrowerRefId().value(),
                command.borrowedAt(),
                note.value(),
                command.returnedAt()
        );
    }
}
