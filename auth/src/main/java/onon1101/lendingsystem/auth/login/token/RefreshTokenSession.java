package onon1101.lendingsystem.auth.login.token;

import java.time.Instant;

public record RefreshTokenSession(
        long privateUserId, String publicUserId, String username, Instant issuedAt) {}
