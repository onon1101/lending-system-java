package onon1101.lendingsystem.user.register;

import onon1101.lendingsystem.user.domain.UserId;
import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface MemberProvisioner {
    Mono<Void> provision(UserId userId, String username, String passwordHash);
}
