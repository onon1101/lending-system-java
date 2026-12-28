package onon1101.lendingsystem.order.manual.idempotency;

import onon1101.lendingsystem.order.domain.LoanNote;
import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;

import java.time.Instant;
import java.util.Locale;

public record CreateManualLoanPayload(
        long itemId,
        long borrowerResult,
        Instant borrowedAt,
        String note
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
                note.value()
        );
    }
}
