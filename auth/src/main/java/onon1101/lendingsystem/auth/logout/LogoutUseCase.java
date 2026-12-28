package onon1101.lendingsystem.auth.logout;

import reactor.core.publisher.Mono;

public interface LogoutUseCase {
    Mono<Void> logout(LogoutCommand command);
}
