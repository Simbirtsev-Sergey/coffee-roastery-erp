package leti.coffeeroasteryerp.storage.refresh;

import leti.coffeeroasteryerp.model.RefreshSession;

import java.time.Instant;
import java.util.Optional;

public interface RefreshSessionStorage {

    void create(long userId, String tokenHash, Instant expiresAt);

    Optional<RefreshSession> findByTokenHash(String tokenHash);

    boolean rotateToken(String oldTokenHash, String newTokenHash);

    void revokeByTokenHash(String tokenHash);

    void revokeAllByUserId(long userId);
}
