package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.auth.CurrentUserDto;
import leti.coffeeroasteryerp.dto.auth.LoginRequest;
import leti.coffeeroasteryerp.dto.auth.LoginResponse;
import leti.coffeeroasteryerp.exception.UnauthorizedException;
import leti.coffeeroasteryerp.mappers.UserMapper;
import leti.coffeeroasteryerp.model.RefreshSession;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuthService {
    private final UserStorage userStorage;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final RefreshSessionService refreshSessionService;

    public AuthService(final UserStorage userStorage, final PasswordEncoder passwordEncoder,
                       final TokenService tokenService, final RefreshSessionService refreshSession) {
        this.userStorage = userStorage;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.refreshSessionService = refreshSession;
    }

    @Transactional
    public AuthSessionResult login(final LoginRequest request) {
        User user = userStorage.findByLogin(request.getLogin())
                .flatMap(candidate -> userStorage.findByIdForUpdate(candidate.getId()))
                .filter(candidate -> Boolean.TRUE.equals(candidate.getEnabled()))
                .filter(candidate ->
                        passwordEncoder.matches(request.getPassword(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Неверный логин или пароль"));

        AuthSessionResult session = startSession(user);
        log.info("Пользователь №{} вошёл в систему", user.getId());
        return session;
    }

    @Transactional
    public AuthSessionResult refresh(final String refreshToken) {
        RefreshSession session = refreshSessionService.findActiveByToken(refreshToken)
                .orElseThrow(() -> new UnauthorizedException("Сеанс завершён, войдите снова"));

        // Сначала блокируем пользователя, как при смене пароля, затем меняем сессию.
        User user = userStorage.findByIdForUpdate(session.userId())
                .filter(candidate -> Boolean.TRUE.equals(candidate.getEnabled()))
                .orElseThrow(() -> new UnauthorizedException("Сеанс завершён, войдите снова"));

        LoginResponse response = createLoginResponse(user);
        RefreshSessionService.IssuedRefreshToken rotated =
                refreshSessionService.rotate(session)
                        .orElseThrow(() -> new UnauthorizedException("Сеанс завершён, войдите снова"));

        log.debug("Сеанс пользователя №{} обновлён", user.getId());
        return new AuthSessionResult(response, rotated);
    }

    public void logout(final String refreshToken) {
        refreshSessionService.revoke(refreshToken);
        log.debug("Обработан запрос на выход из системы");
    }

    AuthSessionResult replaceSessionsAfterPasswordChange(final User user) {
        refreshSessionService.revokeAllByUserId(user.getId());
        return startSession(user);
    }

    private AuthSessionResult startSession(final User user) {
        LoginResponse response = createLoginResponse(user);
        return new AuthSessionResult(response, refreshSessionService.create(user.getId()));
    }

    private LoginResponse createLoginResponse(final User user) {
        return new LoginResponse(
                tokenService.createAccessToken(user),
                user.getMustChangePassword()
        );
    }

    public CurrentUserDto getCurrentUser(final Long id) {
        User user = userStorage.findById(id)
                .orElseThrow(() -> new UnauthorizedException("Пользователь не найден"));
        return UserMapper.mapToCurrentUserDto(user);
    }

    public record AuthSessionResult(
            LoginResponse response,
            RefreshSessionService.IssuedRefreshToken refreshToken
    ) {}
}
