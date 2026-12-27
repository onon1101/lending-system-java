package onon1101.lendingsystem.borrower.resolve;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import reactor.core.publisher.Mono;

import java.time.Instant;

public interface ResolveBorrowerRepository {

    Mono<ResolveBorrowerResult> findLinkedBorrower(
            OwnerId ownerId,
            LinkedUserId linkedUserId
    );

    Mono<Void> createIfAbsent(
            OwnerId ownerId,
            LinkedUserId linkedUserId,
            BorrowerDisplayName displayName,
            Instant now
    );
}
