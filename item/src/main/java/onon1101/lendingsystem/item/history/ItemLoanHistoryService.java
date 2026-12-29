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
                .require("item:read")
                .flatMap(user -> historyReader.findVisible(itemId, user.privateUserId(), page)
                        .flatMap(entries -> {
                            var result = ItemLoanHistoryResult.from(entries, page);
                            return historyReader.findSoldAt(itemId, user.privateUserId())
                                    .map(at -> new ItemLoanHistoryResult(result.page(), result.history(), at, null))
                                    .defaultIfEmpty(result)
                                    .flatMap(withSale -> historyReader.findPurchaseDate(itemId, user.privateUserId())
                                            .map(date -> new ItemLoanHistoryResult(withSale.page(), withSale.history(), withSale.soldAt(), date))
                                            .defaultIfEmpty(withSale));
                        }))
                .map(Result::success)
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () -> Result.failure(new ItemLoanHistoryNotFoundDomainError())));
    }
}
