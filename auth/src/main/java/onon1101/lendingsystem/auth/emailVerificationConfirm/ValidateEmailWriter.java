package onon1101.lendingsystem.auth.emailVerificationConfirm;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface ValidateEmailWriter {

    Mono<Boolean> updateStateByPublicId(String email);
}
