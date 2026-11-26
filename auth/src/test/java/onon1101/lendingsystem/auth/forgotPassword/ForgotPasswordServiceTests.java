package onon1101.lendingsystem.auth.forgotPassword;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import onon1101.lendingsystem.auth.commons.PasswordTokenService;
import onon1101.lendingsystem.auth.forgotPassword.email.PasswordResetEmailRequested;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.reactive.TransactionalEventPublisher;
import reactor.core.publisher.Mono;

class ForgotPasswordServiceTests {

    private final ForgotPasswordAccountReader accountReader =
            mock(ForgotPasswordAccountReader.class);
    private final PasswordTokenService tokenService = mock(PasswordTokenService.class);
    private final TransactionalEventPublisher eventPublisher =
            mock(TransactionalEventPublisher.class);
    private final ForgotPasswordService service =
            new ForgotPasswordService(accountReader, tokenService, eventPublisher);

    @Test
    void publishesPasswordResetEmailEventForExistingAccount() {
        String publicUserId = UUID.randomUUID().toString();
        when(accountReader.findByEmail("user@example.com"))
                .thenReturn(Mono.just(new ForgotPasswordAccount(publicUserId, "test-user")));
        when(tokenService.createToken(publicUserId, "test-user")).thenReturn("reset-token");
        when(eventPublisher.publishEvent(any(PasswordResetEmailRequested.class)))
                .thenReturn(Mono.empty());

        service.handle(new ForgotPasswordCommand(" User@Example.com ")).block();

        verify(eventPublisher)
                .publishEvent(
                        new PasswordResetEmailRequested(
                                "user@example.com", "test-user", "reset-token"));
    }

    @Test
    void doesNotPublishEventWhenAccountDoesNotExist() {
        when(accountReader.findByEmail("missing@example.com")).thenReturn(Mono.empty());

        service.handle(new ForgotPasswordCommand("missing@example.com")).block();

        verify(eventPublisher, never()).publishEvent(any());
    }
}
