package onon1101.lendingsystem.configuration.integration;

import onon1101.lendingsystem.borrower.lookup.LookupBorrowerUseCase;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerUseCase;
import onon1101.lendingsystem.integration.order.borrower.BorrowerReferenceReaderAdapter;
import onon1101.lendingsystem.integration.order.borrower.BorrowerResolverAdapter;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;
import onon1101.lendingsystem.order.manual.port.BorrowerReferenceReader;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration(proxyBeanMethods = false)
public class OrderIntegrationConfiguration {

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
