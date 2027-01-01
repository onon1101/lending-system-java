package onon1101.lendingsystem.order.approve;

import java.time.Instant;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.order.approve.error.ApproveOrderDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class ApproveOrderService implements ApproveOrderUseCase {

    private static final String PENDING = "pending";
    private static final String APPROVED = "approved";
    private static final String AVAILABLE = "available";

    private final ApproveOrderReader orderReader;
    private final ApproveOrderWriter orderWriter;
    private final PermissionChecker permissionChecker;
    private final IClock clock;

    public ApproveOrderService(
            ApproveOrderReader orderReader,
            ApproveOrderWriter orderWriter,
            PermissionChecker permissionChecker,
            IClock clock) {
        this.orderReader = orderReader;
        this.orderWriter = orderWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
    }

    @Transactional
    @Override
    @AuditedOperation(value = "order_approved", targetArgument = 0, targetProperty = "orderId")
    public Mono<Result<ApproveOrderResult>> approve(ApproveOrderCommand command) {

        return permissionChecker
                .require("order:approve:owned-item")
                .flatMap(user -> approveForLender(command, user.privateUserId()));
    }

    private Mono<Result<ApproveOrderResult>> approveForLender(
            ApproveOrderCommand command, long lenderId) {

        return orderReader
                .lockItemForOrder(command.orderId(), lenderId)
                .flatMap(
                        item -> {
                            if (item.ownerId() != lenderId) {
                                return failure(ApproveOrderDomainError.notFound());
                            }

                            return approveForItem(command, lenderId, item);
                        })
                .switchIfEmpty(Mono.defer(() -> failure(ApproveOrderDomainError.notFound())));
    }

    private Mono<Result<ApproveOrderResult>> approveForItem(
            ApproveOrderCommand command, long lenderId, ApproveOrderReader.OrderItem item) {
        return orderReader
                .findOrderForUpdate(command.orderId(), lenderId, item.id())
                .flatMap(order -> approveLockedOrder(command, lenderId, item, order));
    }

    private Mono<Result<ApproveOrderResult>> approveLockedOrder(
            ApproveOrderCommand command,
            long lenderId,
            ApproveOrderReader.OrderItem item,
            ApproveOrderReader.PendingOrder order) {

        if (!PENDING.equals(order.status())) {
            return failure(ApproveOrderDomainError.invalidStatus());
        }

        if (!AVAILABLE.equals(item.status())) {
            return failure(ApproveOrderDomainError.invalidStatus());
        }

        Instant approvedAt = clock.now();

        if (approvedAt.isBefore(order.requestedAt())) {
            return failure(ApproveOrderDomainError.invalidApprovalTime());
        }

        return approveIfNotActiveOrder(command, lenderId, item.id(), order.id(), approvedAt);
    }

    private Mono<Result<ApproveOrderResult>> approveIfNotActiveOrder(
            ApproveOrderCommand command,
            long lenderId,
            long itemId,
            long orderId,
            Instant approvedAt) {

        return orderWriter
                .hasActiveOrder(itemId)
                .flatMap(
                        activeOrderExists -> {
                            if (activeOrderExists) {
                                return failure(ApproveOrderDomainError.activeOrderExists());
                            }

                            return persistApproval(command, lenderId, itemId, orderId, approvedAt);
                        });
    }

    private Mono<Result<ApproveOrderResult>> persistApproval(
            ApproveOrderCommand command,
            long lenderId,
            long itemId,
            long orderId,
            Instant approvedAt) {

        return orderWriter
                .approve(orderId, lenderId, itemId, approvedAt)
                .map(
                        updated -> {
                            if (!updated) {
                                return Result.failure(ApproveOrderDomainError.invalidStatus());
                            }

                            ApproveOrderResult result =
                                    new ApproveOrderResult(command.orderId(), APPROVED, approvedAt);

                            return Result.success(result);
                        });
    }

    private Mono<Result<ApproveOrderResult>> failure(ApproveOrderDomainError error) {
        return Mono.just(Result.failure(error));
    }
}
