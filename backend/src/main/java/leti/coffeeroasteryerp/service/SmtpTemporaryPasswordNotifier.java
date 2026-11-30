package leti.coffeeroasteryerp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class SmtpTemporaryPasswordNotifier implements TemporaryPasswordNotifier {

    private final JavaMailSender mailSender;
    private final String from;
    private final String loginUrl;

    public SmtpTemporaryPasswordNotifier(
            final JavaMailSender mailSender,
            @Value("${app.mail.from}") final String from,
            @Value("${app.mail.login-url}") final String loginUrl
    ) {
        this.mailSender = mailSender;
        this.from = from;
        this.loginUrl = loginUrl;
    }

    @Override
    public void send(final String email, final String login, final String temporaryPassword) {
        mailSender.send(mimeMessage -> {
            MimeMessageHelper message = new MimeMessageHelper(
                    mimeMessage, StandardCharsets.UTF_8.name());

            message.setFrom(from);
            message.setTo(email);
            message.setSubject("Доступ к Coffee Roastery ERP");
            message.setText("""
                    Здравствуйте!

                    Вам выдан временный пароль для входа в Coffee Roastery ERP.

                    Вход в систему: %s
                    Логин: %s
                    Временный пароль: %s

                    При первом входе система попросит сменить пароль.
                    """.formatted(loginUrl, login, temporaryPassword));
        });
    }
}
