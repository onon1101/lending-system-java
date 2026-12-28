package onon1101.lendingsystem.configuration.integration;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import onon1101.lendingsystem.item.query.ItemOwnerReader;
import onon1101.lendingsystem.order.port.ParticipantNames;
import onon1101.lendingsystem.user.directory.UserDirectoryUseCase;
import onon1101.lendingsystem.user.directory.UserDirectoryUseCase.Profile;
import onon1101.lendingsystem.user.domain.UserId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

@Configuration(proxyBeanMethods = false)
public class ProfileIntegrationConfiguration {
    @Bean
    ItemOwnerReader itemOwners(UserDirectoryUseCase users) {
        return ids -> profiles(users, ids, p -> new ItemOwnerReader.Owner(p.username(), p.active()));
    }

    @Bean
    ParticipantNames participantNames(UserDirectoryUseCase users) {
        return ids -> profiles(users, ids, Profile::username);
    }

    private static <T> Mono<Map<Long, T>> profiles(UserDirectoryUseCase users, Collection<Long> ids,
                                                  Function<Profile, T> convert) {
        return users.profiles(ids.stream().distinct().map(UserId::of).toList())
                .map(profiles -> profiles.entrySet().stream().collect(Collectors.toMap(
                        e -> e.getKey().value(), e -> convert.apply(e.getValue()))));
    }
}
