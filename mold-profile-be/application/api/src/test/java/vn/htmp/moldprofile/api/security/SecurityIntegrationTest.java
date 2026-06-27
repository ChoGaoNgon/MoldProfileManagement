package vn.htmp.moldprofile.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.web.JwtAuthenticationFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtTokenService tokenService;

    // Identity is keyed by emp_code; password login is gone, so tests mint local JWTs directly.
    private String adminToken() {
        return tokenService.issue("HP0001", "Admin Test", false);
    }

    private String normalToken() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM route_permissions WHERE path_pattern LIKE '/test/%'");
    }

    @Test
    void protectedEndpoint_noToken_returns401() throws Exception {
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_garbageToken_returns401() throws Exception {
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUser_lacksRbacManage_returns403() throws Exception {
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + normalToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canList() throws Exception {
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk());
    }

    @Test
    void admin_create_stampsEmpCodeAudit() throws Exception {
        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"httpMethod\":\"GET\",\"pathPattern\":\"/test/audit\",\"permissionCode\":\"USER_READ\"}"))
                .andExpect(status().isOk());
        // the JWT filter populated LoginInfo with admin's emp_code, so AuditInterceptor stamped created_by = 'HP0001'
        String createdBy = jdbc.queryForObject(
                "SELECT created_by FROM route_permissions WHERE path_pattern = '/test/audit'", String.class);
        assertThat(createdBy).isEqualTo("HP0001");
    }

    @Test
    void whitelist_swaggerAndHealth_noTokenNeeded() throws Exception {
        mockMvc.perform(get("/actuator/health").servletPath("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api-docs").servletPath("/api-docs")).andExpect(status().isOk());
    }

    @Test
    void tokenWithinRenewWindow_getsNewTokenHeader() throws Exception {
        // mint a token with 1 minute TTL (inside the 3m renew-window)
        String shortToken = tokenService.issueWithTtl("HP0001", "Admin Test", false, Duration.ofMinutes(1));
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + shortToken))
                .andExpect(status().isOk())
                .andExpect(header().exists(JwtAuthenticationFilter.RENEW_HEADER));
    }
}
