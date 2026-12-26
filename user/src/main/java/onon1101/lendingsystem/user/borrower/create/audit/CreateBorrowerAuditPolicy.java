package onon1101.lendingsystem.user.borrower.create.audit;

import onon1101.lendingsystem.user.borrower.create.CreateBorrowerCommand;
import onon1101.lendingsystem.user.borrower.create.CreateBorrowerResult;

import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.audit.CommandAuditPolicy;

import onon1101.lendingsystem.user.borrower.error.InvalidBorrowerNameException;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class CreateBorrowerAuditPolicy
        implements CommandAuditPolicy<
        CreateBorrowerCommand,
        CreateBorrowerResult,
        AuditEvent> {

    @Override
    public AuditEvent onReturned(
            CreateBorrowerCommand command,
            CreateBorrowerResult result
    ) {
        return new AuditEvent.Success(
                "borrower_creation_succeeded",
                List.of()
        );
    }

    @Override
    public AuditEvent onThrown(
            CreateBorrowerCommand command,
            Throwable throwable
    ) {
        if (throwable instanceof InvalidBorrowerNameException) {
            return new AuditEvent.Rejected(
                    "borrower_creation_rejected",
                    List.of(),
                    "invalid_display_name"
            );
        }

        return new AuditEvent.Failed(
                "borrower_creation_failed",
                List.of(),
                "operation_failed"
        );
    }
}
