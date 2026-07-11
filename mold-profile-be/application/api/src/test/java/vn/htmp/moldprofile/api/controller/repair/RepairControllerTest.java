package vn.htmp.moldprofile.api.controller.repair;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import java.sql.Date;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test cho tạo phiếu sửa chữa khuôn (#58, Task 2) — {@code POST /molds/{id}/repairs}
 * (multipart, chuyển {@code molds.status} sang {@code repair}) + {@code GET /defect-types}.
 *
 * <p>KHÔNG @Transactional — multipart {@code @ModelAttribute} bind rơi vào request scope riêng, dùng
 * cleanup thủ công (nhất quán {@link vn.htmp.moldprofile.api.controller.mold.MoldHandoverControllerIntegrationTest}).
 * Test tự insert khuôn riêng (code prefix {@code K_RP%}) thay vì tái dùng mold 1/2 seed sẵn — tránh
 * đụng độ trạng thái {@code stage}/{@code status} với các test khác chạy chung DB H2 named in-memory.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RepairControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private JdbcTemplate jdbc;

    /** master_data id=5 = 'Bavia' (category defectType, xem data.sql). */
    private static final long DEFECT_TYPE_ID = 5L;
    /** master_data id=1 = 'MOLD' nhưng category_code='documentCategory' — dùng để test 400 sai danh mục. */
    private static final long WRONG_CATEGORY_ID = 1L;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM repair_files WHERE repair_id IN "
                + "(SELECT id FROM repairs WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_RP%'))");
        jdbc.update("DELETE FROM repairs WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_RP%')");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_RP%'");
        jdbc.update("DELETE FROM files WHERE storage_path LIKE 'repair/%'");
    }

    // HPM01 = MOLD_ADMIN (role_id 3, đã gán incident.view/create/fix ở data.sql).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền incident.* nào — dùng cho test 403. */
    private String noPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    private long insertMold(String code, String stage) {
        jdbc.update("INSERT INTO molds (code, name, customer, stage, status, created_by, updated_by) "
                + "VALUES (?, ?, 'D', ?, 'active', 'system', 'system')", code, "Test " + code, stage);
        return jdbc.queryForObject("SELECT mold_id FROM molds WHERE code=?", Long.class, code);
    }

    @Test
    void createRepair_201_setsMoldStatusRepair() throws Exception {
        long moldId = insertMold("K_RP-001", "production");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Ket san pham tai vi tri cavity 2")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.moldId").value(moldId))
                .andExpect(jsonPath("$.data.status").value("open"))
                .andExpect(jsonPath("$.data.moldStatus").value("repair"));

        assertEquals("repair", jdbc.queryForObject("SELECT status FROM molds WHERE mold_id=?", String.class, moldId));
        assertEquals(Integer.valueOf(1),
                jdbc.queryForObject("SELECT COUNT(1) FROM repairs WHERE mold_id=? AND status='open'", Integer.class, moldId));
    }

    @Test
    void createRepair_409_whenMoldNotProduction() throws Exception {
        long moldId = insertMold("K_RP-002", "develop");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Xuoc be mat")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void createRepair_409_whenOpenRepairExists() throws Exception {
        long moldId = insertMold("K_RP-003", "production");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Lan 1")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Lan 2")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void createRepair_400_whenDefectCategoryInvalid() throws Exception {
        long moldId = insertMold("K_RP-004", "production");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(WRONG_CATEGORY_ID))
                        .param("issue", "Cong venh")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRepair_404_whenMoldNotFound() throws Exception {
        mockMvc.perform(multipart("/molds/999999/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Khong ton tai khuon")
                        .param("canRun", "true")
                        .servletPath("/molds/999999/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createRepair_400_whenIssueBlank() throws Exception {
        long moldId = insertMold("K_RP-005", "production");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRepair_withImage_insertsRepairFile() throws Exception {
        long moldId = insertMold("K_RP-006", "production");
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
        var f = new MockMultipartFile("files", "ten.png", "image/png", png);

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .file(f)
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Boc anh loi")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        assertEquals(Integer.valueOf(1), jdbc.queryForObject(
                "SELECT COUNT(1) FROM repair_files rf JOIN repairs r ON r.id = rf.repair_id WHERE r.mold_id=?",
                Integer.class, moldId));
    }

    @Test
    void createRepair_400_whenBadExtension() throws Exception {
        long moldId = insertMold("K_RP-007", "production");
        var f = new MockMultipartFile("files", "ten.exe", "application/octet-stream", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .file(f)
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "File dinh kem sai dinh dang")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listDefectTypes_200() throws Exception {
        mockMvc.perform(get("/defect-types").servletPath("/defect-types")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.label=='Bavia')]").exists());
    }

    @Test
    void createRepair_403_withoutPermission() throws Exception {
        long moldId = insertMold("K_RP-008", "production");

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", "Khong co quyen")
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + noPermission()))
                .andExpect(status().isForbidden());
    }

    /** Tạo phiếu sửa chữa qua API (không kèm file), trả về repairId vừa tạo (đọc lại từ DB). */
    private long createRepairViaApi(long moldId, String issue) throws Exception {
        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", issue)
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM repairs WHERE mold_id=?", Long.class, moldId);
    }

    /** Tạo phiếu sửa chữa kèm 1 ảnh đính kèm, trả về repairId vừa tạo (đọc lại từ DB). */
    private long createRepairWithImageViaApi(long moldId, String issue) throws Exception {
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
        var f = new MockMultipartFile("files", "loi.png", "image/png", png);

        mockMvc.perform(multipart("/molds/" + moldId + "/repairs")
                        .file(f)
                        .param("defectCategoryId", String.valueOf(DEFECT_TYPE_ID))
                        .param("issue", issue)
                        .param("canRun", "true")
                        .servletPath("/molds/" + moldId + "/repairs")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM repairs WHERE mold_id=?", Long.class, moldId);
    }

    @Test
    void listRepairs_200_filterByStatus() throws Exception {
        long moldOpenId = insertMold("K_RP-101", "production");
        long moldDoneId = insertMold("K_RP-102", "production");
        long repairOpenId = createRepairViaApi(moldOpenId, "Phieu con mo");
        long repairDoneId = createRepairViaApi(moldDoneId, "Phieu da xong");
        jdbc.update("UPDATE repairs SET status='done' WHERE id=?", repairDoneId);

        mockMvc.perform(get("/repairs").servletPath("/repairs")
                        .param("status", "open")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].repairId").value(repairOpenId))
                .andExpect(jsonPath("$.data[0].moldId").value(moldOpenId))
                .andExpect(jsonPath("$.data[0].status").value("open"));
    }

    @Test
    void listRepairs_200_keywordByMoldCode() throws Exception {
        long moldId = insertMold("K_RP-103", "production");
        long otherMoldId = insertMold("K_RP-104", "production");
        long repairId = createRepairViaApi(moldId, "Tim theo ma khuon");
        createRepairViaApi(otherMoldId, "Khuon khac");

        mockMvc.perform(get("/repairs").servletPath("/repairs")
                        .param("keyword", "K_RP-103")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].repairId").value(repairId))
                .andExpect(jsonPath("$.data[0].moldCode").value("K_RP-103"));
    }

    @Test
    void detailRepair_200_withFiles() throws Exception {
        long moldId = insertMold("K_RP-105", "production");
        long repairId = createRepairWithImageViaApi(moldId, "Co anh loi dinh kem");

        mockMvc.perform(get("/repairs/" + repairId).servletPath("/repairs/" + repairId)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.repairId").value(repairId))
                .andExpect(jsonPath("$.data.moldId").value(moldId))
                .andExpect(jsonPath("$.data.files.length()").value(1))
                .andExpect(jsonPath("$.data.files[0].isImage").value(true))
                .andExpect(jsonPath("$.data.fileCount").value(1));
    }

    @Test
    void detailRepair_404_whenNotFound() throws Exception {
        mockMvc.perform(get("/repairs/999999").servletPath("/repairs/999999")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void repairFile_404_whenFileNotBelongToRepair() throws Exception {
        long moldId1 = insertMold("K_RP-106", "production");
        long moldId2 = insertMold("K_RP-107", "production");
        long repairId1 = createRepairWithImageViaApi(moldId1, "Phieu 1 co anh");
        long repairId2 = createRepairWithImageViaApi(moldId2, "Phieu 2 co anh");
        long fileIdOfRepair2 = jdbc.queryForObject(
                "SELECT file_id FROM repair_files WHERE repair_id=?", Long.class, repairId2);

        mockMvc.perform(get("/repairs/" + repairId1 + "/files/" + fileIdOfRepair2)
                        .servletPath("/repairs/" + repairId1 + "/files/" + fileIdOfRepair2)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listRepairs_403_withoutPermission() throws Exception {
        mockMvc.perform(get("/repairs").servletPath("/repairs")
                        .header("Authorization", "Bearer " + noPermission()))
                .andExpect(status().isForbidden());
    }

    @Test
    void startRepair_200_setsInProgress() throws Exception {
        long moldId = insertMold("K_RP-201", "production");
        long repairId = createRepairViaApi(moldId, "Phieu cho bat dau sua");

        mockMvc.perform(post("/repairs/" + repairId + "/start").servletPath("/repairs/" + repairId + "/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("in_progress"));

        assertEquals("in_progress", jdbc.queryForObject("SELECT status FROM repairs WHERE id=?", String.class, repairId));
        assertEquals(Date.valueOf(LocalDate.now()),
                jdbc.queryForObject("SELECT start_date FROM repairs WHERE id=?", Date.class, repairId));
    }

    @Test
    void startRepair_409_whenNotOpen() throws Exception {
        long moldId = insertMold("K_RP-202", "production");
        long repairId = createRepairViaApi(moldId, "Phieu bat dau 2 lan");

        mockMvc.perform(post("/repairs/" + repairId + "/start").servletPath("/repairs/" + repairId + "/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/repairs/" + repairId + "/start").servletPath("/repairs/" + repairId + "/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void completeRepair_200_setsDoneAndMoldActive() throws Exception {
        long moldId = insertMold("K_RP-203", "production");
        long repairId = createRepairViaApi(moldId, "Phieu hoan tat sau khi bat dau");

        mockMvc.perform(post("/repairs/" + repairId + "/start").servletPath("/repairs/" + repairId + "/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"Chay thu OK 500 shot\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("done"))
                .andExpect(jsonPath("$.data.moldStatus").value("active"));

        assertEquals("done", jdbc.queryForObject("SELECT status FROM repairs WHERE id=?", String.class, repairId));
        assertEquals(Date.valueOf(LocalDate.now()),
                jdbc.queryForObject("SELECT end_date FROM repairs WHERE id=?", Date.class, repairId));
        assertEquals("Chay thu OK 500 shot",
                jdbc.queryForObject("SELECT trial_result FROM repairs WHERE id=?", String.class, repairId));
        assertEquals("active", jdbc.queryForObject("SELECT status FROM molds WHERE mold_id=?", String.class, moldId));
    }

    @Test
    void completeRepair_200_fromOpenDirectly() throws Exception {
        long moldId = insertMold("K_RP-204", "production");
        long repairId = createRepairViaApi(moldId, "Phieu hoan tat ngay tu open");

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"Sua nhanh, khong can theo doi rieng\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("done"));

        assertEquals("done", jdbc.queryForObject("SELECT status FROM repairs WHERE id=?", String.class, repairId));
        assertNull(jdbc.queryForObject("SELECT start_date FROM repairs WHERE id=?", Date.class, repairId));
        assertEquals("active", jdbc.queryForObject("SELECT status FROM molds WHERE mold_id=?", String.class, moldId));
    }

    @Test
    void completeRepair_409_whenAlreadyDone() throws Exception {
        long moldId = insertMold("K_RP-205", "production");
        long repairId = createRepairViaApi(moldId, "Phieu hoan tat 2 lan");

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"Xong lan 1\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"Xong lan 2\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void completeRepair_400_whenTrialResultBlank() throws Exception {
        long moldId = insertMold("K_RP-206", "production");
        long repairId = createRepairViaApi(moldId, "Phieu hoan tat thieu ket qua thu");

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateRepair_200() throws Exception {
        long moldId = insertMold("K_RP-207", "production");
        long repairId = createRepairViaApi(moldId, "Phieu truoc khi sua");

        mockMvc.perform(put("/repairs/" + repairId).servletPath("/repairs/" + repairId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defectCategoryId\":" + DEFECT_TYPE_ID + ",\"issue\":\"Loi da cap nhat\","
                                + "\"cause\":\"Nguyen nhan moi\",\"solution\":\"Giai phap moi\","
                                + "\"plan\":\"Ke hoach moi\",\"canRun\":false}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        assertEquals("Loi da cap nhat", jdbc.queryForObject("SELECT issue FROM repairs WHERE id=?", String.class, repairId));
        assertEquals("Nguyen nhan moi", jdbc.queryForObject("SELECT cause FROM repairs WHERE id=?", String.class, repairId));
        assertEquals(Short.valueOf((short) 0), jdbc.queryForObject("SELECT can_run FROM repairs WHERE id=?", Short.class, repairId));
    }

    @Test
    void updateRepair_409_whenDone() throws Exception {
        long moldId = insertMold("K_RP-208", "production");
        long repairId = createRepairViaApi(moldId, "Phieu da hoan tat, khong sua duoc");

        mockMvc.perform(post("/repairs/" + repairId + "/complete").servletPath("/repairs/" + repairId + "/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trialResult\":\"Xong roi\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        mockMvc.perform(put("/repairs/" + repairId).servletPath("/repairs/" + repairId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defectCategoryId\":" + DEFECT_TYPE_ID + ",\"issue\":\"Khong duoc sua nua\",\"canRun\":true}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void startRepair_403_withoutPermission() throws Exception {
        long moldId = insertMold("K_RP-209", "production");
        long repairId = createRepairViaApi(moldId, "Phieu khong co quyen bat dau");

        mockMvc.perform(post("/repairs/" + repairId + "/start").servletPath("/repairs/" + repairId + "/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + noPermission()))
                .andExpect(status().isForbidden());
    }
}
