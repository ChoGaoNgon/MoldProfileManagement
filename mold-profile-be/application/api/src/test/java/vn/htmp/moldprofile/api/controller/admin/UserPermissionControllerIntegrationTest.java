package vn.htmp.moldprofile.api.controller.admin;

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
class UserPermissionControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EffectiveAuthorityResolver resolver;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    private String adminToken() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    @Test
    void grant_thenView_showsInDirectGrants() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionCode\":\"USER_WRITE\",\"effect\":\"GRANT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCode").value("USER_WRITE"));

        mockMvc.perform(get("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(2))
                .andExpect(jsonPath("$.data.username").value("normal"))
                .andExpect(jsonPath("$.data.directGrants[0].permissionCode").value("USER_WRITE"))
                .andExpect(jsonPath("$.data.effectivePermissions[?(@=='USER_WRITE')]").exists());
    }

    @Test
    void deny_thenView_removesFromEffective() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionCode\":\"USER_WRITE\",\"effect\":\"DENY\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.directDenies[0].permissionCode").value("USER_WRITE"))
                .andExpect(jsonPath("$.data.inheritedPermissions[?(@=='USER_WRITE')]").exists())
                .andExpect(jsonPath("$.data.effectivePermissions[?(@=='USER_WRITE')]").doesNotExist());
    }

    @Test
    void selfDeny_RBAC_MANAGE_returns400() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionCode\":\"RBAC_MANAGE\",\"effect\":\"DENY\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateActiveEntry_returns409() throws Exception {
        String token = adminToken();
        String body = "{\"permissionCode\":\"USER_WRITE\",\"effect\":\"GRANT\"}";

        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }
}
