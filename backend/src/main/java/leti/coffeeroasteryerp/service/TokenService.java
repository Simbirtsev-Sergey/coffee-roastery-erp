package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class TokenService {
    private final JwtEncoder jwtEncoder;
    private final Duration accessTtl;

    public TokenService(final JwtEncoder jwtEncoder,
                        @Value("${app.jwt.access-ttl}") final Duration accessTtl) {
        this.jwtEncoder = jwtEncoder;
        this.accessTtl = accessTtl;
    }

    public String createAccessToken(final User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("coffee-roastery-erp")                              // где выпустили токен
                .subject(user.getId().toString())                           // о ком токен
                .issuedAt(now)                                              // когда выпущен токен
                .expiresAt(now.plus(accessTtl))                             // до какого момента действителен
                .claim("login", user.getLogin())                      // данные
                .claim("role", user.getRole().name())
                .claim("pwd_change", user.getMustChangePassword())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();      // заголовок
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(); // подпись
    }

}
