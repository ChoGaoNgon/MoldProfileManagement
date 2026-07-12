package vn.htmp.moldprofile.api.controller.repair;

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
 * Integration test cho {@code GET /molds/ng-kpi} (Dashboard NG #60, Task 1) — endpoint đặt ở
 * {@link vn.htmp.moldprofile.api.controller.mold.MoldController} (theo đúng chỗ {@code /molds/summary}
 * + {@code /molds/new-mold-kpi}) nhưng số liệu build từ {@code RepairService} (sống trên bảng
 * {@code repairs}). KPI hiện trạng (phiếu {@code status<>'done'}) tính tách biệt với top 10 danh mục
 * lỗi/khuôn (TOÀN BỘ lịch sử phiếu, kể cả {@code done}).
 *
 * <p>Test tự seed mold (code prefix {@code K_NG%}) + repairs qua {@link JdbcTemplate} (như
 * {@link RepairControllerTest}), dọn dữ liệu ở {@code @AfterEach}. Dùng {@code defectType} id 4-11
 * đã seed sẵn trong {@code data.sql} (4='Kẹt SP', 5='Bavia').</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RepairNgKpiControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private JdbcTemplate jdbc;

    private static final long DEFECT_KET_SP = 4L;
    private static final long DEFECT_BAVIA = 5L;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM repairs WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_NG%')");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_NG%'");
    }

    // HPM01 = MOLD_ADMIN (role_id 3, đã gán mold.view ở data.sql).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền mold.* nào — dùng cho test 403. */
    private String noPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    private long insertMold(String code, String stage, short delFlag) {
        jdbc.update("INSERT INTO molds (code, name, customer, stage, status, del_flag, created_by, updated_by) "
                + "VALUES (?, ?, 'D', ?, 'active', ?, 'system', 'system')", code, "Test " + code, stage, delFlag);
        return jdbc.queryForObject("SELECT mold_id FROM molds WHERE code=?", Long.class, code);
    }

    private long insertMold(String code, String stage) {
        return insertMold(code, stage, (short) 0);
    }

    private void insertRepair(long moldId, long defectCategoryId, String status, int canRun, short delFlag) {
        jdbc.update("INSERT INTO repairs (mold_id, defect_category_id, issue, status, can_run, reported_date, del_flag, created_by, updated_by) "
                        + "VALUES (?, ?, 'NG test', ?, ?, CURRENT_DATE, ?, 'system', 'system')",
                moldId, defectCategoryId, status, canRun, delFlag);
    }

    private void insertRepair(long moldId, long defectCategoryId, String status, int canRun) {
        insertRepair(moldId, defectCategoryId, status, canRun, (short) 0);
    }

    @Test
    void ngKpi_200_emptyWhenNoRepairs() throws Exception {
        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngMolds").value(0))
                .andExpect(jsonPath("$.data.ngRate").value(0.0))
                .andExpect(jsonPath("$.data.canRun").value(0))
                .andExpect(jsonPath("$.data.cannotRun").value(0))
                .andExpect(jsonPath("$.data.topDefects.length()").value(0))
                .andExpect(jsonPath("$.data.topMolds.length()").value(0));
    }

    @Test
    void ngKpi_200_countsOnlyUnfinishedRepairs() throws Exception {
        long moldOpen = insertMold("K_NG-001", "production");
        long moldDone = insertMold("K_NG-002", "production");
        insertRepair(moldOpen, DEFECT_KET_SP, "open", 1);
        insertRepair(moldDone, DEFECT_BAVIA, "done", 0);

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngMolds").value(1))
                .andExpect(jsonPath("$.data.canRun").value(1))
                .andExpect(jsonPath("$.data.cannotRun").value(0));
    }

    @Test
    void ngKpi_200_inProgressCountsAsNg() throws Exception {
        long mold = insertMold("K_NG-003", "production");
        insertRepair(mold, DEFECT_KET_SP, "in_progress", 0);

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngMolds").value(1))
                .andExpect(jsonPath("$.data.canRun").value(0))
                .andExpect(jsonPath("$.data.cannotRun").value(1));
    }

    @Test
    void ngKpi_200_ngRateRoundedOneDecimal() throws Exception {
        // Tính baseline động (thay vì giả định total=1 từ seed mold_id=1) để test không phụ thuộc
        // thứ tự chạy với các lớp test khác đụng vào molds.stage='production'.
        long baseline = jdbc.queryForObject(
                "SELECT COUNT(1) FROM molds WHERE stage='production' AND del_flag=0", Long.class);
        long moldNg = insertMold("K_NG-101", "production");
        insertMold("K_NG-102", "production");
        insertRepair(moldNg, DEFECT_KET_SP, "open", 1);
        long total = baseline + 2;
        double expected = Math.round(1 * 1000.0 / total) / 10.0;

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngRate").value(expected));
    }

    @Test
    void ngKpi_200_ignoresDeletedRows() throws Exception {
        long moldLive = insertMold("K_NG-201", "production");
        insertRepair(moldLive, DEFECT_KET_SP, "open", 1, (short) 1); // repair del_flag=1 -> bỏ qua

        long moldDeleted = insertMold("K_NG-202", "production", (short) 1); // mold del_flag=1
        insertRepair(moldDeleted, DEFECT_BAVIA, "open", 1); // repair active nhưng mold đã xóa -> bỏ qua

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ngMolds").value(0))
                .andExpect(jsonPath("$.data.canRun").value(0))
                .andExpect(jsonPath("$.data.cannotRun").value(0))
                .andExpect(jsonPath("$.data.topDefects.length()").value(0))
                .andExpect(jsonPath("$.data.topMolds.length()").value(0));
    }

    @Test
    void ngKpi_200_topDefectsCoversAllHistory() throws Exception {
        long mold1 = insertMold("K_NG-301", "production");
        long mold2 = insertMold("K_NG-302", "production");
        insertRepair(mold1, DEFECT_KET_SP, "done", 1);
        insertRepair(mold2, DEFECT_KET_SP, "done", 1);
        insertRepair(mold1, DEFECT_BAVIA, "open", 1);

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topDefects[0].label").value("Kẹt SP"))
                .andExpect(jsonPath("$.data.topDefects[0].count").value(2))
                .andExpect(jsonPath("$.data.topDefects[1].label").value("Bavia"))
                .andExpect(jsonPath("$.data.topDefects[1].count").value(1));
    }

    @Test
    void ngKpi_200_topMoldsOrderedDesc() throws Exception {
        long moldMore = insertMold("K_NG-401", "production");
        long moldLess = insertMold("K_NG-402", "production");
        insertRepair(moldMore, DEFECT_KET_SP, "done", 1);
        insertRepair(moldMore, DEFECT_BAVIA, "open", 1);
        insertRepair(moldLess, DEFECT_KET_SP, "done", 1);

        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topMolds[0].code").value("K_NG-401"))
                .andExpect(jsonPath("$.data.topMolds[0].count").value(2));
    }

    @Test
    void ngKpi_403_withoutPermission() throws Exception {
        mockMvc.perform(get("/molds/ng-kpi").servletPath("/molds/ng-kpi")
                        .header("Authorization", "Bearer " + noPermission()))
                .andExpect(status().isForbidden());
    }
}
