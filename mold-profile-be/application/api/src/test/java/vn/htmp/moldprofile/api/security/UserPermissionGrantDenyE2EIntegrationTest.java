package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserPermissionGrantDenyE2EIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EffectiveAuthorityResolver authorityResolver;
    @Autowired private JwtTokenService tokenService;

    @AfterEach
    void cleanUserPermissions() {
        jdbc.update("DELETE FROM user_permissions");
        // Bypassing the admin endpoint means we must invalidate the resolver cache ourselves;
        // in production the admin write path is responsible for this hook.
        authorityResolver.invalidateAll();
    }

    @Test
    void grant_normalUser_canNowAccess() throws Exception {
        // normal HP0002 (role USER) normally lacks permission.manage → cannot GET /admin/route-permissions.
        Long rbacPermId = jdbc.queryForObject(
                "SELECT permission_id FROM permissions WHERE permission_code='permission.manage'", Long.class);
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
                    "VALUES ('HP0002', ?, 'GRANT', 'system', 'system')", rbacPermId);
        authorityResolver.invalidate("HP0002");

        String token = tokenService.issue("HP0002", "Normal Test", false);

        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void deny_adminUser_cannotAccess() throws Exception {
        Long rbacPermId = jdbc.queryForObject(
                "SELECT permission_id FROM permissions WHERE permission_code='permission.manage'", Long.class);
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
                    "VALUES ('HP0001', ?, 'DENY', 'system', 'system')", rbacPermId);
        authorityResolver.invalidate("HP0001");

        String token = tokenService.issue("HP0001", "Admin Test", false);

        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
