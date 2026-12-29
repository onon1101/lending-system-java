package onon1101.lendingsystem.configuration.integration;

import onon1101.lendingsystem.borrower.lookup.LookupBorrowerUseCase;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerUseCase;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.integration.order.borrower.BorrowerReferenceReaderAdapter;
import onon1101.lendingsystem.integration.order.borrower.BorrowerResolverAdapter;
import onon1101.lendingsystem.integration.order.item.LoanItemLockerAdapter;
import onon1101.lendingsystem.item.history.ItemLoanHistoryEntry;
import onon1101.lendingsystem.item.history.LoanHistoryReader;
import onon1101.lendingsystem.item.lock.LockItemUseCase;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;
import onon1101.lendingsystem.order.create.CreateOrderReader;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.history.LoanHistoryUseCase;
import onon1101.lendingsystem.order.manual.port.BorrowerReferenceReader;
import onon1101.lendingsystem.order.port.LoanItemLocker;
import onon1101.lendingsystem.item.loanState.ItemLoanStateUseCase;
import onon1101.lendingsystem.order.port.LoanItemStateWriter;
import onon1101.lendingsystem.integration.order.item.LoanItemStateWriterAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OrderIntegrationConfiguration {

    @Bean
    LoanItemStateWriter loanItemStateWriter(ItemLoanStateUseCase items) {
        return new LoanItemStateWriterAdapter(items);
    }

    @Bean
    LoanItemLocker loanItemLocker(LockItemUseCase items) {
        return new LoanItemLockerAdapter(items);
    }

    @Bean
    CreateOrderReader createOrderReader(LoanItemLocker items, ExternalIdCodec ids) {
        return id -> items.lock(ItemId.of(ids.decode(ExternalIdCodec.Resource.ITEM, id)))
                .map(item -> new CreateOrderReader.OrderItem(item.id().value(), item.owner().value(),
                        item.name(), "available".equals(item.status())));
    }

    @Bean
    LoanHistoryReader loanHistoryReader(LoanHistoryUseCase orders, ExternalIdCodec ids) {
        return (item, owner, page) -> orders.forLender(ItemId.of(item.value()), LenderId.of(owner), page)
                .map(entries -> entries.stream().map(e -> new ItemLoanHistoryEntry(
                        ids.encode(ExternalIdCodec.Resource.LOAN, e.loanId()), e.borrowerName(),
                        e.status(), e.borrowedAt(), e.returnedAt())).toList());
    }

    /**
     * 系統申請借閱流程。
     */
    @Bean
    BorrowerResolver borrowerResolver(
            ResolveBorrowerUseCase useCase
    ) {
        return new BorrowerResolverAdapter(useCase);
    }

    /**
     * 手動借閱流程。
     */
    @Bean
    BorrowerReferenceReader borrowerReferenceReader(
            LookupBorrowerUseCase useCase
    ) {
        return new BorrowerReferenceReaderAdapter(useCase);
    }
}
