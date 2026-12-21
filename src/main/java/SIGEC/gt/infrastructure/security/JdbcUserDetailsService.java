package SIGEC.gt.infrastructure.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.ArrayList;
import java.util.List;

/** Carga usuarios, su rol y los permisos de ese rol desde PostgreSQL. */
public class JdbcUserDetailsService implements UserDetailsService {
    private final JdbcTemplate jdbc;

    public JdbcUserDetailsService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public UserDetails loadUserByUsername(String username) {
        List<UserRow> rows = jdbc.query("""
                select u.id, u.username, u.password_hash, u.enabled, r.name as role
                from app_users u join roles r on r.id = u.role_id
                where u.username = ?""",
                (rs, i) -> new UserRow(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                        rs.getBoolean("enabled"), rs.getString("role")), username);
        if (rows.isEmpty()) {
            throw new UsernameNotFoundException("Usuario inexistente");
        }
        UserRow user = rows.getFirst();
        List<String> permissions = jdbc.queryForList("""
                select p.name from permissions p
                join role_permissions rp on rp.permission_id = p.id
                join app_users u on u.role_id = rp.role_id
                where u.id = ? order by p.name""", String.class, user.id());

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.role()));
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return User.withUsername(user.username()).password(user.passwordHash())
                .disabled(!user.enabled()).authorities(authorities).build();
    }

    private record UserRow(long id, String username, String passwordHash, boolean enabled, String role) { }
}
