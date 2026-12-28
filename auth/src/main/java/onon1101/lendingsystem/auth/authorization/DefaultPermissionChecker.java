package onon1101.lendingsystem.auth.authorization;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class DefaultPermissionChecker implements PermissionChecker {

    private final CurrentUserProvider currentUserProvider;
    private final PermissionReader permissionReader;

    public DefaultPermissionChecker(
            CurrentUserProvider currentUserProvider, PermissionReader permissionReader) {
        this.currentUserProvider = currentUserProvider;
        this.permissionReader = permissionReader;
    }

    @Override
    public Mono<CurrentUserContext> require(String permission) {
        return Mono.defer(
                () -> {
                    if (permission == null || permission.isBlank()) {
                        return Mono.error(
                                new IllegalArgumentException("Permission must not be blank."));
                    }

                    return currentUserProvider
                            .getCurrentUser()
                            .flatMap(
                                    user ->
                                            permissionReader
                                                    .hasPermission(user.privateUserId(), permission)
                                                    .flatMap(
                                                            allowed ->
                                                                    allowed
                                                                            ? Mono.just(user)
                                                                            : Mono.error(
                                                                                    new AccessDeniedException(
                                                                                            "Required permission is missing."))));
                });
    }
}
