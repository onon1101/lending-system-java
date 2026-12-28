package onon1101.lendingsystem;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;
import onon1101.lendingsystem.integration.borrower.user.BorrowerAccountReaderAdapter;
import onon1101.lendingsystem.integration.order.borrower.BorrowerReferenceReaderAdapter;
import onon1101.lendingsystem.integration.order.borrower.BorrowerResolverAdapter;
import onon1101.lendingsystem.order.manual.port.BorrowerReferenceReader;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.transaction.reactive.TransactionalOperator;

@SpringBootTest
class LendingSystemApplicationTests {

    @Test
    void contextLoads(@Autowired BorrowerResolver resolver,
                      @Autowired BorrowerReferenceReader referenceReader,
                      @Autowired BorrowerAccountReader accounts,
                      @Autowired PasswordEncoder encoder,
                      @Autowired SecurityWebFilterChain security,
                      @Autowired TransactionalOperator transaction) {
        assertInstanceOf(BorrowerResolverAdapter.class, resolver);
        assertInstanceOf(BorrowerReferenceReaderAdapter.class, referenceReader);
        assertInstanceOf(BorrowerAccountReaderAdapter.class, accounts);
    }
}
