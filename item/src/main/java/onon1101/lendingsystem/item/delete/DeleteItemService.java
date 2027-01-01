package onon1101.lendingsystem.item.delete;

import java.time.Instant;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.item.delete.error.ItemNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class DeleteItemService implements DeleteItemUseCase {

    private final DeleteItemWriter itemWriter;
    private final PermissionChecker permissionChecker;
    private final IClock clock;

    public DeleteItemService(
            DeleteItemWriter itemWriter, PermissionChecker permissionChecker, IClock clock) {
        this.itemWriter = itemWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
    }

    @Transactional
    @Override
    @AuditedOperation(value = "item_deleted", targetArgument = 0, targetProperty = "itemId")
    public Mono<Result<DeleteItemResult>> delete(DeleteItemCommand command) {
        Instant archivedAt = clock.now();
        return permissionChecker
                .require("item:delete:own")
                .flatMap(
                        currentUser ->
                                itemWriter.archiveOwnedItem(
                                        command.itemId(), currentUser.privateUserId(), archivedAt))
                .map(
                        archived ->
                                archived
                                        ? Result.success(
                                                new DeleteItemResult(command.itemId(), archivedAt))
                                        : Result.failure(new ItemNotFoundDomainError()));
    }
}
