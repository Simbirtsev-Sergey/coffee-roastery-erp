package leti.coffeeroasteryerp.controller;

import leti.coffeeroasteryerp.dto.auth.LoginResponse;
import leti.coffeeroasteryerp.service.AuthService.AuthSessionResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class AuthSessionResponse {
    static final String REFRESH_COOKIE = "refresh_token";

    private final boolean secureRefreshCookie;

    public AuthSessionResponse(
            @Value("${app.auth.refresh-cookie-secure}") final boolean secureRefreshCookie
    ) {
        this.secureRefreshCookie = secureRefreshCookie;
    }

    ResponseEntity<LoginResponse> withRefreshCookie(final AuthSessionResult result) {
        long remainingSeconds = Math.max(
                0L,
                Duration.between(Instant.now(), result.refreshToken().expiresAt()).getSeconds()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken().token(), remainingSeconds))
                .body(result.response());
    }

    ResponseEntity<Void> withoutRefreshCookie() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", 0))
                .build();
    }

    private String refreshCookie(final String value, final long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureRefreshCookie)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAgeSeconds)
                .build()
                .toString();
    }
}
