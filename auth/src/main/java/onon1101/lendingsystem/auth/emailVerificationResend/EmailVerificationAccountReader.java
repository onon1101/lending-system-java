package onon1101.lendingsystem.auth.emailVerificationResend;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface EmailVerificationAccountReader {

    Mono<EmailVerificationAccount> findPendingByEmail(String email);
}
