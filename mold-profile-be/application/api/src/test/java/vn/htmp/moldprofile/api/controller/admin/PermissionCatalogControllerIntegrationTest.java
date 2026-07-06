package vn.htmp.moldprofile.api.controller.admin;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermissionCatalogControllerIntegrationTest {

    private static final String PATH = "/admin/permissions";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;

    @Test
    void adminGetsCatalogGroupedByCategory() throws Exception {
        String token = tokenService.issue("HP0001", "Admin Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.category=='Hệ thống')].permissions[*].code",
                        org.hamcrest.Matchers.hasItem("permission.manage")))
                .andExpect(jsonPath("$.data[?(@.category=='Quản lý khuôn')].permissions[*].code",
                        org.hamcrest.Matchers.hasItem("mold.view")));
    }

    @Test
    void normalUserGets403() throws Exception {
        String token = tokenService.issue("HP0002", "Normal Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
