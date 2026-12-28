package onon1101.lendingsystem.auth.refreshToken;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface RefreshTokenUseCase {
    Mono<Result<RefreshTokenResult>> refresh(RefreshTokenCommand command);
}
