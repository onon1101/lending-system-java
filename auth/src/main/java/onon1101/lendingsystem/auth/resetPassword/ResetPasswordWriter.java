package onon1101.lendingsystem.auth.resetPassword;

import java.time.Instant;
import reactor.core.publisher.Mono;

public interface ResetPasswordWriter {

    Mono<Boolean> updatePassword(
            String publicUserId, String encodedPassword, Instant tokenIssuedAt);
}
