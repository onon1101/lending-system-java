package onon1101.lendingsystem.order.borrow.port;

import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface BorrowerResolver {

    Mono<BorrowerReference> resolve(
            LenderId lenderId,
            BorrowerUserId borrowerUserId
    );
}
