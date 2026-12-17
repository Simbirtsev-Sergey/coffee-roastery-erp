package leti.coffeeroasteryerp.storage.refresh;

import leti.coffeeroasteryerp.dto.auth.RefreshSession;

import java.time.Instant;
import java.util.Optional;

public interface RefreshSessionStorage {

    void create(Long userId, String tokenHash, Instant expiresAt);

    Optional<RefreshSession> findByTokenHash(String tokenHash);

    boolean rotateToken(String oldTokenHash, String newTokenHash);

    void revokeByTokenHash(String tokenHash);

    void revokeAllByUserId(Long userId);
}
