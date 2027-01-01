package onon1101.lendingsystem.order.returnOrder;

import java.time.Instant;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.order.domain.LoanStatus;
import onon1101.lendingsystem.order.returnOrder.error.ReturnOrderDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class ReturnOrderService implements ReturnOrderUseCase {
    private final ReturnOrderReader orderReader;
    private final ReturnOrderWriter orderWriter;
    private final PermissionChecker permissionChecker;
    private final IClock clock;

    public ReturnOrderService(
            ReturnOrderReader orderReader,
            ReturnOrderWriter orderWriter,
            PermissionChecker permissionChecker,
            IClock clock) {
        this.orderReader = orderReader;
        this.orderWriter = orderWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
    }

    @Transactional
    @Override
    @AuditedOperation(value = "order_returned", targetArgument = 0, targetProperty = "orderId")
    public Mono<Result<ReturnOrderResult>> returnOrder(ReturnOrderCommand command) {
        return permissionChecker
                .require("order:return:related")
                .flatMap(user -> returnOrderForActor(command, user.privateUserId()));
    }

    private Mono<Result<ReturnOrderResult>> returnOrderForActor(
            ReturnOrderCommand command, long actorId) {
        return orderReader
                .lockItemForOrder(command.orderId(), actorId)
                .flatMap(
                        item -> {
                            if (item.ownerId() != actorId) {
                                return failure(ReturnOrderDomainError.notFound());
                            }
                            return orderReader
                                    .findOrderForUpdate(command.orderId(), actorId, item.id())
                                    .flatMap(
                                            order ->
                                                    returnOrderLockedOrder(
                                                            command, actorId, item, order));
                        })
                .switchIfEmpty(Mono.defer(() -> failure(ReturnOrderDomainError.notFound())));
    }

    private Mono<Result<ReturnOrderResult>> returnOrderLockedOrder(
            ReturnOrderCommand command,
            long actorId,
            ReturnOrderReader.OrderItem item,
            ReturnOrderReader.LockedOrder order) {
        if (!LoanStatus.fromValue(order.status()).canReturn()) {
            return failure(ReturnOrderDomainError.invalidStatus());
        }
        Instant occurredAt = transitionTimeFor(order);

        return orderWriter
                .returnOrder(order.id(), actorId, item.id(), occurredAt)
                .map(
                        updated -> {
                            if (!updated) {
                                return Result.<ReturnOrderResult>failure(
                                        ReturnOrderDomainError.invalidStatus());
                            }
                            return Result.success(
                                    new ReturnOrderResult(
                                            command.orderId(),
                                            LoanStatus.RETURNED.value(),
                                            occurredAt));
                        });
    }

    private Instant transitionTimeFor(ReturnOrderReader.LockedOrder order) {
        java.util.Objects.requireNonNull(order.borrowedAt(), "Missing borrowing time.");
        Instant occurredAt = clock.now();
        if (occurredAt.isBefore(order.borrowedAt())) {
            occurredAt = order.borrowedAt();
        }
        if (occurredAt.isBefore(order.updatedAt())) {
            occurredAt = order.updatedAt();
        }
        return occurredAt;
    }

    private Mono<Result<ReturnOrderResult>> failure(ReturnOrderDomainError error) {
        return Mono.just(Result.failure(error));
    }
}
