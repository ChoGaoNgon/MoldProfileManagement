package vn.htmp.moldprofile.api.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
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
class RoutePermissionControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;

    /** Test rows live under {@code /test/...} so we can reset state between tests without touching seed. */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM route_permissions WHERE path_pattern LIKE '/test/%'");
    }

    private String adminToken() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    private String normalToken() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"normal\",\"password\":\"user123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    @Test
    void create_thenList_includesNew() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"httpMethod\":\"GET\",\"pathPattern\":\"/test/created\",\"permissionCode\":\"USER_READ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pathPattern").value("/test/created"))
                .andExpect(jsonPath("$.data.permissionCode").value("USER_READ"));

        mockMvc.perform(get("/admin/route-permissions?pathLike=/test/created")
                        .servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].pathPattern").value("/test/created"));
    }

    @Test
    void create_duplicatePattern_returns409() throws Exception {
        String token = adminToken();
        String body = "{\"httpMethod\":\"GET\",\"pathPattern\":\"/test/dup\",\"permissionCode\":\"USER_READ\"}";

        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void normalUser_cannotAccess() throws Exception {
        String token = normalToken();
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
