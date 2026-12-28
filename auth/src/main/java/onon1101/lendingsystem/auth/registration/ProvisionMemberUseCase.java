package onon1101.lendingsystem.auth.registration;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("input")
public interface ProvisionMemberUseCase {
    Mono<Void> provision(long userId, String username, String passwordHash);
}
