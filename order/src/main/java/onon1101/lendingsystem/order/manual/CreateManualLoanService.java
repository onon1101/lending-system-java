package onon1101.lendingsystem.order.manual;

import java.time.Instant;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.order.domain.BorrowedAt;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.domain.LoanNote;
import onon1101.lendingsystem.order.domain.ManualLoan;
import onon1101.lendingsystem.order.domain.ManualLoanDomainException;
import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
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

    private final ManualLoanReader loanReader;

    private final ManualLoanWriter loanWriter;

    private final BorrowerReferenceReader borrowerReader;

    private final PermissionChecker permissionChecker;

    private final IClock clock;

    private final TransactionalOperator transaction;

    public CreateManualLoanService(
            ManualLoanReader loanReader,
            ManualLoanWriter loanWriter,
            BorrowerReferenceReader borrowerReader,
            PermissionChecker permissionChecker,
            IClock clock,
            TransactionalOperator transaction
    ) {
        this.loanReader = loanReader;
        this.loanWriter = loanWriter;
        this.borrowerReader = borrowerReader;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
        this.transaction = transaction;
    }

    // ========================================================
    // Entry point
    // ========================================================

    @Override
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
                                        createForLender(
                                                command,
                                                lenderId
                                        )
                                )
                                .doOnNext(result -> {
                                    if (result.isFailure()) {
                                        status.setRollbackOnly();
                                    }
                                })
                )
                .single()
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
    // Lock item
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> createForLender(
            CreateManualLoanCommand command,
            LenderId lenderId
    ) {
        return loanReader
                .lockOwnedItem(
                        command.itemId(),
                        lenderId
                )
                .flatMap(item ->
                        createForLockedItem(
                                command,
                                lenderId,
                                item
                        )
                )
                .switchIfEmpty(
                        Mono.defer(() ->
                                failure(
                                        CreateManualLoanDomainError
                                                .itemNotFound()
                                )
                        )
                );
    }

    // ========================================================
    // Validate item and domain values
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> createForLockedItem(
            CreateManualLoanCommand command,
            LenderId lenderId,
            ManualLoanItem item
    ) {
        if (!item.belongsTo(lenderId)) {
            return failure(
                    CreateManualLoanDomainError.itemNotFound()
            );
        }

        if (!item.canBeBorrowed()) {
            return failure(
                    CreateManualLoanDomainError.itemUnavailable()
            );
        }

        Instant now = clock.now();

        BorrowedAt borrowedAt = BorrowedAt.of(
                command.borrowedAt(),
                now
        );

        LoanNote note = LoanNote.of(
                command.note()
        );

        return loanReader
                .findConflict(
                        item.itemId(),
                        borrowedAt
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
                                    failure(
                                            CreateManualLoanDomainError
                                                    .activeLoanExists()
                                    );

                            case HISTORY_OVERLAP ->
                                    failure(
                                            CreateManualLoanDomainError
                                                    .historyOverlap()
                                    );

                            case NONE ->
                                    createWithBorrower(
                                            command,
                                            lenderId,
                                            item,
                                            borrowedAt,
                                            note,
                                            now
                                    );
                        }
                );
    }

    // ========================================================
    // Lookup borrower
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> createWithBorrower(
            CreateManualLoanCommand command,
            LenderId lenderId,
            ManualLoanItem item,
            BorrowedAt borrowedAt,
            LoanNote note,
            Instant now
    ) {
        return borrowerReader
                .findByLenderAndId(
                        lenderId,
                        command.borrowerRefId()
                )
                .flatMap(borrower ->
                        saveLoan(
                                lenderId,
                                item,
                                borrower,
                                borrowedAt,
                                note,
                                now
                        )
                )
                .switchIfEmpty(
                        Mono.defer(() ->
                                failure(
                                        CreateManualLoanDomainError
                                                .borrowerNotFound()
                                )
                        )
                );
    }

    // ========================================================
    // Create and persist
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> saveLoan(
            LenderId lenderId,
            ManualLoanItem item,
            BorrowerReference borrower,
            BorrowedAt borrowedAt,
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
                        Result.<CreateManualLoanResult>success(
                                CreateManualLoanResult.from(
                                        orderId,
                                        loan
                                )
                        )
                );
    }

    // ========================================================
    // Error result
    // ========================================================

    private Mono<Result<CreateManualLoanResult>> failure(
            CreateManualLoanDomainError error
    ) {
        return Mono.just(
                Result.failure(error)
        );
    }
}
