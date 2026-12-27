package onon1101.lendingsystem.user.lookup;

import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class LookupUserService implements LookupUserUseCase {

    private final LookupUserReader reader;

    public LookupUserService(
            LookupUserReader reader
    ) {
            this.reader = reader;
    }

    @Override
    public Mono<LookupUserResult> execute(
            LookupUserQuery query
    ) {
        return reader
                .findById(query.userId());
    }
}
