package onon1101.lendingsystem.item.history.error;

import onon1101.lendingsystem.shared.domain.DomainError;

public final class ItemLoanHistoryNotFoundDomainError extends DomainError {

    public ItemLoanHistoryNotFoundDomainError() {
        super("Item.NotFound", "The requested item does not exist or is not owned by the caller.");
    }
}
