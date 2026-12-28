package onon1101.lendingsystem.configuration.integration;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserReader;
import onon1101.lendingsystem.auth.authorization.ActiveUserReader;
import onon1101.lendingsystem.auth.emailVerificationConfirm.ValidateEmailWriter;
import onon1101.lendingsystem.auth.emailVerificationResend.EmailVerificationAccount;
import onon1101.lendingsystem.auth.emailVerificationResend.EmailVerificationAccountReader;
import onon1101.lendingsystem.auth.forgotPassword.ForgotPasswordAccount;
import onon1101.lendingsystem.auth.forgotPassword.ForgotPasswordAccountReader;
import onon1101.lendingsystem.auth.login.LoginUserReader;
import onon1101.lendingsystem.auth.registration.ProvisionMemberUseCase;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.user.directory.UserDirectoryUseCase;
import onon1101.lendingsystem.user.domain.UserId;
import onon1101.lendingsystem.user.register.MemberProvisioner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AccountIntegrationConfiguration {
    @Bean
    MemberProvisioner memberProvisioner(ProvisionMemberUseCase auth) {
        return (id, username, hash) -> auth.provision(id.value(), username, hash);
    }

    @Bean
    LoginUserReader loginUsers(UserDirectoryUseCase users) {
        return username -> users.activeByUsername(username)
                .map(u -> new LoginUserReader.User(u.id().value(), u.username(), u.email()));
    }

    @Bean
    ActiveUserReader activeUsers(UserDirectoryUseCase users) {
        return id -> users.byId(UserId.of(id)).map(u -> "active".equals(u.status())).defaultIfEmpty(false);
    }

    @Bean
    CurrentUserReader currentUsers(UserDirectoryUseCase users, ExternalIdCodec ids) {
        return id -> users.byId(UserId.of(id)).map(u -> new CurrentUserContext(id,
                ids.encode(Resource.USER, id), u.username(), u.email(), u.status()));
    }

    @Bean
    ForgotPasswordAccountReader passwordAccounts(UserDirectoryUseCase users, ExternalIdCodec ids) {
        return email -> users.activeByEmail(email, true).map(u -> new ForgotPasswordAccount(
                ids.encode(Resource.USER, u.id().value()), u.username()));
    }

    @Bean
    EmailVerificationAccountReader pendingEmails(UserDirectoryUseCase users, ExternalIdCodec ids) {
        return email -> users.activeByEmail(email, false).map(u -> new EmailVerificationAccount(
                ids.encode(Resource.USER, u.id().value()), u.username(), u.email()));
    }

    @Bean
    ValidateEmailWriter emailVerification(UserDirectoryUseCase users, ExternalIdCodec ids) {
        return id -> users.verifyEmail(UserId.of(ids.decode(Resource.USER, id)));
    }
}
