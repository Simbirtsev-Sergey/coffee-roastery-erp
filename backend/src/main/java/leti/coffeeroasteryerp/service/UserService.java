package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.user.ChangePasswordRequest;
import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UserCredentialsResponse;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.UnauthorizedException;
import leti.coffeeroasteryerp.mappers.UserMapper;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.List;

@Slf4j
@Service
public class UserService {
    private final UserStorage userStorage;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final TemporaryPasswordGenerator passwordGenerator;
    private final TemporaryPasswordNotifier passwordNotifier;
    private final RefreshSessionService refreshSessionService;
    private final TransactionTemplate passwordResetTransaction;

    @Autowired
    public UserService(final UserStorage userStorage,
                       final PasswordEncoder passwordEncoder,
                       final AuthService authService,
                       final TemporaryPasswordGenerator passwordGenerator,
                       final TemporaryPasswordNotifier passwordNotifier,
                       final RefreshSessionService refreshSessionService,
                       final PlatformTransactionManager transactionManager) {
        this.userStorage = userStorage;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.passwordGenerator = passwordGenerator;
        this.passwordNotifier = passwordNotifier;
        this.refreshSessionService = refreshSessionService;
        this.passwordResetTransaction = new TransactionTemplate(transactionManager);
    }

    public UserCredentialsResponse registerUsers(final NewUserRequest request) {
        String temporaryPassword = passwordGenerator.generate();

        User user = UserMapper.mapToUser(request);
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));

        User createdUser;
        try {
            createdUser = userStorage.create(user);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Пользователь с таким логином или email уже существует");
        }

        return notifyUser(createdUser, temporaryPassword);
    }

    public UserCredentialsResponse resetPassword(final Long userId) {
        String temporaryPassword = passwordGenerator.generate();
        String passwordHash = passwordEncoder.encode(temporaryPassword);

        User updatedUser = Objects.requireNonNull(passwordResetTransaction.execute(status -> {
            User user = userStorage.findByIdForUpdate(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Пользователь не найден"));

            userStorage.setTemporaryPassword(userId, passwordHash);
            refreshSessionService.revokeAllByUserId(userId);
            user.setMustChangePassword(true);

            return user;
        }));

        return notifyUser(updatedUser, temporaryPassword);
    }

    private UserCredentialsResponse notifyUser(final User user, final String temporaryPassword) {
        boolean emailSent;
        try {
            passwordNotifier.send(user.getEmail(), user.getLogin(), temporaryPassword);
            emailSent = true;
        } catch (MailException exception) {
            log.warn("Ошибка отправки письма для userId={}: {}",
                    user.getId(), exception.getClass().getSimpleName());
            emailSent = false;
        }

        return new UserCredentialsResponse(UserMapper.mapToUserDto(user), emailSent);
    }

    public List<UserDto> getUsers() {
        return userStorage.findAll().stream()
                .map(UserMapper::mapToUserDto)
                .toList();
    }

    @Transactional
    public AuthService.AuthSessionResult changePassword(
            final Long userId,
            final ChangePasswordRequest request
    ) throws BadRequestException {
        User user = userStorage.findByIdForUpdate(userId)
                .filter(candidate -> Boolean.TRUE.equals(candidate.getEnabled()))
                .orElseThrow(() -> new UnauthorizedException("Сеанс завершён, войдите снова"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Текущий пароль указан неверно");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Новый пароль должен отличаться от текущего");
        }

        String newHash = passwordEncoder.encode(request.getNewPassword());
        userStorage.updatePassword(userId, newHash);

        user.setPasswordHash(newHash);
        user.setMustChangePassword(false);

        return authService.replaceSessionsAfterPasswordChange(user);
    }
}
