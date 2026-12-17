package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.auth.AuthSessionResult;
import leti.coffeeroasteryerp.dto.user.ChangePasswordRequest;
import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UpdateUserRequest;
import leti.coffeeroasteryerp.dto.user.UserCredentialsResponse;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.exception.UnauthorizedException;
import leti.coffeeroasteryerp.mappers.UserMapper;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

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
    private final String firstAdminLogin;

    @Autowired
    public UserService(final UserStorage userStorage,
                       final PasswordEncoder passwordEncoder,
                       final AuthService authService,
                       final TemporaryPasswordGenerator passwordGenerator,
                       final TemporaryPasswordNotifier passwordNotifier,
                       final RefreshSessionService refreshSessionService,
                       final PlatformTransactionManager transactionManager,
                       @Value("${app.admin.login}") final String firstAdminLogin) {
        this.userStorage = userStorage;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.passwordGenerator = passwordGenerator;
        this.passwordNotifier = passwordNotifier;
        this.refreshSessionService = refreshSessionService;
        this.firstAdminLogin = firstAdminLogin;
        this.passwordResetTransaction = new TransactionTemplate(transactionManager);
        this.passwordResetTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public UserCredentialsResponse registerUsers(final NewUserRequest request) {
        String temporaryPassword = passwordGenerator.generate();

        final User user = UserMapper.mapToUser(request);
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));

        final User createdUser;
        try {
            createdUser = userStorage.create(user);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Пользователь с таким логином или email уже существует");
        }

        log.info("Создан пользователь №{}, назначена роль {}", createdUser.getId(), createdUser.getRole());
        return notifyUser(createdUser, temporaryPassword);
    }

    public UserCredentialsResponse resetPassword(final Long userId) {
        String temporaryPassword = passwordGenerator.generate();
        String passwordHash = passwordEncoder.encode(temporaryPassword);

        User updatedUser = Objects.requireNonNull(passwordResetTransaction.execute(status -> {
            userStorage.lockAdminAccessChanges();
            User user = userStorage.findByIdForUpdate(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Пользователь не найден"));

            ensureAdminAccessRetained(user);
            userStorage.setTemporaryPassword(userId, passwordHash);
            refreshSessionService.revokeAllByUserId(userId);
            user.setMustChangePassword(true);

            return user;
        }));

        log.info("Для пользователя №{} установлен временный пароль, прежние сеансы отозваны", userId);
        return notifyUser(updatedUser, temporaryPassword);
    }

    private UserCredentialsResponse notifyUser(final User user, final String temporaryPassword) {
        boolean emailSent;
        try {
            passwordNotifier.send(user.getEmail(), user.getLogin(), temporaryPassword);
            emailSent = true;
        } catch (MailException exception) {
            log.warn("Не удалось отправить письмо с временным паролем пользователю №{}: {}",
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
    public AuthSessionResult changePassword(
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

        AuthSessionResult session = authService.replaceSessionsAfterPasswordChange(user);
        log.info("Пользователь №{} изменил пароль, прежние сеансы заменены новым", userId);
        return session;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateUser(final Long userId, final UpdateUserRequest request) {
        userStorage.lockAdminAccessChanges();
        User user = requireUserForUpdate(userId);
        if (request.role() != Role.ADMIN) {
            ensureAdminAccessRetained(user);
        }

        try {
            userStorage.updateUser(userId, request.fullName().strip(), request.email(), request.role());
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Пользователь с таким email уже существует");
        }
        log.info("Изменены данные пользователя №{}, назначена роль {}", userId, request.role());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteUser(final Long userId, final Long currentUserId) {
        userStorage.lockAdminAccessChanges();
        User user = requireUserForUpdate(userId);
        if (firstAdminLogin.equals(user.getLogin()) && !userId.equals(currentUserId)) {
            throw new ConflictException("Учётную запись первого администратора может удалить только её владелец");
        }

        ensureAdminAccessRetained(user);
        userStorage.deleteUser(userId);
        log.info("Удалён пользователь №{}, операцию выполнил пользователь №{}", userId, currentUserId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateUserStatus(final Long userId, final boolean enabled) {
        if (!enabled) {
            userStorage.lockAdminAccessChanges();
            userStorage.findByIdForUpdate(userId).ifPresent(this::ensureAdminAccessRetained);
        }

        if (userStorage.updateUserStatus(userId, enabled) == 0) {
            throw new NotFoundException("Пользователь с ID " + userId + " не найден");
        }

        if (!enabled) {
            refreshSessionService.revokeAllByUserId(userId);
        }
        log.info("Пользователь №{} {}", userId, enabled ? "разблокирован" : "заблокирован");
    }

    private User requireUserForUpdate(final Long userId) {
        return userStorage.findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));
    }

    private void ensureAdminAccessRetained(final User user) {
        if (user.getRole() == Role.ADMIN
                && user.getEnabled()
                && !user.getMustChangePassword()
                && !userStorage.existsOtherAdminWithAccess(user.getId())) {
            throw new ConflictException("В системе должен остаться хотя бы один администратор с доступом");
        }
    }
}
