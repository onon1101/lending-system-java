package onon1101.lendingsystem.user.directory;

import java.util.Collection;
import java.util.Map;
import onon1101.lendingsystem.user.domain.UserId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface UserDirectoryUseCase {
    record Account(UserId id, String username, String email, String status) {}
    record Profile(String username, boolean active) {}

    Mono<Account> byId(UserId id);
    Mono<Account> activeByUsername(String username);
    Mono<Account> activeByEmail(String email, boolean verified);
    Mono<Map<UserId, Profile>> profiles(Collection<UserId> ids);
    Mono<Boolean> verifyEmail(UserId id);
}
