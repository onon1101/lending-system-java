package onon1101.lendingsystem.auth.resetPassword;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface ResetPasswordUseCase {
    Mono<Result<ResetPasswordResult>> execute(ResetPasswordCommand command);
}
