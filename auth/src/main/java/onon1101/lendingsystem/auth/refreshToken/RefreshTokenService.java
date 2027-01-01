package onon1101.lendingsystem.auth.refreshToken;

import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.auth.login.token.AccessTokenService;
import onon1101.lendingsystem.auth.login.token.RefreshTokenIssuer;
import onon1101.lendingsystem.auth.login.token.RefreshTokenSession;
import onon1101.lendingsystem.auth.refreshToken.error.InvalidRefreshTokenDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class RefreshTokenService implements RefreshTokenUseCase {

    private final RefreshTokenIssuer refreshTokenIssuer;
    private final AccessTokenService accessTokenService;

    public RefreshTokenService(
            RefreshTokenIssuer refreshTokenIssuer, AccessTokenService accessTokenService) {
        this.refreshTokenIssuer = refreshTokenIssuer;
        this.accessTokenService = accessTokenService;
    }

    @Override
    @AuditedOperation(value = "token_refreshed")
    public Mono<Result<RefreshTokenResult>> refresh(RefreshTokenCommand command) {
        return refreshTokenIssuer
                .consume(command.refreshToken())
                .flatMap(this::issue)
                .switchIfEmpty(
                        Mono.fromSupplier(
                                () -> Result.failure(new InvalidRefreshTokenDomainError())));
    }

    private Mono<Result<RefreshTokenResult>> issue(RefreshTokenSession session) {
        String accessToken =
                accessTokenService.createToken(session.publicUserId(), session.username());
        return refreshTokenIssuer
                .createToken(session.privateUserId(), session.publicUserId(), session.username())
                .map(
                        newRefreshToken ->
                                Result.success(
                                        new RefreshTokenResult(
                                                accessToken, accessTokenService.expiresInSeconds(),
                                                newRefreshToken,
                                                        refreshTokenIssuer.expiresInSeconds())));
    }
}
