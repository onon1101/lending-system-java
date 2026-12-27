package onon1101.lendingsystem.user.lookup;

import onon1101.lendingsystem.user.domain.UserId;

import java.util.Objects;

public record LookupUserQuery(
        UserId userId
) {

    public LookupUserQuery {
        Objects.requireNonNull(userId);
    }
}
