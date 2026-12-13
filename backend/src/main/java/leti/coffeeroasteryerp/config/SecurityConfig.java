package leti.coffeeroasteryerp.config;

import leti.coffeeroasteryerp.enums.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

import java.util.Arrays;
import java.util.List;

@Configuration
public class SecurityConfig {

    private static final String[] ALL_ROLES = Arrays.stream(Role.values())
            .map(Role::name)
            .toArray(String[]::new);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            final HttpSecurity http,
            final JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        var paths = PathPatternRequestMatcher.withDefaults();

        var csrfRoutes = new OrRequestMatcher(
                paths.matcher(HttpMethod.POST, "/api/auth/login"),
                paths.matcher(HttpMethod.POST, "/api/auth/refresh"),
                paths.matcher(HttpMethod.POST, "/api/auth/logout")
        );

        return http
                .csrf(csrf -> csrf
                        .spa()
                        .requireCsrfProtectionMatcher(csrfRoutes))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(csrfRoutes).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/me/password").authenticated()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/catalogs")
                        .hasAnyRole("PRODUCTION_MANAGER", "DIRECTOR", "PROCUREMENT_MANAGER")
                        .requestMatchers("/api/catalogs/items/**").hasAnyRole("PRODUCTION_MANAGER", "DIRECTOR")
                        .requestMatchers("/api/catalogs/counterparties/**").hasRole("DIRECTOR")
                        .requestMatchers("/api/catalogs/roast-degrees/**", "/api/catalogs/packaging-specifications/**",
                                "/api/production/**").hasRole("PRODUCTION_MANAGER")
                        .requestMatchers("/api/catalogs/purchase-prices", "/api/catalogs/sales-prices")
                        .hasRole("PROCUREMENT_MANAGER")
                        .requestMatchers("/api/catalogs/**").denyAll()
                        .requestMatchers("/api/reports/**").hasRole("DIRECTOR")
                        .requestMatchers("/api/procurement/**").hasRole("PROCUREMENT_MANAGER")
                        .requestMatchers("/api/warehouse/**").hasRole("STOREKEEPER")
                        .requestMatchers("/api/sales/**").hasRole("SALES_MANAGER")
                        .anyRequest().hasAnyRole(ALL_ROLES))
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if (Boolean.TRUE.equals(jwt.getClaimAsBoolean("pwd_change"))) {
                return List.of();
            }

            return List.of(
                    new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("role"))
            );
        });

        return converter;
    }
}
