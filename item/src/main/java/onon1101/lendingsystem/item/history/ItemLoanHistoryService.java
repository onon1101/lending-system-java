package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.item.history.error.ItemLoanHistoryNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class ItemLoanHistoryService implements ItemLoanHistoryUseCase {

    private final ItemLoanHistoryReader historyReader;
    private final PermissionChecker permissionChecker;

    public ItemLoanHistoryService(
            ItemLoanHistoryReader historyReader, PermissionChecker permissionChecker) {
        this.historyReader = historyReader;
        this.permissionChecker = permissionChecker;
    }

    @Transactional(readOnly = true)
    @Override
    public Mono<Result<ItemLoanHistoryResult>> list(String itemId, PageSpec page) {
        return permissionChecker
                .require("item:history:read:own")
                .flatMap(user -> historyReader.findForOwner(itemId, user.privateUserId(), page))
                .map(entries -> Result.success(ItemLoanHistoryResult.from(entries, page)))
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () -> Result.failure(new ItemLoanHistoryNotFoundDomainError())));
    }
}
