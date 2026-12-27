package onon1101.lendingsystem.user.lookup;

import onon1101.lendingsystem.user.domain.UserId;
import reactor.core.publisher.Mono;

public interface LookupUserReader {

    Mono<LookupUserResult> findById(
            UserId userId
    );
}
