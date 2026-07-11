package vn.htmp.moldprofile.api.controller.mold;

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
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /** Mold do test tạo dùng prefix code 'K_W' → xóa cứng sau mỗi test, KHÔNG đụng seed (mold 1,2). */
    @AfterEach
    void cleanTestMolds() {
        // Dọn mold_trials/mold_milestones của mold 9101 (KPI test, newMoldKpiDelayedByMilestone)
        // TRƯỚC khi xóa molds K_W% vì trỏ mold_id (FK ở Postgres thật).
        jdbc.update("DELETE FROM mold_trials WHERE mold_id = 9101");
        jdbc.update("DELETE FROM mold_milestones WHERE mold_id = 9101");
        // Xóa mold_milestones của mold test TRƯỚC vì FK trỏ tới molds.
        jdbc.update("DELETE FROM mold_milestones WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_W%')");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_W%'");
        // updateRunnerTypeIsLoggedInActivities đổi runner_type của mold 1 (seed) sang 'Cold' để sinh diff;
        // khôi phục lại 'Hot' (thứ tự chạy test trong lớp không đảm bảo) để không phá các test khác
        // đang assert nguyên trạng seed (vd detailReturnsRunnerType, listReturnsPrototypeColumnsAndGroupedProductCodes).
        jdbc.update("UPDATE molds SET runner_type = 'Hot' WHERE mold_id = 1");
        // Dọn activity_log + mold seed riêng cho test ghi nhận shot (prefix 'K_S') — xóa activity_log
        // TRƯỚC molds dù không có FK cứng, giữ đúng thứ tự dọn dẹp con-trước-cha như các block khác.
        jdbc.update("DELETE FROM activity_log WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_S%')");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_S%'");
    }

    /** Seed khuôn K_S-1 (production) riêng cho test ghi nhận shot; trả về mold_id vừa tạo. */
    private long seedShotMold() {
        jdbc.update("INSERT INTO molds (code, name, customer, stage, status, total_shots, shots_after_maint, "
                + "maint_shot_threshold, max_maint_days, created_by, updated_by) "
                + "VALUES ('K_S-1', 'Khuôn test shot', 'Denso', 'production', 'active', 5000, 5000, 100000, 240, 'system', 'system')");
        return jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_S-1'", Long.class);
    }

    // HPM01 = MOLD_ADMIN (full mold.*); HPM02 = MOLD_VIEWER (chỉ mold.view).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    private String viewer() {
        return tokenService.issue("HPM02", "Mold Viewer", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền mold.* nào — dùng cho test 403 thiếu mold.view. */
    private String noMoldPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    // ---------- Read (#27) ----------

    @Test
    void list_paginated_and_filtered() throws Exception {
        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("pageNum", "1").param("pageSize", "10")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.page.total").value(2));

        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("stage", "develop")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value("K_TEST-002"));

        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("keyword", "TEST-001")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value("K_TEST-001"));
    }

    @Test
    void detail_ok_and_notfound() throws Exception {
        mockMvc.perform(get("/molds/1").servletPath("/molds/1")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("K_TEST-001"))
                .andExpect(jsonPath("$.data.stage").value("production"));

        mockMvc.perform(get("/molds/9999").servletPath("/molds/9999")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void detailReturnsRunnerType() throws Exception {
        mockMvc.perform(get("/molds/1").servletPath("/molds/1")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runnerType").value("Hot"));
    }

    @Test
    void listReturnsPrototypeColumnsAndGroupedProductCodes() throws Exception {
        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("stage", "production")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("K_TEST-001"))
                .andExpect(jsonPath("$.data[0].coreMaterial").value("SKD61"))
                .andExpect(jsonPath("$.data[0].cavity").value(4))
                .andExpect(jsonPath("$.data[0].runnerType").value("Hot"))
                .andExpect(jsonPath("$.data[0].locatingRing").value(6))
                .andExpect(jsonPath("$.data[0].size").value("400×500"))
                .andExpect(jsonPath("$.data[0].status").value("active"))
                .andExpect(jsonPath("$.data[0].productCodes").isArray())
                .andExpect(jsonPath("$.data[0].productCodes[0]").value("SP-001"))
                .andExpect(jsonPath("$.data[0].productCodes[1]").value("SP-002"));
    }

    @Test
    void viewer_with_mold_view_can_read() throws Exception {
        mockMvc.perform(get("/molds").servletPath("/molds")
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isOk());
    }

    // ---------- Write (#28) ----------

    @Test
    void create_then_conflict_then_validation() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_W-NEW", "name", "Khuôn mới", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));

        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stage").value("develop"))
                .andExpect(jsonPath("$.data.code").value("K_W-NEW"));

        // trùng code -> 409
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());

        // thiếu code/customer -> 400
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void viewer_cannot_create() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_W-RBAC", "name", "n", "customer", "c",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void create_update_then_softdelete() throws Exception {
        String create = om.writeValueAsString(Map.of(
                "code", "K_W-UPD", "name", "Tên gốc", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        String resp = mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(create)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = om.readTree(resp).at("/data/moldId").asLong();

        String update = om.writeValueAsString(Map.of(
                "code", "K_W-UPD", "name", "Đã sửa", "customer", "Stanley",
                "maintShotThreshold", 120000, "maxMaintDays", 200));
        mockMvc.perform(put("/molds/" + id).servletPath("/molds/" + id)
                        .contentType(MediaType.APPLICATION_JSON).content(update)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Đã sửa"))
                .andExpect(jsonPath("$.data.stage").value("develop")); // stage không đổi khi update

        mockMvc.perform(delete("/molds/" + id).servletPath("/molds/" + id)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/molds/" + id).servletPath("/molds/" + id)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound()); // đã soft-delete
    }

    // ---------- runnerType + default status (slice 1 Task 4) ----------

    @Test
    void createAcceptsRunnerTypeAndDefaultsStatusActive() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_W-RUN", "name", "Khuôn runner", "customer", "Denso",
                "runnerType", "Cold", "maintShotThreshold", 100000, "maxMaintDays", 240));

        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.runnerType").value("Cold"))
                .andExpect(jsonPath("$.data.status").value("active"))
                .andExpect(jsonPath("$.data.stage").value("develop"));
    }

    @Test
    void updateRunnerTypeIsLoggedInActivities() throws Exception {
        // Seed mold 1: runner_type='Hot' (data.sql) -> đổi sang 'Cold' để sinh diff.
        String body = om.writeValueAsString(Map.of(
                "code", "K_TEST-001", "name", "Khuôn test 1", "customer", "Denso",
                "runnerType", "Cold", "maintShotThreshold", 100000, "maxMaintDays", 240));

        mockMvc.perform(put("/molds/1").servletPath("/molds/1")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.runnerType").value("Cold"));

        String resp = mockMvc.perform(get("/molds/1/activities").servletPath("/molds/1/activities")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> data = om.readValue(
                om.readTree(resp).get("data").toString(),
                om.getTypeFactory().constructCollectionType(List.class, Map.class));

        // Timeline cũ -> mới: bản ghi cuối cùng phải là UPDATE vừa phát sinh, detail chứa "runnerType".
        Map<String, Object> last = data.get(data.size() - 1);
        assertThat(last.get("action")).isEqualTo("UPDATE");
        assertThat((String) last.get("detail")).contains("runnerType");
    }

    // ---------- Xuất Excel danh sách khuôn (slice 1 Task 5) ----------

    @Test
    void exportReturnsXlsxBytes() throws Exception {
        byte[] body = mockMvc.perform(get("/molds/export").servletPath("/molds/export")
                        .param("stage", "production")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(body.length).isGreaterThan(0);
        // xlsx là file zip -> 2 byte đầu phải là magic bytes 'P','K'.
        assertThat(body[0]).isEqualTo((byte) 'P');
        assertThat(body[1]).isEqualTo((byte) 'K');
    }

    @Test
    void exportDeniedWithoutPermission() throws Exception {
        mockMvc.perform(get("/molds/export").servletPath("/molds/export")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    // ---------- Thống kê tổng hợp khuôn (Dashboard v1, task 1) ----------

    @Test
    void summaryReturnsStageAndStatusCounts() throws Exception {
        mockMvc.perform(get("/molds/summary").servletPath("/molds/summary")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.byStage.production").value(1))
                .andExpect(jsonPath("$.data.byStage.develop").value(1))
                .andExpect(jsonPath("$.data.byStage.storage").value(0))
                .andExpect(jsonPath("$.data.byStatus.active").value(2))
                .andExpect(jsonPath("$.data.byStatus.repair").value(0));
    }

    @Test
    void summaryDeniedWithoutPermission() throws Exception {
        mockMvc.perform(get("/molds/summary").servletPath("/molds/summary")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    // ---------- Filter delayed = mốc đỏ (Dashboard KPI slice 4, task 1) ----------

    @Test
    void listFilterDelayedByMilestone() throws Exception {
        // Khuôn develop có mốc đỏ (chưa làm + plan quá hạn) → lọt filter.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES ('K_W-LATEM','Khuôn trễ mốc','Denso','develop','active',100000,240,'system','system')");
        long mid = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-LATEM'", Long.class);
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
                + "VALUES (?,'T1',0,DATE '2026-07-01',0,'system','system')", mid); // plan quá khứ, chưa actual → đỏ
        // Khuôn develop mốc còn hạn → không lọt.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES ('K_W-OKM','Khuôn đúng hạn','Denso','develop','active',100000,240,'system','system')");
        long mid2 = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-OKM'", Long.class);
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
                + "VALUES (?,'T1',0,DATE '2999-01-01',0,'system','system')", mid2);
        // Part B: khuôn develop mốc ĐÃ ghi nhận actual (dù trễ plan) = đúng tiến độ → KHÔNG lọt filter delayed.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES ('K_W-DONELATE','Khuôn đã ghi nhận trễ plan','Denso','develop','active',100000,240,'system','system')");
        long mid3 = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-DONELATE'", Long.class);
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,actual_date,del_flag,created_by,updated_by) "
                + "VALUES (?,'T1',0,DATE '2026-07-01',DATE '2026-07-05',0,'system','system')", mid3);
        mockMvc.perform(get("/molds").servletPath("/molds").param("stage","develop").param("delayed","true")
                        .header("Authorization","Bearer "+admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code=='K_W-LATEM')]").exists())
                .andExpect(jsonPath("$.data[?(@.code=='K_W-OKM')]").doesNotExist())
                .andExpect(jsonPath("$.data[?(@.code=='K_W-DONELATE')]").doesNotExist());
    }

    // ---------- KPI Khuôn mới (Dashboard KPI slice 4, task 2) ----------

    @Test
    void newMoldKpiDelayedByMilestone() throws Exception {
        jdbc.update("INSERT INTO molds (mold_id,code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES (9101,'K_W-KPI-D','Trễ','Denso','develop','active',100000,240,'system','system')");
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) VALUES (9101,'T1',0,DATE '2026-07-01',0,'system','system')"); // đỏ
        jdbc.update("INSERT INTO mold_trials (mold_id,seq,type,result,trial_no,event_date,del_flag,created_by,updated_by) VALUES "
                + "(9101,1,'trial','NG',1,CURRENT_DATE,0,'system','system'),(9101,2,'trial','NG',2,CURRENT_DATE,0,'system','system')");
        // Part B: khuôn develop khác đã ghi nhận actual (dù trễ plan) = đúng tiến độ → KHÔNG cộng vào delayed.
        jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
                + "VALUES ('K_W-KPI-DONELATE','Đã ghi nhận trễ plan','Denso','develop','active',100000,240,'system','system')");
        long doneLateId = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-KPI-DONELATE'", Long.class);
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,actual_date,del_flag,created_by,updated_by) "
                + "VALUES (?,'T1',0,DATE '2026-07-01',DATE '2026-07-05',0,'system','system')", doneLateId);
        mockMvc.perform(get("/molds/new-mold-kpi").servletPath("/molds/new-mold-kpi").header("Authorization","Bearer "+admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.delayed").value(1))
                .andExpect(jsonPath("$.data.topNgTrials[0].code").value("K_W-KPI-D"))
                .andExpect(jsonPath("$.data.topNgTrials[0].ngCount").value(2));
    }

    @Test
    void newMoldKpiDeniedWithoutPermission() throws Exception {
        mockMvc.perform(get("/molds/new-mold-kpi").servletPath("/molds/new-mold-kpi").header("Authorization","Bearer "+noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    // ---------- Ghi nhận shot khuôn (initialShots + POST /molds/{id}/shots) ----------

    @Test
    void createWithInitialShotsSetsBothColumns() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_W-INIT", "name", "Khuôn shot ban đầu", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240, "initialShots", 5000));

        String resp = mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalShots").value(5000))
                .andExpect(jsonPath("$.data.shotsAfterMaint").value(5000))
                .andReturn().getResponse().getContentAsString();
        long id = om.readTree(resp).at("/data/moldId").asLong();

        Long totalShots = jdbc.queryForObject("SELECT total_shots FROM molds WHERE mold_id=?", Long.class, id);
        Long shotsAfterMaint = jdbc.queryForObject("SELECT shots_after_maint FROM molds WHERE mold_id=?", Long.class, id);
        assertThat(totalShots).isEqualTo(5000L);
        assertThat(shotsAfterMaint).isEqualTo(5000L);
    }

    @Test
    void recordShotAccumulatesAndLogs() throws Exception {
        long moldId = seedShotMold();
        mockMvc.perform(post("/molds/" + moldId + "/shots").servletPath("/molds/" + moldId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shotDate\":\"2026-07-11\",\"shots\":3000,\"note\":\"ca 1\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.moldId").value(moldId))
                .andExpect(jsonPath("$.data.totalShots").value(8000))
                .andExpect(jsonPath("$.data.shotsAfterMaint").value(8000))
                .andExpect(jsonPath("$.data.maintShotThreshold").value(100000))
                .andExpect(jsonPath("$.data.dueByShot").value(false));

        Long logs = jdbc.queryForObject("SELECT COUNT(*) FROM activity_log WHERE mold_id=?", Long.class, moldId);
        org.junit.jupiter.api.Assertions.assertTrue(logs >= 1);
    }

    @Test
    void recordNegativeShotAdjustsDown() throws Exception {
        long moldId = seedShotMold();
        mockMvc.perform(post("/molds/" + moldId + "/shots").servletPath("/molds/" + moldId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shots\":-1000}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalShots").value(4000))
                .andExpect(jsonPath("$.data.shotsAfterMaint").value(4000));
    }

    @Test
    void recordNegativeTooLarge400() throws Exception {
        long moldId = seedShotMold();
        mockMvc.perform(post("/molds/" + moldId + "/shots").servletPath("/molds/" + moldId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shots\":-999999999}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recordShotDeniedWithoutEdit() throws Exception {
        long moldId = seedShotMold();
        mockMvc.perform(post("/molds/" + moldId + "/shots").servletPath("/molds/" + moldId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shots\":1000}")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }
}
