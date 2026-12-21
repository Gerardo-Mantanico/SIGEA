package SIGEC.gt;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Obtiene tokens reales mediante POST /api/auth/login con los usuarios de prueba. */
final class TestTokens {
    static final String ADMIN = "test-admin";
    static final String ADMIN_PASSWORD = "test-admin-password";
    static final String ASSISTANT = "test-assistant";
    static final String ASSISTANT_PASSWORD = "test-assistant-password";

    private TestTokens() { }

    static String login(MockMvc mvc, String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    static RequestPostProcessor bearer(String token) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }
}
