package onon1101.lendingsystem.configuration.transaction;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;

@Configuration(proxyBeanMethods = false)
public class ReactiveTransactionConfiguration {

    @Bean
    @ConditionalOnMissingBean(TransactionalOperator.class)
    public TransactionalOperator transactionalOperator(
            ReactiveTransactionManager manager
    ) {
        return TransactionalOperator.create(manager);
    }
}
