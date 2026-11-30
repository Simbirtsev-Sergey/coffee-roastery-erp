package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.auth.CurrentUserDto;
import leti.coffeeroasteryerp.dto.auth.LoginRequest;
import leti.coffeeroasteryerp.dto.auth.LoginResponse;
import leti.coffeeroasteryerp.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import static leti.coffeeroasteryerp.controller.AuthSessionResponse.REFRESH_COOKIE;

@RestController
@RequestMapping("api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSessionResponse authSessionResponse;

    public AuthController(
            final AuthService authService,
            final AuthSessionResponse authSessionResponse
    ) {
        this.authService = authService;
        this.authSessionResponse = authSessionResponse;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody final LoginRequest request) {
        return authSessionResponse.withRefreshCookie(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) final String token
    ) {
        return authSessionResponse.withRefreshCookie(authService.refresh(token));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) final String token
    ) {
        authService.logout(token);

        return authSessionResponse.withoutRefreshCookie();
    }

    @GetMapping("/me")
    public CurrentUserDto me(@AuthenticationPrincipal final Jwt jwt) {
        return authService.getCurrentUser(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(final CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }
}
