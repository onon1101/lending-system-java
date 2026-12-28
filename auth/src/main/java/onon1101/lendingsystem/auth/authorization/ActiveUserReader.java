package onon1101.lendingsystem.auth.authorization;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface ActiveUserReader {
    Mono<Boolean> isActive(long userId);
}
