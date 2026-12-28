package onon1101.lendingsystem.configuration.integration;

import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;
import onon1101.lendingsystem.integration.borrower.user.BorrowerAccountReaderAdapter;
import onon1101.lendingsystem.user.lookup.LookupUserUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BorrowerIntegrationConfiguration {

    @Bean
    BorrowerAccountReader borrowerAccountReader(LookupUserUseCase useCase) {
        return new BorrowerAccountReaderAdapter(useCase);
    }
}
