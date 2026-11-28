package onon1101.lendingsystem.application.authorization;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import reactor.core.publisher.Mono;

public interface PermissionChecker {

    Mono<CurrentUserContext> require(String permission);
}
