package onon1101.lendingsystem.borrower.resolve.port;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface BorrowerAccountReader {

    Mono<BorrowerDisplayName> findDefaultDisplayName(
            LinkedUserId linkedUserId
    );
}
