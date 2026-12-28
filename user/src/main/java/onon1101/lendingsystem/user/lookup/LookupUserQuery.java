package onon1101.lendingsystem.user.lookup;

import onon1101.lendingsystem.user.domain.UserId;

import java.util.Objects;

@org.springframework.modulith.NamedInterface("contracts")
public record LookupUserQuery(
        UserId userId
) {

    public LookupUserQuery {
        Objects.requireNonNull(userId);
    }
}
