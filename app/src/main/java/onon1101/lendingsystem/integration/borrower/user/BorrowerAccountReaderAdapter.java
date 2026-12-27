package onon1101.lendingsystem.integration.borrower.user;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;

import onon1101.lendingsystem.user.lookup.LookupUserUseCase;

import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

@Component
public class BorrowerAccountReaderAdapter implements BorrowerAccountReader {

    private final LookupUserUseCase  lookupUser;

    public BorrowerAccountReaderAdapter(
            LookupUserUseCase lookupUser
    ) {
        this.lookupUser = lookupUser;
    }

    @Override
    public Mono<BorrowerDisplayName> findDefaultDisplayName(
            LinkedUserId linkedUserId
    ) {
        return lookupUser
                .execute(BorrowerAccountMapper.toQuery(linkedUserId))
                .map(BorrowerAccountMapper::toDisplayName);
    }
}
