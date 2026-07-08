package vn.htmp.moldprofile.api.controller.mold;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test cho GET/PUT {@code /molds/{id}/milestones} (kế hoạch mốc thử khuôn — slice 1 Task 3).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldMilestoneControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM mold_milestones WHERE mold_id IN (1, 2)");
    }

    // HPM01 = MOLD_ADMIN (full mold.*).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HP0002 (role USER) không có bất kỳ quyền mold.* nào — dùng cho test 403. */
    private String noMoldPermission() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

    @Test
    void putThenGetMilestones() throws Exception {
        String body = "{\"milestones\":[{\"code\":\"T0\",\"label\":\"Nhận\",\"planDate\":\"2026-08-01\"},"
                + "{\"code\":\"T1\",\"planDate\":\"2026-07-01\"}]}"; // T1 plan quá khứ → late
        mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].code").value("T0")) // order seq
                .andExpect(jsonPath("$.data[1].code").value("T1"))
                .andExpect(jsonPath("$.data[1].late").value(true)); // chưa làm + plan quá hạn

        // PUT lại bỏ T1 → soft-delete
        mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"milestones\":[{\"code\":\"T0\",\"planDate\":\"2026-08-01\"}]}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void putDeniedWithoutEdit() throws Exception {
        mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"milestones\":[]}")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }
}
