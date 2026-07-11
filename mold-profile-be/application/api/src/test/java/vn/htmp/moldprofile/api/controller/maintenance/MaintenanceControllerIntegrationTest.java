package vn.htmp.moldprofile.api.controller.maintenance;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test cho bảo dưỡng khuôn (#59) — danh sách khuôn đến hạn (tính ở Java service, KHÔNG
 * date-diff SQL) + tài liệu tham khảo (seed read-only, xem migration {@code 20260711100000}).
 *
 * <p>KHÔNG @Transactional — cleanup thủ công bằng {@code @AfterEach} (nhất quán các test mold khác
 * dùng chung DB H2 named in-memory, vd {@link vn.htmp.moldprofile.api.controller.mold.MoldHandoverControllerIntegrationTest}).</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MaintenanceControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_MT%'");
    }

    // HPM01 = MOLD_ADMIN (role_id 3, đã gán maintenance.view/record ở data.sql).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền maintenance.* nào — dùng cho test 403. */
    private String noMoldPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    @Test
    void dueListByShotAndDays() throws Exception {
        // Khuôn production quá shot (shots_after_maint >= threshold) → đến hạn.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,total_shots,shots_after_maint,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES ('K_MT-SHOT','Qua shot','D','production','active',120000,120000,100000,240,'system','system')");
        // Khuôn production quá ngày (last_maint_date null → COALESCE created_at cũ). created_at set thủ công quá khứ.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,total_shots,shots_after_maint,maint_shot_threshold,max_maint_days,created_at,created_by,updated_by) "
                + "VALUES ('K_MT-DAY','Qua ngay','D','production','active',10,10,100000,30,DATE '2020-01-01','system','system')");
        // Khuôn production chưa đến hạn.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,total_shots,shots_after_maint,maint_shot_threshold,max_maint_days,last_maint_date,created_by,updated_by) "
                + "VALUES ('K_MT-OK','Chua','D','production','active',10,10,100000,3650,CURRENT_DATE,'system','system')");
        mockMvc.perform(get("/molds/maintenance/due").servletPath("/molds/maintenance/due").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code=='K_MT-SHOT')]").exists())
                .andExpect(jsonPath("$.data[?(@.code=='K_MT-DAY')]").exists())
                .andExpect(jsonPath("$.data[?(@.code=='K_MT-OK')]").doesNotExist());
    }

    @Test
    void referencesGrouped() throws Exception {
        mockMvc.perform(get("/maintenance/references").servletPath("/maintenance/references").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkItems").isArray());
    }

    @Test
    void dueDeniedWithoutView() throws Exception {
        mockMvc.perform(get("/molds/maintenance/due").servletPath("/molds/maintenance/due").header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }
}
