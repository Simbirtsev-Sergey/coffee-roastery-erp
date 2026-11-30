package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.user.ChangePasswordRequest;
import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.UnauthorizedException;
import leti.coffeeroasteryerp.mappers.UserMapper;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {
    private final UserStorage userStorage;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final TemporaryPasswordGenerator passwordGenerator;
    private final TemporaryPasswordNotifier passwordNotifier;

    @Autowired
    public UserService(final UserStorage userStorage,
                       final PasswordEncoder passwordEncoder,
                       final AuthService authService,
                       final TemporaryPasswordGenerator passwordGenerator,
                       final TemporaryPasswordNotifier passwordNotifier) {
        this.userStorage = userStorage;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.passwordGenerator = passwordGenerator;
        this.passwordNotifier = passwordNotifier;
    }

    public UserDto registerUsers(final NewUserRequest request) {
        String temporaryPassword = passwordGenerator.generate();

        User user = UserMapper.mapToUser(request);
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));

        User createdUser;
        try {
            createdUser = userStorage.create(user);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Пользователь с таким логином или email уже существует");
        }

        passwordNotifier.send(createdUser.getEmail(), createdUser.getLogin(), temporaryPassword);
        return UserMapper.mapToUserDto(createdUser);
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
