package leti.coffeeroasteryerp.dto.auth;

public record AuthSessionResult(
        LoginResponse response,
        IssuedRefreshToken refreshToken
) {}
