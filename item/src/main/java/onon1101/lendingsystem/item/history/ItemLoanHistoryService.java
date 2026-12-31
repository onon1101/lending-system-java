package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import onon1101.lendingsystem.item.history.error.ItemLoanHistoryNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class ItemLoanHistoryService implements ItemLoanHistoryUseCase {

    private final ItemLoanHistoryReader historyReader;
    private final CurrentUserProvider currentUserProvider;

    public ItemLoanHistoryService(
            ItemLoanHistoryReader historyReader, CurrentUserProvider currentUserProvider) {
        this.historyReader = historyReader;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional(readOnly = true)
    @Override
    public Mono<Result<ItemLoanHistoryResult>> list(String itemId, PageSpec page) {
        return currentUserProvider.getCurrentUser()
                .map(user -> user.privateUserId())
                // Database-generated user IDs are positive; zero represents an anonymous viewer.
                .onErrorResume(AuthenticationCredentialsNotFoundException.class, error -> Mono.just(0L))
                .defaultIfEmpty(0L)
                .flatMap(viewerId -> historyReader.findVisible(itemId, viewerId, page)
                        .flatMap(entries -> {
                            var result = ItemLoanHistoryResult.from(entries, page);
                            return historyReader.findSoldAt(itemId, viewerId)
                                    .map(at -> new ItemLoanHistoryResult(result.page(), result.history(), at, null))
                                    .defaultIfEmpty(result)
                                    .flatMap(withSale -> historyReader.findPurchaseDate(itemId, viewerId)
                                            .map(date -> new ItemLoanHistoryResult(withSale.page(), withSale.history(), withSale.soldAt(), date))
                                            .defaultIfEmpty(withSale));
                        }))
                .map(Result::success)
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () -> Result.failure(new ItemLoanHistoryNotFoundDomainError())));
    }
}
