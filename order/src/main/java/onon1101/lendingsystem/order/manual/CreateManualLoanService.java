package onon1101.lendingsystem.order.manual;

import java.time.Instant;

import onon1101.lendingsystem.application.audit.AuditedCommand;

import onon1101.lendingsystem.application.authorization.PermissionChecker;

import onon1101.lendingsystem.application.idempotency.IdempotencyUseCase;

import onon1101.lendingsystem.order.domain.BorrowedAt;
import onon1101.lendingsystem.order.domain.ReturnedAt;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.domain.LoanNote;
import onon1101.lendingsystem.order.domain.ManualLoan;
import onon1101.lendingsystem.order.domain.ManualLoanDomainException;

import onon1101.lendingsystem.order.manual.audit.CreateManualLoanAuditPolicy;

import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
import onon1101.lendingsystem.order.manual.error.ManualLoanRejectedException;

import onon1101.lendingsystem.order.manual.idempotency.CreateManualLoanPayload;
import onon1101.lendingsystem.order.manual.idempotency.CreateManualLoanReceipt;

import onon1101.lendingsystem.order.manual.port.BorrowerReferenceReader;
import onon1101.lendingsystem.order.manual.port.ManualLoanReader;
import onon1101.lendingsystem.order.manual.port.ManualLoanWriter;

import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;

import reactor.core.publisher.Mono;

