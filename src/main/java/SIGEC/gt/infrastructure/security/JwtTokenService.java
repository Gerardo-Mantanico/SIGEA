package SIGEC.gt.infrastructure.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

public class JwtTokenService {
    static final String ROLES_CLAIM = "roles";
    static final String PERMISSIONS_CLAIM = "permissions";
    private static final String ROLE_PREFIX = "ROLE_";
    /** Spring Security 7 agrega autoridades FACTOR_* (factor usado al autenticar); no son permisos. */
    private static final String FACTOR_PREFIX = "FACTOR_";

    private final JwtEncoder encoder;
    private final SecurityProperties.Jwt settings;
    private final Clock clock;

    public JwtTokenService(JwtEncoder encoder, SecurityProperties.Jwt settings, Clock clock) {
        this.encoder = encoder;
        this.settings = settings;
        this.clock = clock;
    }

    public IssuedToken issue(Authentication authentication) {
        List<String> authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> !authority.startsWith(FACTOR_PREFIX)).toList();
        Instant now = clock.instant();
        Instant expiresAt = now.plus(settings.ttl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(settings.issuer())
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(ROLES_CLAIM, authorities.stream().filter(a -> a.startsWith(ROLE_PREFIX))
                        .map(a -> a.substring(ROLE_PREFIX.length())).toList())
                .claim(PERMISSIONS_CLAIM, authorities.stream().filter(a -> !a.startsWith(ROLE_PREFIX)).toList())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, settings.ttl().toSeconds());
    }

    public record IssuedToken(String value, long expiresInSeconds) { }
}
