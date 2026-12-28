package onon1101.lendingsystem.auth.login;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("output")
public interface LoginUserReader {
    @org.springframework.modulith.NamedInterface("output")
    record User(long id, String username, String email) {}
    Mono<User> findActive(String username);
}
