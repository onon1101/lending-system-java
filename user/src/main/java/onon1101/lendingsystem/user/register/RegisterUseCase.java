package onon1101.lendingsystem.user.register;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface RegisterUseCase {
    Mono<Result<RegisterResult>> register(RegisterCommand command);
}
