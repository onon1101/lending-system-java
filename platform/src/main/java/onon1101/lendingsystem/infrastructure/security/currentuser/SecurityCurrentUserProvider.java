package onon1101.lendingsystem.infrastructure.security.currentuser;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import onon1101.lendingsystem.application.currentuser.CurrentUserReader;
import onon1101.lendingsystem.application.currentuser.UserCache;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class SecurityCurrentUserProvider implements CurrentUserProvider {

    private final ExternalIdCodec externalIds;

    private final UserCache userCache;
    private final CurrentUserReader userReader;

    public SecurityCurrentUserProvider(
            UserCache userCache, CurrentUserReader userReader, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.userCache = userCache;
        this.userReader = userReader;
    }

    @Override
    public Mono<CurrentUserContext> getCurrentUser() {
        return ReactiveSecurityContextHolder.getContext()
                .map(context -> context.getAuthentication())
                .switchIfEmpty(
                        Mono.error(
                                new AuthenticationCredentialsNotFoundException(
                                        "Authenticated JWT is required")))
                .flatMap(this::resolveUser)
                .filter(CurrentUserContext::active)
                .switchIfEmpty(Mono.error(new AccessDeniedException("User account is not active")));
    }

    private Mono<CurrentUserContext> resolveUser(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return Mono.error(
                    new AuthenticationCredentialsNotFoundException(
                            "Authenticated JWT is required"));
        }

        long privateUserId = requirePrivateUserId(jwtAuthentication.getToken());
        return userCache.find(privateUserId).switchIfEmpty(loadFromDatabase(privateUserId));
    }

    private long requirePrivateUserId(Jwt jwt) {
        try {
            return externalIds.decode(Resource.USER, jwt.getSubject());
        } catch (IllegalArgumentException exception) {
            throw new BadCredentialsException(
                    "Access token contains an invalid subject", exception);
        }
    }

    private Mono<CurrentUserContext> loadFromDatabase(long privateUserId) {
        return userReader
                .findByPrivateId(privateUserId)
                .switchIfEmpty(
                        Mono.error(new BadCredentialsException("Token user no longer exists")))
                .flatMap(user -> userCache.save(user).thenReturn(user));
    }
}
