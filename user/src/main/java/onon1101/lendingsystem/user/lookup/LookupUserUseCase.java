package onon1101.lendingsystem.user.lookup;

import reactor.core.publisher.Mono;

public interface LookupUserUseCase {

    Mono<LookupUserResult> execute(
            LookupUserQuery query
    );
}
