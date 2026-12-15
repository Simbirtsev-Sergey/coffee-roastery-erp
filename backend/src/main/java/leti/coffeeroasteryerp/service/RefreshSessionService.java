package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.model.RefreshSession;
import leti.coffeeroasteryerp.storage.refresh.RefreshSessionStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Slf4j
@Service
public class RefreshSessionService {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final RefreshSessionStorage storage;
    private final Duration refreshTtl;

    public RefreshSessionService(
            final RefreshSessionStorage storage,
            @Value("${app.jwt.refresh-ttl:7d}") final Duration refreshTtl
    ) {
        this.storage = storage;
        this.refreshTtl = refreshTtl;
    }

    public IssuedRefreshToken create(final long userId) {
        String token = generateToken();
        Instant expiresAt = Instant.now().plus(refreshTtl);

        storage.create(userId, sha256(token), expiresAt);
        return new IssuedRefreshToken(token, expiresAt);
    }

    public Optional<RefreshSession> findActiveByToken(final String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        Instant now = Instant.now();
        return storage.findByTokenHash(sha256(token))
                .filter(session -> session.revokedAt() == null)
                .filter(session -> session.expiresAt().isAfter(now));
    }

    public Optional<IssuedRefreshToken> rotate(final RefreshSession session) {
        String newToken = generateToken();

        if (!storage.rotateToken(session.tokenHash(), sha256(newToken))) {
            log.debug("Обновление сеанса пользователя №{} отклонено: сеанс уже изменён или отозван", session.userId());
            return Optional.empty();
        }

        return Optional.of(new IssuedRefreshToken(newToken, session.expiresAt()));
    }

    public void revoke(final String token) {
        if (token != null && !token.isBlank()) {
            storage.revokeByTokenHash(sha256(token));
        }
    }

    public void revokeAllByUserId(final long userId) {
        storage.revokeAllByUserId(userId);
        log.debug("Отозваны все сеансы пользователя №{}", userId);
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(final String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }

    public record IssuedRefreshToken(String token, Instant expiresAt) {

        @Override
        public String toString() {
            return "IssuedRefreshToken[expiresAt=" + expiresAt + "]";
        }
    }
}
