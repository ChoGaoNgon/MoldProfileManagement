package vn.htmp.moldprofile.api.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end SSO bootstrap over the StubAccessGate (test profile: uid 6925 exists, none have
 * MOLD_PROFILE). Cookies carry an unsigned portal JWT; the reader decodes without verifying.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SsoBootstrapIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;

    private static String b64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static Cookie portalCookie(String sub, long uid, String role) {
        String jwt = b64("{\"alg\":\"HS256\"}") + "."
                + b64(String.format("{\"sub\":\"%s\",\"role\":\"%s\",\"uid\":%d}", sub, role, uid)) + ".sig";
        return new Cookie("access_token", jwt);
    }

    @AfterEach
    void clean() {
        // Provisioning inserts users into the shared in-memory DB; drop the ones created here.
        jdbc.update("DELETE FROM users WHERE emp_code = 'HP9999'");
    }

    @Test
    void superadmin_existsInCodien_getsTokenAndFullAccess() throws Exception {
        mockMvc.perform(get("/auth/session").servletPath("/auth/session")
                        .cookie(portalCookie("HP9999", 6925, "SUPERADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.user.superadmin").value(true))
                .andExpect(jsonPath("$.permissions[0]").value("*"));
    }

    @Test
    void normal_withoutMoldProfile_denied() throws Exception {
        mockMvc.perform(get("/auth/session").servletPath("/auth/session")
                        .cookie(portalCookie("HP0002", 2, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void noCookie_returns401() throws Exception {
        mockMvc.perform(get("/auth/session").servletPath("/auth/session"))
                .andExpect(status().isUnauthorized());
    }
}
