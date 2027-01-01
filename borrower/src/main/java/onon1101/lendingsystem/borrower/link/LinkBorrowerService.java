package onon1101.lendingsystem.borrower.link;

import onon1101.lendingsystem.application.audit.AuditDecision;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.error.BorrowerNotFoundException;
import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;
import onon1101.lendingsystem.borrower.update.UpdateBorrowerRepository;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class LinkBorrowerService {
    private final UpdateBorrowerRepository borrowers;
    private final BorrowerAccountReader accounts;
    private final PermissionChecker permissions;
    private final IClock clock;
    private final LinkBorrowerWriter writer;

    public LinkBorrowerService(
            UpdateBorrowerRepository borrowers,
            BorrowerAccountReader accounts,
            PermissionChecker permissions,
            IClock clock,
            LinkBorrowerWriter writer) {
        this.borrowers = borrowers;
        this.accounts = accounts;
        this.permissions = permissions;
        this.clock = clock;
        this.writer = writer;
    }

    public enum Outcome implements AuditDecision {
        LINKED,
        SELF,
        CONFLICT;

        public boolean auditSucceeded() {
            return this == LINKED;
        }

        public String auditReason() {
            return "Borrower." + name();
        }
    }

    @AuditedOperation(value = "borrower_account_linked", targetArgument = 0)
    @Transactional
    public Mono<Outcome> link(BorrowerId id, LinkedUserId user) {
        return permissions
                .require("borrower:update:own")
                .flatMap(actor -> borrowers.findForUpdate(id, OwnerId.of(actor.privateUserId())))
                .switchIfEmpty(Mono.error(BorrowerNotFoundException::new))
                .flatMap(
                        borrower -> {
                            if (borrower.ownerId().value() == user.value())
                                return Mono.just(Outcome.SELF);
                            if (borrower.isLinkedTo(user)) return Mono.just(Outcome.LINKED);
                            if (borrower.isLinked()) return Mono.just(Outcome.CONFLICT);
                            return accounts.findDefaultDisplayName(user)
                                    .switchIfEmpty(Mono.error(BorrowerNotFoundException::new))
                                    .flatMap(
                                            ignored -> {
                                                var now = clock.now();
                                                borrower.linkTo(
                                                        user,
                                                        now.isBefore(borrower.updatedAt())
                                                                ? borrower.updatedAt()
                                                                : now);
                                                return writer.link(borrower)
                                                        .thenReturn(Outcome.LINKED);
                                            });
                        });
    }
}
