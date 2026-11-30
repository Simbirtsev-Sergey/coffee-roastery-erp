package leti.coffeeroasteryerp.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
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
    public JwtDecoder jwtDecoder(final SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}