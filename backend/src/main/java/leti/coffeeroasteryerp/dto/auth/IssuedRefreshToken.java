package leti.coffeeroasteryerp.dto.auth;

import java.time.Instant;

public record IssuedRefreshToken(String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "IssuedRefreshToken[expiresAt=" + expiresAt + "]";
    }
}
