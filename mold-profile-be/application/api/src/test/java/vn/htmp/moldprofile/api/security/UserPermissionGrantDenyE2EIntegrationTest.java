package vn.htmp.moldprofile.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserPermissionGrantDenyE2EIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EffectiveAuthorityResolver authorityResolver;

    @AfterEach
    void cleanUserPermissions() {
        jdbc.update("DELETE FROM user_permissions");
        // Bypassing the admin endpoint means we must invalidate the resolver cache ourselves;
        // in production the admin write path (P2T10) is responsible for this hook.
        authorityResolver.invalidateAll();
    }

    private String login(String username, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    @Test
    void grant_normalUser_canNowWrite() throws Exception {
        // normal (role USER) normally cannot POST /admin/users
        // Pre-grant USER_WRITE directly to user_id=2
        Long writePermId = jdbc.queryForObject(
                "SELECT permission_id FROM permissions WHERE permission_code='USER_WRITE'", Long.class);
        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (2, ?, 'GRANT', 0, 0)", writePermId);
        // Invalidate cache: direct JDBC write bypasses the admin endpoint that would normally do this.
        authorityResolver.invalidate(2L);

        // Login AFTER grant — JWT issued reflects effective perms
        String token = login("normal", "user123");

        mockMvc.perform(post("/admin/users").servletPath("/admin/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"e2e-grant\",\"email\":\"g@example.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deny_adminUser_cannotWrite_butCanRead() throws Exception {
        Long writePermId = jdbc.queryForObject(
                "SELECT permission_id FROM permissions WHERE permission_code='USER_WRITE'", Long.class);
        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (1, ?, 'DENY', 0, 0)", writePermId);
        // Invalidate cache: direct JDBC write bypasses the admin endpoint that would normally do this.
        authorityResolver.invalidate(1L);

        String token = login("admin", "admin123");

        mockMvc.perform(post("/admin/users").servletPath("/admin/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"e2e-deny\",\"email\":\"d@example.com\"}"))
                .andExpect(status().isForbidden());

        // But admin can still read (no DENY on USER_READ)
        mockMvc.perform(get("/admin/users").servletPath("/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
