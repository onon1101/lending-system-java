package onon1101.lendingsystem.auth.emailVerificationResend;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface EmailVerificationResendUseCase {
    Mono<Result<ResendEmailVerificationResult>> resend(
            ResendEmailVerificationCommand command);
}
