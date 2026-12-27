package onon1101.lendingsystem.user.lookup;

import onon1101.lendingsystem.user.domain.UserId;

import java.util.Objects;

public record LookupUserResult(
        UserId userId,
        String username
) {

    public LookupUserResult {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(username);
    }
}
