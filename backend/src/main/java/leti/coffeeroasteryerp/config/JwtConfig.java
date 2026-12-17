package leti.coffeeroasteryerp.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import leti.coffeeroasteryerp.storage.user.UserStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    @Bean
    // Здесь генерируется ключ SecretKey
    // Base64.getDecoder().decode(secret) - массив байтов, из которых генерируется ключ
    // HmacSHA256 - алгоритм, по которому ставится и проверяется подпись
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") final String secret) {
        return new SecretKeySpec(Base64.getDecoder().decode(secret), "HmacSHA256");
    }

    @Bean
    // Выпускает токены
    // На вход принимается ключ
    // С помощью библиотеки Nimbus подписывается токен
    public JwtEncoder jwtEncoder(final SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    // Проверяет токены
    public JwtDecoder jwtDecoder(final SecretKey key, final UserStorage userStorage) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        var invalidAccess = OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN));
        OAuth2TokenValidator<Jwt> currentAccess = jwt -> {
            final long userId;
            try {
                userId = Long.parseLong(jwt.getSubject());
            } catch (NumberFormatException exception) {
                return invalidAccess;
            }
            return userStorage.matchesActiveAccess(
                    userId, jwt.getClaimAsString("role"), jwt.getClaimAsBoolean("pwd_change")
            ) ? OAuth2TokenValidatorResult.success() : invalidAccess;
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), currentAccess));
        return decoder;
    }
}
