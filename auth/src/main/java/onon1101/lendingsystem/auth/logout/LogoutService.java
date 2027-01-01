package onon1101.lendingsystem.auth.logout;

import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.auth.login.token.RefreshTokenIssuer;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class LogoutService implements LogoutUseCase {

    private final RefreshTokenIssuer refreshTokenIssuer;

    public LogoutService(RefreshTokenIssuer refreshTokenIssuer) {
        this.refreshTokenIssuer = refreshTokenIssuer;
    }

    @Override
    @AuditedOperation(value = "session_revoked")
    public Mono<Void> logout(LogoutCommand command) {
        return refreshTokenIssuer.revoke(command.refreshToken());
    }
}
