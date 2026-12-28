package onon1101.lendingsystem.order.manual.audit;

import java.util.List;

import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.audit.CommandAuditPolicy;

import onon1101.lendingsystem.application.idempotency.IdempotencyConflictException;
import onon1101.lendingsystem.application.idempotency.IdempotencyInProgressException;

import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;
import onon1101.lendingsystem.order.manual.CreateManualLoanResult;

import onon1101.lendingsystem.shared.domain.Result;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
public final class CreateManualLoanAuditPolicy
        implements CommandAuditPolicy<
        CreateManualLoanCommand,
        Result<CreateManualLoanResult>,
        AuditEvent> {

    private static final String SUCCEEDED =
            "manual_loan_request_succeeded";

    private static final String REJECTED =
            "manual_loan_request_rejected";

    private static final String FAILED =
            "manual_loan_request_failed";

    @Override
    public AuditEvent onReturned(
            CreateManualLoanCommand command,
            Result<CreateManualLoanResult> result
    ) {
        return result.<AuditEvent>match(
                value -> new AuditEvent.Success(
                        SUCCEEDED,
                        List.of()
                ),

                errorCode -> new AuditEvent.Rejected(
                        REJECTED,
                        List.of(),
                        errorCode
                )
        );
    }

    @Override
    public AuditEvent onThrown(
            CreateManualLoanCommand command,
            Throwable throwable
    ) {
        if (throwable instanceof AccessDeniedException) {
            return rejected("access_denied");
        }

        if (throwable instanceof IdempotencyConflictException) {
            return rejected(
                    "idempotency_key_conflict"
            );
        }

        if (throwable instanceof IdempotencyInProgressException) {
            return rejected(
                    "idempotency_in_progress"
            );
        }

        return new AuditEvent.Failed(
                FAILED,
                List.of(),
                "operation_failed"
        );
    }

    private AuditEvent.Rejected rejected(
            String reason
    ) {
        return new AuditEvent.Rejected(
                REJECTED,
                List.of(),
                reason
        );
    }
}
