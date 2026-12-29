package onon1101.lendingsystem.item.create;

import java.time.Instant;
import onon1101.lendingsystem.application.audit.AuditedCommand;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.idempotency.IdempotencyUseCase;
import onon1101.lendingsystem.item.create.audit.CreateItemAuditPolicy;
import onon1101.lendingsystem.item.domain.ItemDescription;
import onon1101.lendingsystem.item.domain.ItemDetails;
import onon1101.lendingsystem.item.domain.ItemName;
import onon1101.lendingsystem.shared.time.IClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class CreateItemService implements CreateItemUseCase {

    private final CreateItemWriter itemWriter;
    private final PermissionChecker permissionChecker;
    private final IdempotencyUseCase idempotencyService;
    private final IClock clock;

    public CreateItemService(
            CreateItemWriter itemWriter,
            PermissionChecker permissionChecker,
            IClock clock,
            IdempotencyUseCase idempotencyService) {
        this.itemWriter = itemWriter;
        this.permissionChecker = permissionChecker;
        this.clock = clock;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    @AuditedCommand(CreateItemAuditPolicy.class)
    @Override
    public Mono<CreateItemResult> create(CreateItemCommand command) {
        return permissionChecker
                .require("item:create")
                .flatMap(currentUser -> {
                    ItemName name = ItemName.of(command.name());
                    ItemDescription description =
                            ItemDescription.of(command.description());

                    CreateItemPayload payload = new CreateItemPayload(
                            name.value(),
                            description.value(),
                            command.details());

                    return idempotencyService.<CreateItemResult>execute(
                            currentUser.privateUserId(),
                            "item.create",
                            command.idempotencyKey(),
                            payload,
                            CreateItemResult.class,
                            () -> createItem(
                                    currentUser,
                                    name,
                                    description,
                                    command.details()));
                });
    }

    private Mono<CreateItemResult> createItem(
            CurrentUserContext currentUser,
            ItemName name,
            ItemDescription description,
            ItemDetails details) {

        Instant now = clock.now();

        return itemWriter
                .create(
                        currentUser.privateUserId(),
                        name,
                        description,
                        details,
                        now)
                .map(CreateItemResult::new);
    }

    private record CreateItemPayload(
            String name,
            String description,
            ItemDetails details) {}
}
