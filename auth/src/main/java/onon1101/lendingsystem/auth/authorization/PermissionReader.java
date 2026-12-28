package onon1101.lendingsystem.auth.authorization;

import reactor.core.publisher.Mono;

public interface PermissionReader {
    Mono<Boolean> hasPermission(long userId, String permission);
}
