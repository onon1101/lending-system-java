package onon1101.lendingsystem.order.manual.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.idempotency.*;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.*;
import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class CreateManualLoanAuditPolicyTest {
    private final CreateManualLoanAuditPolicy policy = new CreateManualLoanAuditPolicy();
    private final CreateManualLoanCommand command = new CreateManualLoanCommand(
            "private-key", ItemId.of(100), BorrowerRefId.of(200), null, null, "私人備註");
    private final CreateManualLoanResult result = new CreateManualLoanResult(
            900, command.itemId(), command.borrowerRefId(), BorrowerNameSnapshot.of("王小明"),
            ItemNameSnapshot.of("相機"), LoanSource.MANUAL, LoanStatus.BORROWED, Instant.EPOCH, null, Instant.EPOCH);

    @Test
    void success() {
        assertEquals(new AuditEvent.Success("manual_loan_request_succeeded", List.of()),
                policy.onReturned(command, Result.success(result)));
    }

    private void rejected(AuditEvent event, String reason) {
        assertEquals(new AuditEvent.Rejected("manual_loan_request_rejected", List.of(), reason), event);
    }

    @Test
    void businessFailure() {
        var error = CreateManualLoanDomainError.activeLoanExists();
        rejected(policy.onReturned(command, Result.failure(error)), error.code());
    }

    @Test
    void permissionDenied() {
        rejected(policy.onThrown(command, new AccessDeniedException("Denied")), "access_denied");
    }

    @Test
    void conflict() {
        rejected(policy.onThrown(command, new IdempotencyConflictException()), "idempotency_key_conflict");
    }

    @Test
    void inProgress() {
        rejected(policy.onThrown(command, new IdempotencyInProgressException()), "idempotency_in_progress");
    }

    @Test
    void systemFailure() {
        assertEquals(new AuditEvent.Failed("manual_loan_request_failed", List.of(), "operation_failed"),
                policy.onThrown(command, new IllegalStateException("Internal details")));
    }

    @Test
    void excludesPrivateInformation() {
        String event = policy.onReturned(command, Result.success(result)).toString();
        for (String field : List.of(command.idempotencyKey(), command.note(), "王小明", "相機")) {
            assertFalse(event.contains(field));
        }
    }
}
