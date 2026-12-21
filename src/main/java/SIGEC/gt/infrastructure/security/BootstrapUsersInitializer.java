package SIGEC.gt.infrastructure.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Crea o actualiza los usuarios definidos por variables de entorno. Así ninguna credencial
 * (ni siquiera su hash) vive en el repositorio. La contraseña se guarda con BCrypt.
 */
public class BootstrapUsersInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapUsersInitializer.class);

    private final SecurityProperties properties;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public BootstrapUsersInitializer(SecurityProperties properties, JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        properties.users().forEach((key, user) -> {
            if (!user.configured()) {
                log.warn("Usuario inicial '{}' omitido: falta usuario o contraseña en el entorno", key);
                return;
            }
            int updated = jdbc.update("""
                    insert into app_users (username, password_hash, role_id)
                    select ?, ?, r.id from roles r where r.name = ?
                    on conflict (username) do update
                        set password_hash = excluded.password_hash, role_id = excluded.role_id""",
                    user.username(), passwordEncoder.encode(user.password()), user.role());
            if (updated == 0) {
                throw new IllegalStateException("Rol inexistente para el usuario inicial '" + key + "': " + user.role());
            }
            log.info("Usuario inicial '{}' disponible con rol {}", user.username(), user.role());
        });
    }
}
