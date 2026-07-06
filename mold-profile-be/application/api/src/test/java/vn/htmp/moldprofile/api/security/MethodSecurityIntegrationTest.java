package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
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

/**
 * Chứng minh @PreAuthorize được enforce THẬT (method security), độc lập với
 * DynamicAuthorizationFilter: route_permissions bị cấu hình sai (mở cho quyền yếu hơn)
 * thì annotation vẫn là sàn cứng chặn 403.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MethodSecurityIntegrationTest {

    private static final String PATH = "/master-data/documentCategory";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private RoutePermissionPolicy policy;

    @AfterEach
    void restoreRoute() {
        // Trả route master-data GET về đúng quyền master.manage (id 14 trong data.sql).
        jdbc.update("UPDATE route_permissions SET permission_id = 14 "
                + "WHERE http_method='GET' AND path_pattern='/master-data/{categoryCode}'");
        policy.refresh();
    }

    @Test
    void routeMisconfigured_annotationStillDenies403() throws Exception {
        // Mở route cho USER_READ (id 1) — HP0002 (role USER) sẽ QUA filter...
        jdbc.update("UPDATE route_permissions SET permission_id = 1 "
                + "WHERE http_method='GET' AND path_pattern='/master-data/{categoryCode}'");
        policy.refresh();
        String token = tokenService.issue("HP0002", "Normal Test", false);
        // ...nhưng @PreAuthorize("hasAuthority('master.manage')") phải chặn 403.
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void normalUserWithPermission_passesAnnotation200() throws Exception {
        String token = tokenService.issue("HPMM01", "Master Mgr", false);
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void superadmin_bypassesBothLayers200() throws Exception {
        String token = tokenService.issue("HP0001", "Admin Test", true);
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
