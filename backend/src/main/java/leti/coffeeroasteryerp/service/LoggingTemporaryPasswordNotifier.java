package leti.coffeeroasteryerp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LoggingTemporaryPasswordNotifier implements TemporaryPasswordNotifier {

    @Override
    public void send(final String email, final String login, final String temporaryPassword) {
        log.info("""
                Тестовое письмо о создании учётной записи
                Получатель: {}
                Логин: {}
                Временный пароль: {}
                При первом входе смените пароль.
                """, email, login, temporaryPassword);
    }
}
