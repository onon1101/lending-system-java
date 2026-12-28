package onon1101.lendingsystem.user.lookup;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface LookupUserUseCase {

    Mono<LookupUserResult> execute(
            LookupUserQuery query
    );
}
