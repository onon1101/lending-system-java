package onon1101.lendingsystem.auth.forgotPassword;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface ForgotPasswordAccountReader {
    Mono<ForgotPasswordAccount> findByEmail(String email);
}