@Service
public class CreateManualLoanService
        implements CreateManualLoanUseCase {

    private static final String PERMISSION =
            "order:manual:owned-item";

    private static final String OPERATION =
            "order.manual.create";

    private final ManualLoanReader loanReader;

    private final ManualLoanWriter loanWriter;

    private final BorrowerReferenceReader borrowerReader;

    private final PermissionChecker permissionChecker;

    private final IClock clock;

    private final TransactionalOperator transaction;

    private final IdempotencyUseCase idempotency;

    public CreateManualLoanService(
            ManualLoanReader loanReader,
            ManualLoanWriter loanWriter,
            BorrowerReferenceReader borrowerReader,
            PermissionChecker permissionChecker,
            IClock clock,
            TransactionalOperator transaction,
            IdempotencyUseCase idempotency
    ) {
        this.loanReader = loanReader;
        this.loanWriter = loanWriter;
        this.borrowerReader = borrowerReader;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
        this.transaction = transaction;
        this.idempotency = idempotency;
    }

    // ========================================================
    // Entry point
    // ========================================================

    @Override
    @AuditedCommand(CreateManualLoanAuditPolicy.class)
    public Mono<Result<CreateManualLoanResult>> execute(
            CreateManualLoanCommand command
    ) {
        return permissionChecker
                .require(PERMISSION)
                .flatMap(currentUser -> {
                    LenderId lenderId = LenderId.of(
                            currentUser.privateUserId()
                    );

                    return executeInTransaction(
                            command,
                            lenderId
                    );
                });
    }

    // ========================================================
    // Transaction
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> executeInTransaction(
            CreateManualLoanCommand command,
            LenderId lenderId
    ) {
        return transaction
                .execute(status ->
                        Mono.defer(() ->
                                executeIdempotently(
                                        command,
                                        lenderId
                                )
                        )
                )
                .single()
                .map(CreateManualLoanReceipt::toResult)
                .map(Result::<CreateManualLoanResult>success)
                .onErrorResume(
                        ManualLoanRejectedException.class,
                        exception -> failure(
                                exception.error()
                        )
                )
                .onErrorResume(
                        ManualLoanDomainException.class,
                        exception -> failure(
                                CreateManualLoanDomainError.from(
                                        exception
                                )
                        )
                );
    }

    // ========================================================
    // Idempotency
    // ========================================================

    private Mono<CreateManualLoanReceipt> executeIdempotently(
            CreateManualLoanCommand command,
            LenderId lenderId
    ) {
        CreateManualLoanPayload payload =
                CreateManualLoanPayload.from(command);

        return idempotency.execute(
                lenderId.value(),
                OPERATION,
                command.idempotencyKey(),
                payload,
                CreateManualLoanReceipt.class,
                () -> createForLender(
                        command,
                        lenderId
                ).map(CreateManualLoanReceipt::from)
        );
    }

    // ========================================================
    // Lock item
    // ========================================================

    private Mono<CreateManualLoanResult> createForLender(
            CreateManualLoanCommand command,
            LenderId lenderId
    ) {
        return loanReader
                .lockOwnedItem(
                        command.itemId(),
                        lenderId
                )
                .switchIfEmpty(
                        reject(
                                CreateManualLoanDomainError
                                        .itemNotFound()
                        )
                )
                .flatMap(item ->
                        createForLockedItem(
                                command,
                                lenderId,
                                item
                        )
                );
    }

    // ========================================================
    // Validate item and domain values
    // ========================================================

    private Mono<CreateManualLoanResult> createForLockedItem(
            CreateManualLoanCommand command,
            LenderId lenderId,
            ManualLoanItem item
    ) {
        if (!item.belongsTo(lenderId)) {
            return reject(
                    CreateManualLoanDomainError.itemNotFound()
            );
        }

        if (command.returnedAt() == null && !item.canBeBorrowed()) {
            return reject(
                    CreateManualLoanDomainError.itemUnavailable()
            );
        }

        Instant now = clock.now();

        BorrowedAt borrowedAt = BorrowedAt.of(
                command.borrowedAt(),
                now
        );

        ReturnedAt returnedAt = command.returnedAt() == null ? null
                : ReturnedAt.of(command.returnedAt(), command.borrowedAt(), now);

        LoanNote note = LoanNote.of(
                command.note()
        );

        return loanReader
                .findConflict(
                        item.itemId(),
                        borrowedAt,
                        returnedAt
                )
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Missing loan conflict result."
                                )
                        )
                )
                .flatMap(conflict ->
                        switch (conflict) {

                            case ACTIVE_LOAN ->
                                    reject(
                                            CreateManualLoanDomainError
                                                    .activeLoanExists()
                                    );

                            case HISTORY_OVERLAP ->
                                    reject(
                                            CreateManualLoanDomainError
                                                    .historyOverlap()
                                    );

                            case NONE ->
                                    createWithBorrower(
                                            command,
                                            lenderId,
                                            item,
                                            borrowedAt,
                                            returnedAt,
                                            note,
                                            now
                                    );
                        }
                );
    }

    // ========================================================
    // Lookup borrower
    // ========================================================

    private Mono<CreateManualLoanResult> createWithBorrower(
            CreateManualLoanCommand command,
            LenderId lenderId,
            ManualLoanItem item,
            BorrowedAt borrowedAt,
            ReturnedAt returnedAt,
            LoanNote note,
            Instant now
    ) {
        return borrowerReader
                .findByLenderAndId(
                        lenderId,
                        command.borrowerRefId()
                )
                .switchIfEmpty(
                        reject(
                                CreateManualLoanDomainError
                                        .borrowerNotFound()
                        )
                )
                .flatMap(borrower ->
                        saveLoan(
                                lenderId,
                                item,
                                borrower,
                                borrowedAt,
                                returnedAt,
                                note,
                                now
                        )
                );
    }

    // ========================================================
    // Persist manual loan
    // ========================================================

    private Mono<CreateManualLoanResult> saveLoan(
            LenderId lenderId,
            ManualLoanItem item,
            BorrowerReference borrower,
            BorrowedAt borrowedAt,
            ReturnedAt returnedAt,
            LoanNote note,
            Instant now
    ) {
        ManualLoan loan = ManualLoan.create(
                item.itemId(),
                lenderId,
                item.ownerId(),
                borrower,
                item.nameSnapshot(),
                note,
                borrowedAt,
                returnedAt,
                now
        );

        return loanWriter
                .insert(loan)
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Manual loan insert returned no ID."
                                )
                        )
                )
                .map(orderId ->
                        CreateManualLoanResult.from(
                                orderId,
                                loan
                        )
                );
    }

    // ========================================================
    // Transactional rejection
    // ========================================================

    private <T> Mono<T> reject(
            CreateManualLoanDomainError error
    ) {
        return Mono.error(() ->
                new ManualLoanRejectedException(
                        error
                )
        );
    }

    // ========================================================
    // Application result
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> failure(
            CreateManualLoanDomainError error
    ) {
        return Mono.just(
                Result.failure(error)
        );
    }
}
