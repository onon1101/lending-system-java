package onon1101.lendingsystem.auth.emailVerificationConfirm;

import reactor.core.publisher.Mono;

public interface ValidateEmailWriter {

    Mono<Boolean> updateStateByPublicId(String email);
}
