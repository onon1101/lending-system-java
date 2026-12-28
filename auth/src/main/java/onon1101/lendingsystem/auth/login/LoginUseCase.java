package onon1101.lendingsystem.auth.login;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface LoginUseCase {
    Mono<Result<LoginResult>> login(LoginCommand command);
}
