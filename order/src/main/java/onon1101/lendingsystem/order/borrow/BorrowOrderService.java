package onon1101.lendingsystem.order.borrow;

import java.time.Instant;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.order.borrow.error.BorrowOrderDomainError;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;

import reactor.core.publisher.Mono;

@Service
public class BorrowOrderService implements BorrowOrderUseCase {

    private final BorrowOrderReader orderReader;
    private final BorrowOrderWriter orderWriter;
    private final BorrowerResolver borrowerResolver;
    private final PermissionChecker permissionChecker;
    private final IClock clock;
    private final TransactionalOperator transaction;

    public BorrowOrderService(
            BorrowOrderReader orderReader,
            BorrowOrderWriter orderWriter,
            BorrowerResolver borrowerResolver,
            PermissionChecker permissionChecker,
            IClock clock,
            TransactionalOperator transaction
    ) {
        this.orderReader = orderReader;
        this.orderWriter = orderWriter;
        this.borrowerResolver = borrowerResolver;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
        this.transaction = transaction;
    }

    @Override
    public Mono<Result<BorrowOrderResult>> borrow(
            BorrowOrderCommand command
    ) {
        return permissionChecker
                .require("order:borrow:related")
                .flatMap(currentUser -> {
                    LenderId lenderId = LenderId.of(
                            currentUser.privateUserId()
                    );

                    return transaction
                            .execute(status ->
                                    borrowForActor(command, lenderId)
                                            .doOnNext(result -> {
                                                if (!result.isSuccess()) {
                                                    status.setRollbackOnly();
                                                }
                                            })
                            )
                            .single();
                });
    }

    private Mono<Result<BorrowOrderResult>> borrowForActor(
            BorrowOrderCommand command,
            LenderId lenderId
    ) {
        return orderReader
                .lockItemForOrder(
                        command.orderId(),
                        lenderId
                )
                .flatMap(item -> {
                    if (!item.ownerId().equals(lenderId)) {
                        return failure(
                                BorrowOrderDomainError.notFound()
                        );
                    }

                    return orderReader
                            .findOrderForUpdate(
                                    command.orderId(),
                                    lenderId,
                                    item.id()
                            )
                            .flatMap(order ->
                                    borrowLockedOrder(
                                            command,
                                            lenderId,
                                            item,
                                            order
                                    )
                            );
                })
                .switchIfEmpty(
                        Mono.defer(() ->
                                failure(
                                        BorrowOrderDomainError.notFound()
                                )
                        )
                );
    }

    private Mono<Result<BorrowOrderResult>> borrowLockedOrder(
            BorrowOrderCommand command,
            LenderId lenderId,
            BorrowOrderReader.OrderItem item,
            BorrowOrderReader.LockedOrder order
    ) {
        if (!"approved".equals(order.status())) {
            return failure(
                    BorrowOrderDomainError.invalidStatus()
            );
        }

        if (!"available".equals(item.status())) {
            return failure(
                    BorrowOrderDomainError.itemUnavailable()
            );
        }

        return borrowerResolver
                .resolve(
                        lenderId,
                        order.borrowerUserId()
                )
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Borrower resolution returned no result."
                                )
                        )
                )
                .flatMap(reference ->
                        completeBorrow(
                                command,
                                lenderId,
                                item,
                                order,
                                reference
                        )
                );
    }

    private Mono<Result<BorrowOrderResult>> completeBorrow(
            BorrowOrderCommand command,
            LenderId lenderId,
            BorrowOrderReader.OrderItem item,
            BorrowOrderReader.LockedOrder order,
            BorrowerReference reference
    ) {
        Instant occurredAt = transitionTimeFor(order);

        BorrowOrderWriter.BorrowTransition transition =
                new BorrowOrderWriter.BorrowTransition(
                        order.id(),
                        lenderId,
                        item.id(),
                        order.borrowerUserId(),
                        reference.borrowerRefId(),
                        reference.nameSnapshot(),
                        occurredAt
                );

        return orderWriter
                .borrow(transition)
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Borrow order update returned no result."
                                )
                        )
                )
                .map(updated -> {
                    if (!updated) {
                        return Result.<BorrowOrderResult>failure(
                                BorrowOrderDomainError.invalidStatus()
                        );
                    }

                    return Result.success(
                            new BorrowOrderResult(
                                    command.orderId(),
                                    "borrowed",
                                    occurredAt
                            )
                    );
                });
    }

    private Instant transitionTimeFor(
            BorrowOrderReader.LockedOrder order
    ) {
        Instant occurredAt = clock.now();

        if (occurredAt.isBefore(order.requestedAt())) {
            occurredAt = order.requestedAt();
        }

        if (order.approvedAt() != null
                && occurredAt.isBefore(order.approvedAt())) {
            occurredAt = order.approvedAt();
        }

        if (occurredAt.isBefore(order.updatedAt())) {
            occurredAt = order.updatedAt();
        }

        return occurredAt;
    }

    private Mono<Result<BorrowOrderResult>> failure(
            BorrowOrderDomainError error
    ) {
        return Mono.just(
                Result.failure(error)
        );
    }
}
