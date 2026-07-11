package vn.htmp.moldprofile.api.controller.repair;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
}
