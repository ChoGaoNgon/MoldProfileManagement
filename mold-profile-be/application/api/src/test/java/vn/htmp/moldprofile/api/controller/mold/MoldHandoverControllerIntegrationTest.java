package vn.htmp.moldprofile.api.controller.mold;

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
 * Integration test cho bàn giao khuôn mới (NMD) → MP (mold_handovers).
 *
 * <p>KHÔNG @Transactional — multipart {@code @ModelAttribute} bind rơi vào request scope riêng,
 * dùng cleanup thủ công thay vì rollback tự động (nhất quán với {@link MoldTrialControllerIntegrationTest}).</p>
 *
 * <p>Seed data.sql: mold 1 = stage {@code production} (dùng cho test 409, KHÔNG cần mutate);
 * mold 2 = stage {@code develop} (dùng cho happy-path). {@code @AfterEach} reset lại 2 giá trị
 * seed này để không ảnh hưởng test khác dùng chung DB H2 named in-memory.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldHandoverControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM mold_handover_files WHERE handover_id IN "
                + "(SELECT id FROM mold_handovers WHERE mold_id IN (1,2))");
        jdbc.update("DELETE FROM mold_handovers WHERE mold_id IN (1,2)");
        jdbc.update("UPDATE molds SET stage='production' WHERE mold_id=1");
        jdbc.update("UPDATE molds SET stage='develop' WHERE mold_id=2");
        jdbc.update("DELETE FROM files WHERE storage_path LIKE 'mold_handover/%'");
    }

    // HPM01 = MOLD_ADMIN (full mold.*); HPM02 = MOLD_VIEWER (chỉ mold.view).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền mold.* nào — dùng cho test 403. */
    private String noMoldPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    @Test
    void handoverDevelopMoldSetsProduction() throws Exception {
        // mold 2 seed sẵn stage=develop. File PNG đính kèm.
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
        var f = new MockMultipartFile("files", "hoso.png", "image/png", png);
        mockMvc.perform(multipart("/molds/2/handover").file(f)
                        .param("handoverDate", "2026-07-10").param("receiver", "Nguyen Van A").param("note", "Ban giao dot 1")
                        .servletPath("/molds/2/handover").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receiver").value("Nguyen Van A"))
                .andExpect(jsonPath("$.data.files.length()").value(1));

        // stage đã sang production
        String stage = jdbc.queryForObject("SELECT stage FROM molds WHERE mold_id=2", String.class);
        assertEquals("production", stage);

        // GET trả bản ghi
        mockMvc.perform(get("/molds/2/handover").servletPath("/molds/2/handover").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.receiver").value("Nguyen Van A"));
    }

    @Test
    void handoverAlreadyProductionConflict() throws Exception {
        // mold 1 seed sẵn stage=production — bàn giao lại phải 409.
        mockMvc.perform(multipart("/molds/1/handover").param("handoverDate", "2026-07-10")
                        .servletPath("/molds/1/handover").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void handoverDeniedWithoutEdit() throws Exception {
        mockMvc.perform(multipart("/molds/2/handover").param("handoverDate", "2026-07-10")
                        .servletPath("/molds/2/handover").header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    @Test
    void getHandover_returnsNullData_whenNotYetHandedOver() throws Exception {
        mockMvc.perform(get("/molds/2/handover").servletPath("/molds/2/handover").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
    }
}
