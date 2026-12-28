package onon1101.lendingsystem.auth.forgotPassword;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface ForgotPasswordUseCase {
    Mono<Result<ForgotPasswordResult>> handle(ForgotPasswordCommand command);
}
