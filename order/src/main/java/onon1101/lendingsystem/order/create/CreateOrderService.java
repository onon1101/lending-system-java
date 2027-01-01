package onon1101.lendingsystem.order.create;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.order.create.error.InvalidOrderDatesDomainError;
import onon1101.lendingsystem.order.create.error.OrderConflictDomainError;
import onon1101.lendingsystem.order.create.error.OrderItemNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class CreateOrderService implements CreateOrderUseCase {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Taipei");

    private final CreateOrderReader orderReader;
    private final CreateOrderWriter orderWriter;
    private final PermissionChecker permissionChecker;
    private final IClock clock;

    public CreateOrderService(
            CreateOrderReader orderReader,
            CreateOrderWriter orderWriter,
            PermissionChecker permissionChecker,
            IClock clock) {
        this.orderReader = orderReader;
        this.orderWriter = orderWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
    }

    @Transactional
    @Override
    @AuditedOperation(value = "order_created", targetArgument = 0, targetProperty = "itemId")
    public Mono<Result<CreateOrderResult>> create(CreateOrderCommand command) {
        return permissionChecker
                .require("order:create")
                .flatMap(currentUser -> createOrder(currentUser, command));
    }

    private Mono<Result<CreateOrderResult>> createOrder(
            CurrentUserContext currentUser, CreateOrderCommand command) {
        Instant now = clock.now();
        LocalDate today = now.atZone(BUSINESS_ZONE).toLocalDate();

        if (command.plannedBorrowDate().isBefore(today)) {
            return Mono.just(
                    Result.failure(
                            new InvalidOrderDatesDomainError(
                                    "Planned borrow date must not be before.")));
        }

        if (!command.plannedReturnDate().isAfter(command.plannedBorrowDate())) {
            return Mono.just(
                    Result.failure(
                            new InvalidOrderDatesDomainError(
                                    "Planned return date must be after planned.")));
        }

        LocalDate latestReturnDate = today.plusYears(10);

        if (command.plannedReturnDate().isAfter(latestReturnDate)) {
            return Mono.just(
                    Result.failure(
                            new InvalidOrderDatesDomainError(
                                    "Planned return date must not exceed "
                                            + latestReturnDate
                                            + " (ten years from today).")));
        }

        return orderReader
                .findItemForUpdate(command.itemId())
                .flatMap(item -> createOrderForItem(currentUser, command, item, now))
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () -> Result.failure(new OrderItemNotFoundDomainError())));
    }

    private Mono<Result<CreateOrderResult>> createOrderForItem(
            CurrentUserContext currentUser,
            CreateOrderCommand command,
            CreateOrderReader.OrderItem item,
            Instant now) {

        if (item.ownerId() == currentUser.privateUserId()) {
            return Mono.just(Result.failure(OrderConflictDomainError.cannotBorrowOwnItem()));
        }

        if (!item.acceptsRequests()) {
            return Mono.just(Result.failure(OrderConflictDomainError.itemUnavailable()));
        }

        CreateOrderWriter.NewOrder newOrder =
                new CreateOrderWriter.NewOrder(
                        item.id(),
                        currentUser.privateUserId(),
                        item.ownerId(),
                        item.name(),
                        command.plannedBorrowDate(),
                        command.plannedReturnDate(),
                        now);

        return orderWriter
                .create(newOrder)
                .map(
                        orderId ->
                                Result.success(
                                        new CreateOrderResult(
                                                orderId,
                                                CreateOrderResult.Status.PENDING,
                                                newOrder.plannedBorrowDate(),
                                                newOrder.plannedReturnDate())))
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () ->
                                        Result.failure(
                                                OrderConflictDomainError.openRequestExists())));
    }
}
