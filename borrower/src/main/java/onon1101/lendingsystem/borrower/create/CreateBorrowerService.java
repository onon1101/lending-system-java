package onon1101.lendingsystem.borrower.create;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.borrower.create.audit.CreateBorrowerAuditPolicy;

import onon1101.lendingsystem.application.audit.AuditedCommand;
import onon1101.lendingsystem.application.authorization.PermissionChecker;

import onon1101.lendingsystem.application.idempotency.IdempotencyUseCase;

import onon1101.lendingsystem.shared.time.IClock;

import onon1101.lendingsystem.borrower.error.InvalidBorrowerNameException;
import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerDomainException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Mono;

@Service
public class CreateBorrowerService implements CreateBorrowerUseCase {

    private final CreateBorrowerWriter writer;
    private final PermissionChecker permissionChecker;
    private final IdempotencyUseCase idempotencyService;
    private final IClock clock;

    public CreateBorrowerService(
            CreateBorrowerWriter writer,
            PermissionChecker checker,
            IdempotencyUseCase service,
            IClock clock
    ) {
        this.writer = writer;
        this.permissionChecker = checker;
        this.idempotencyService = service;
        this.clock = clock;
    }

    @Transactional
    @AuditedCommand(CreateBorrowerAuditPolicy.class)
    @Override
    public Mono<CreateBorrowerResult> create(
            CreateBorrowerCommand command
    ) {
        return permissionChecker
                .require("borrower:create")
                .flatMap(currentUser -> {
                    OwnerId ownerId = OwnerId.of(
                            currentUser.privateUserId()
                    );

                    BorrowerDisplayName displayName = validateDisplayName(
                            command.displayName());

                    CreateBorrowerPayload payload = new CreateBorrowerPayload(
                            displayName.value()
                    );

                    return idempotencyService
                            .execute(ownerId.value(),
                                    "borrower.create",
                                    command.idempotencyKey(),
                                    payload,
                                    CreateBorrowerResult.class,
                                    () -> writer
                                            .create(
                                                    ownerId,
                                                    displayName,
                                                    clock.now()
                                            )
                                            .map(CreateBorrowerResult::new));
                });
    }

    private BorrowerDisplayName validateDisplayName(String displayName) {
        try {
            return BorrowerDisplayName.of(displayName);
        } catch (BorrowerDomainException e) {
            throw new InvalidBorrowerNameException(e);
        }
    }

    private record CreateBorrowerPayload(
            String displayName
    ) {
    }
}
