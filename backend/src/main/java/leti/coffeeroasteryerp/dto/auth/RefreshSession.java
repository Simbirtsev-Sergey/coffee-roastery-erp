package leti.coffeeroasteryerp.dto.auth;

import java.time.Instant;

public record RefreshSession(
        Long id,
        Long userId,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant revokedAt
) {}