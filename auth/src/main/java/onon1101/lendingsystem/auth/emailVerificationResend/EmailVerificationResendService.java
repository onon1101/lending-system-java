package onon1101.lendingsystem.auth.emailVerificationResend;

import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.auth.emailVerificationResend.email.EmailVerificationResendRequested;
import onon1101.lendingsystem.auth.emailVerificationResend.redis.EmailVerificationResendThrottle;
import onon1101.lendingsystem.infrastructure.security.token.emailvalidation.EmailValidateTokenService;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.email.EmailUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.reactive.TransactionalEventPublisher;
import reactor.core.publisher.Mono;

@Service
public class EmailVerificationResendService implements EmailVerificationResendUseCase {

    private final EmailVerificationAccountReader accountReader;
    private final EmailVerificationResendThrottle throttle;
    private final EmailValidateTokenService tokenService;
    private final TransactionalEventPublisher eventPublisher;

    public EmailVerificationResendService(
            EmailVerificationAccountReader accountReader,
            EmailVerificationResendThrottle throttle,
            EmailValidateTokenService tokenService,
            TransactionalEventPublisher eventPublisher) {
        this.accountReader = accountReader;
        this.throttle = throttle;
        this.tokenService = tokenService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    @Override
    @AuditedOperation(value = "email_verification_resent")
    public Mono<Result<ResendEmailVerificationResult>> resend(
            ResendEmailVerificationCommand command) {
        if (EmailUtil.validateEmail(command.email())) {
            return Mono.just(genericSuccess());
        }

        return accountReader
                .findPendingByEmail(command.email())
                .flatMap(
                        account ->
                                throttle.acquire(account.publicUserId())
                                        .flatMap(
                                                acquired ->
                                                        acquired
                                                                ? publish(account)
                                                                : Mono.just(genericSuccess())))
                .switchIfEmpty(Mono.fromSupplier(this::genericSuccess));
    }

    private Mono<Result<ResendEmailVerificationResult>> publish(EmailVerificationAccount account) {
        String token = tokenService.createToken(account.publicUserId(), account.username());
        return eventPublisher
                .publishEvent(
                        new EmailVerificationResendRequested(
                                account.email(), account.username(), token))
                .thenReturn(genericSuccess());
    }

    private Result<ResendEmailVerificationResult> genericSuccess() {
        return Result.success(new ResendEmailVerificationResult());
    }
}
