package onon1101.lendingsystem.auth.emailVerificationResend.redis;

import reactor.core.publisher.Mono;

public interface EmailVerificationResendThrottle {

    Mono<Boolean> acquire(String publicUserId);
}
