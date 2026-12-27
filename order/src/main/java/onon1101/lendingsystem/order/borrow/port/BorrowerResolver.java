package onon1101.lendingsystem.order.borrow.port;

import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;
import reactor.core.publisher.Mono;

public interface BorrowerResolver {

    Mono<BorrowerReference> resolve(
            LenderId lenderId,
            BorrowerUserId borrowerUserId
    );
}
