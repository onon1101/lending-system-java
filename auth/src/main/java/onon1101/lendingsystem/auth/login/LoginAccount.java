package onon1101.lendingsystem.auth.login;

import java.time.Instant;

public record LoginAccount(
        long privateUserId,
        String publicUserId,
        String username,
        String passwordHash,
        String email,
        Long passwordId,
        Instant lockedUntil) {}
