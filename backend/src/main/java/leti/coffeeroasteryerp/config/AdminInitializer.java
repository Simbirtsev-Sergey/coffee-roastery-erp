package leti.coffeeroasteryerp.config;

import leti.coffeeroasteryerp.enums.Role;
import leti.coffeeroasteryerp.model.User;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;

@Component
@Slf4j
public class AdminInitializer implements ApplicationRunner {
    private final UserStorage userStorage;
    private final PasswordEncoder passwordEncoder;
    private final String login;
    private final String fullName;
    private final String email;
    private final String password;

    public AdminInitializer(final UserStorage userStorage,
                            final PasswordEncoder passwordEncoder,
                            @Value("${app.admin.login}") final String login,
                            @Value("${app.admin.full-name}") final String fullName,
                            @Value("${app.admin.email}") final String email,
                            @Value("${app.admin.password}") final String password) {
        this.userStorage = userStorage;
        this.passwordEncoder = passwordEncoder;
        this.login = login;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(final ApplicationArguments args) {
        if (userStorage.existsByRole(Role.ADMIN)) {
            return;
        }
        if (password.isBlank()) {
            log.warn("Администратор не создан: не задана переменная окружения ADMIN_PASSWORD");
            return;
        }
        User admin = new User();
        admin.setLogin(login);
        admin.setFullName(fullName);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setMustChangePassword(false);
        admin.setEnabled(true);
        admin.setCreatedAt(Timestamp.from(Instant.now()));
        userStorage.create(admin);
        log.info("Создан первый администратор: {}", login);
    }
}
