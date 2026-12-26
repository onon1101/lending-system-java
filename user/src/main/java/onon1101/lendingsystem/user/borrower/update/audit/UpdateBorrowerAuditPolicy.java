package onon1101.lendingsystem.user.borrower.update.audit;

import onon1101.lendingsystem.user.borrower.update.UpdateBorrowerCommand;
import onon1101.lendingsystem.user.borrower.update.UpdateBorrowerResult;

import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.audit.CommandAuditPolicy;

import onon1101.lendingsystem.user.borrower.error.BorrowerNotFoundException;

import onon1101.lendingsystem.user.borrower.error.InvalidBorrowerNameException;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class UpdateBorrowerAuditPolicy implements CommandAuditPolicy<
        UpdateBorrowerCommand,
        UpdateBorrowerResult,
        AuditEvent> {

    @Override
    public AuditEvent onReturned(UpdateBorrowerCommand command, UpdateBorrowerResult result) {
        return new AuditEvent.Success(
                "borrower_update_succeeded",
                List.of()
        );
    }

    @Override
    public AuditEvent onThrown(
            UpdateBorrowerCommand command,
            Throwable throwable
    ) {
        if (throwable instanceof BorrowerNotFoundException) {
            return new AuditEvent.Rejected(
                    "borrower_update_rejected",
                    List.of(),
                    "borrower_not_found"
            );
        }

        if (throwable instanceof InvalidBorrowerNameException) {
            return new AuditEvent.Rejected(
                    "borrower_update_rejected",
                    List.of(),
                    "invalid_display_name"
            );
        }

        return new AuditEvent.Failed(
                "borrower_update_failed",
                List.of(),
                "operation_failed"
        );
    }
}
