package onon1101.lendingsystem.borrower.update;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.borrower.update.audit.UpdateBorrowerAuditPolicy;

import onon1101.lendingsystem.application.audit.AuditedCommand;
import onon1101.lendingsystem.application.authorization.PermissionChecker;

import onon1101.lendingsystem.application.idempotency.IdempotencyUseCase;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;

import onon1101.lendingsystem.shared.time.IClock;

import onon1101.lendingsystem.borrower.error.BorrowerNotFoundException;
import onon1101.lendingsystem.borrower.error.InvalidBorrowerNameException;
import onon1101.lendingsystem.borrower.domain.Borrower;
import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerDomainException;
import onon1101.lendingsystem.borrower.domain.BorrowerId;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Mono;

@Service
public class UpdateBorrowerService implements UpdateBorrowerUseCase {

    private final UpdateBorrowerRepository repository;
    private final PermissionChecker permissionChecker;
    private final IdempotencyUseCase idempotencyService;
    private final ExternalIdCodec externalIdCodec;
    private final IClock clock;

    public UpdateBorrowerService(
            UpdateBorrowerRepository repository,
            PermissionChecker checker,
            IdempotencyUseCase service,
            ExternalIdCodec codec,
            IClock clock
    ) {
        this.repository = repository;
        this.permissionChecker = checker;
        this.idempotencyService = service;
        this.externalIdCodec = codec;
        this.clock = clock;
    }

    @Transactional
    @AuditedCommand(UpdateBorrowerAuditPolicy.class)
    @Override
    public Mono<UpdateBorrowerResult> update(
            UpdateBorrowerCommand command
    ) {
        return permissionChecker
                .require("borrower:update:own")
                .flatMap(currentUser -> {
                    OwnerId ownerId = OwnerId.of(
                            currentUser.privateUserId()
                    );

                    BorrowerId borrowerId = BorrowerId.of(
                            externalIdCodec.decode(
                                    ExternalIdCodec.Resource.BORROWER,
                                    command.borrowerId()
                            )
                    );

                    BorrowerDisplayName displayName =
                            validateDisplayName(
                                    command.displayName()
                            );

                    UpdateBorrowerPayload payload =
                            new UpdateBorrowerPayload(
                                    command.borrowerId(),
                                    displayName.value()
                            );

                    return idempotencyService.execute(
                            ownerId.value(),
                            "borrower.update",
                            command.idempotencyKey(),
                            payload,
                            UpdateBorrowerResult.class,
                            () -> updateBorrower(
                                    borrowerId,
                                    ownerId,
                                    displayName,
                                    command.borrowerId()
                            )
                    );
                });
    }

    private Mono<UpdateBorrowerResult> updateBorrower(
            BorrowerId borrowerId,
            OwnerId ownerId,
            BorrowerDisplayName displayName,
            String externalBorrowerId
    ) {
        return repository
                .findForUpdate(borrowerId, ownerId)
                .switchIfEmpty(Mono.error(
                        new BorrowerNotFoundException()
                ))
                .flatMap(borrower -> renameBorrower(
                        borrower,
                        displayName,
                        externalBorrowerId
                ));
    }

    private Mono<UpdateBorrowerResult> renameBorrower(
            Borrower borrower,
            BorrowerDisplayName newDisplayName,
            String externalBorrowerId
    ) {
        if (borrower
                .displayName()
                .equals(newDisplayName)) {
            return Mono.just(new UpdateBorrowerResult(
                    externalBorrowerId,
                    borrower
                            .displayName()
                            .value()
            ));
        }

        borrower.rename(
                newDisplayName,
                clock.now()
        );

        UpdateBorrowerResult result = new UpdateBorrowerResult(
                externalBorrowerId,
                borrower
                        .displayName()
                        .value());

        return repository
                .updateDisplayName(borrower)
                .thenReturn(result);
    }

    private BorrowerDisplayName validateDisplayName(
            String value
    ) {
        try {
            return BorrowerDisplayName.of(value);
        } catch (BorrowerDomainException exception) {
            throw new InvalidBorrowerNameException(exception);
        }
    }

    private record UpdateBorrowerPayload(
            String borrowerId,
            String displayName
    ) {
    }
}
