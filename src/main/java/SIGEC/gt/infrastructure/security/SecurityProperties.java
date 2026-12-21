package SIGEC.gt.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@ConfigurationProperties("sigec.security")
public record SecurityProperties(Jwt jwt, Map<String, BootstrapUser> users) {
    public SecurityProperties {
        if (jwt == null) {
            throw new IllegalStateException("Falta la configuración sigec.security.jwt");
        }
        users = users == null ? Map.of() : Map.copyOf(users);
    }

    public record Jwt(String secret, String issuer, Duration ttl) {
        public Jwt {
            if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
                throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes (256 bits) para HS256");
            }
            if (issuer == null || issuer.isBlank()) {
                throw new IllegalStateException("JWT_ISSUER no puede estar vacío");
            }
            if (ttl == null || ttl.isNegative() || ttl.isZero()) {
                ttl = Duration.ofMinutes(15);
            }
        }
    }

    public record BootstrapUser(String username, String password, String role) {
        boolean configured() {
            return username != null && !username.isBlank() && password != null && !password.isBlank();
        }
    }
}
