package onon1101.lendingsystem.auth.emailVerificationConfirm;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface ValidateEmailUseCase {
    Mono<Result<ValidateEmailResult>> execute(ValidateEmailCommand command);
}
