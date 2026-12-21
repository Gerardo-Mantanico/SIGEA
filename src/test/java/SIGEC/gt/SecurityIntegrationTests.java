package SIGEC.gt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static SIGEC.gt.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = "TRUNCATE TABLE course_assignments, students, courses RESTART IDENTITY CASCADE",
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class SecurityIntegrationTests {
    private static final String COURSE = "{\"codigo\":\"SEG-1\",\"nombre\":\"Seguridad\",\"cupo\":10}";

    @Autowired MockMvc mvc;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void userWithCoursesWritePermissionCreatesCourse() throws Exception {
        String token = TestTokens.login(mvc, TestTokens.ADMIN, TestTokens.ADMIN_PASSWORD);
        mvc.perform(post("/api/courses").with(bearer(token)).contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("SEG-1"));
    }

    @Test
    void requestWithoutTokenIsRejectedWith401ProblemDetails() throws Exception {
        mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.instance").value("/api/courses"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void userWithoutCoursesWritePermissionGets403ProblemDetails() throws Exception {
        String token = TestTokens.login(mvc, TestTokens.ASSISTANT, TestTokens.ASSISTANT_PASSWORD);
        mvc.perform(post("/api/courses").with(bearer(token)).contentType(MediaType.APPLICATION_JSON).content(COURSE))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.instance").value("/api/courses"));
        // El mismo usuario sí puede usar operaciones para las que tiene permiso.
        mvc.perform(post("/api/students").with(bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carnet\":\"S-1\",\"nombre\":\"Sara\",\"correo\":\"sara@example.com\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void wrongPasswordIsRejectedWith401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"test-admin\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nadie\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void loginIssuesSignedTokenWithIssuerExpirationAndPermissions() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"test-admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(300));
        String token = TestTokens.login(mvc, TestTokens.ADMIN, TestTokens.ADMIN_PASSWORD);
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(payload).contains("\"iss\":\"sigec-api-test\"", "\"exp\"", "courses:write", "ADMIN")
                .doesNotContain("FACTOR_");
    }

    @Test
    void passwordsAreStoredWithBcrypt() {
        List<String> hashes = jdbcTemplate.queryForList("select password_hash from app_users", String.class);
        assertThat(hashes).isNotEmpty().allMatch(hash -> hash.startsWith("$2"))
                .doesNotContain(TestTokens.ADMIN_PASSWORD, TestTokens.ASSISTANT_PASSWORD);
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        String expired = sign(jwtEncoder, "sigec-api-test", Instant.now().minusSeconds(3600), Instant.now().minusSeconds(600));
        assertInvalidToken(expired);
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() throws Exception {
        String foreign = sign(jwtEncoder, "otro-emisor", Instant.now(), Instant.now().plusSeconds(300));
        assertInvalidToken(foreign);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        JwtEncoder attacker = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "another-key-that-is-at-least-32-bytes-long!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String forged = sign(attacker, "sigec-api-test", Instant.now(), Instant.now().plusSeconds(300));
        assertInvalidToken(forged);
    }

    @Test
    void malformedTokenIsRejected() throws Exception {
        assertInvalidToken("no-es-un-jwt");
    }

    @Test
    void documentationIsPublic() throws Exception {
        mvc.perform(get("/api-docs")).andExpect(status().isOk());
    }

    private void assertInvalidToken(String token) throws Exception {
        mvc.perform(get("/api/students/1/courses").with(bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    private static String sign(JwtEncoder encoder, String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject("test-admin")
                .issuedAt(issuedAt).expiresAt(expiresAt)
                .claim("roles", List.of("ADMIN")).claim("permissions", List.of("courses:write", "students:read"))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
