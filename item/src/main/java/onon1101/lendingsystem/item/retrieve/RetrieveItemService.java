package onon1101.lendingsystem.item.retrieve;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.infrastructure.image.ImagePreviewUrlResolver;
import onon1101.lendingsystem.item.retrieve.error.ItemNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class RetrieveItemService implements RetrieveItemUseCase {

    private final RetrieveItemReader itemReader;
    private final PermissionChecker permissionChecker;
    private final ImagePreviewUrlResolver imageResolver;

    public RetrieveItemService(
            RetrieveItemReader itemReader,
            PermissionChecker permissionChecker,
            ImagePreviewUrlResolver imageResolver) {
        this.itemReader = itemReader;
        this.permissionChecker = permissionChecker;
        this.imageResolver = imageResolver;
    }

    @Transactional(readOnly = true)
    @Override
    public Mono<Result<RetrieveItemResult>> retrieve(String itemId) {
        return permissionChecker
                .require("item:read")
                .flatMap(
                        currentUser ->
                                itemReader.findVisibleItem(itemId, currentUser.privateUserId()))
                .flatMap(
                        item ->
                                imageResolver
                                        .resolve(item.coverObjectKey())
                                        .map(url -> RetrieveItemResult.from(item, url))
                                        .defaultIfEmpty(RetrieveItemResult.from(item))
                                        .map(Result::success))
                .switchIfEmpty(
                        Mono.fromSupplier(() -> Result.failure(new ItemNotFoundDomainError())));
    }
}
