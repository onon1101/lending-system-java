package onon1101.lendingsystem.item.update;

import java.time.Instant;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.item.domain.Item;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemDomainException;
import onon1101.lendingsystem.item.domain.ItemName;
import onon1101.lendingsystem.item.update.error.ItemNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class UpdateItemService implements UpdateItemUseCase {

    private final UpdateItemReader itemReader;
    private final UpdateItemWriter itemWriter;
    private final PermissionChecker permissionChecker;
    private final IClock clock;

    public UpdateItemService(
            UpdateItemReader itemReader,
            UpdateItemWriter itemWriter,
            PermissionChecker permissionChecker,
            IClock clock) {
        this.itemReader = itemReader;
        this.itemWriter = itemWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
    }

    @Transactional
    @Override
    @AuditedOperation(value = "item_updated", targetArgument = 0, targetProperty = "itemId")
    public Mono<Result<UpdateItemResult>> update(UpdateItemCommand command) {
        return permissionChecker
                .require("item:update:own")
                .flatMap(
                        currentUser ->
                                itemReader.finOwnedItem(
                                        command.itemId(), currentUser.privateUserId()))
                .flatMap(item -> updateItem(item, command))
                .switchIfEmpty(
                        Mono.fromSupplier(() -> Result.failure(new ItemNotFoundDomainError())));
    }

    private Mono<Result<UpdateItemResult>> updateItem(Item item, UpdateItemCommand command) {

        Instant now = clock.now();
        ItemAvailability previousAvailability = item.availability();

        if (command.availability() != null) {
            if (previousAvailability != ItemAvailability.AVAILABLE
                    && previousAvailability != ItemAvailability.UNAVAILABLE) {
                throw new ItemDomainException("目前狀態不允許調整可用性");
            }
            switch (command.availability()) {
                case AVAILABLE -> item.makeAvailable(now);
                case UNAVAILABLE -> item.makeUnavailable(now);
            }
        }

        item.updateDetails(
                ItemName.of(command.name()),
                ItemDescription.of(command.description()),
                command.details(),
                now);

        return itemWriter
                .update(item, previousAvailability)
                .map(
                        updated ->
                                updated
                                        ? Result.success(
                                                new UpdateItemResult(
                                                        command.itemId(),
                                                        item.name().value(),
                                                        item.description().value(),
                                                        item.updatedAt()))
                                        : Result.failure(new ItemNotFoundDomainError()));
    }
}
