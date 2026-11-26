package onon1101.lendingsystem.infrastructure.security.token;

import java.time.Instant;

public record TokenPayload(String publicUserId, Instant issuedAt) {}
