package onon1101.lendingsystem.borrower.create;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import reactor.core.publisher.Mono;

import java.time.Instant;

public interface CreateBorrowerWriter {

    Mono<String> create(
            OwnerId ownerId,
            BorrowerDisplayName displayName,
            Instant now
    );
}
