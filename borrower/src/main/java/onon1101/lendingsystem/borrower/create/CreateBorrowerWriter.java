package onon1101.lendingsystem.borrower.create;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.shared.domain.UserId;
import reactor.core.publisher.Mono;

import java.time.Instant;

public interface CreateBorrowerWriter {

    Mono<String> create(
            UserId ownerId,
            BorrowerDisplayName displayName,
            Instant now
    );
}
