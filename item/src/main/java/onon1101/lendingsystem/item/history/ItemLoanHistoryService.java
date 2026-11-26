package onon1101.lendingsystem.item.history;

import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;

import onon1101.lendingsystem.item.history.error.ItemLoanHistoryNotFoundDomainError;
import onon1101.lendingsystem.shared.domain.Result;

import onon1101.lendingsystem.shared.pagination.PageSpec;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Mono;

@Service
public class ItemLoanHistoryService {

    private final ItemLoanHistoryReader historyReader;
    private final CurrentUserProvider currentUserProvider;

    public ItemLoanHistoryService(
            ItemLoanHistoryReader historyReader,
            CurrentUserProvider currentUserProvider
    ) {
        this.historyReader = historyReader;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional(readOnly = true)
    public Mono<Result<ItemLoanHistoryResult>> list(String itemId, PageSpec page) {
        return currentUserProvider.getCurrentUser()
                .flatMap(user -> historyReader.findForOwner(itemId, user.privateUserId(), page))
                .map(entries -> Result.success(ItemLoanHistoryResult.from(entries, page)))
                .switchIfEmpty(Mono.fromSupplier(
                        () -> Result.failure(new ItemLoanHistoryNotFoundDomainError())
                ));
    }
}
