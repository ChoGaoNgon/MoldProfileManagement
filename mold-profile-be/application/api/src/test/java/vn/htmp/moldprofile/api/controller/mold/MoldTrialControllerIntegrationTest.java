package vn.htmp.moldprofile.api.controller.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test cho ghi nhận + list thử khuôn (mold_trials).
 *
 * <p>KHÔNG @Transactional — multipart {@code @ModelAttribute} bind rơi vào request
 * scope riêng, dùng cleanup thủ công thay vì rollback tự động (nhất quán với
 * {@link CadFileControllerIntegrationTest}).</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldTrialControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /** Dọn dữ liệu test ghi nhận trên mold 1 (seed) sau mỗi ca, theo thứ tự FK con trước cha. */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM mold_trial_files WHERE trial_id IN (SELECT id FROM mold_trials WHERE mold_id = 1)");
        jdbc.update("DELETE FROM mold_trials WHERE mold_id = 1");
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
    void recordTrialsComputeTrialNoAndList() throws Exception {
        // 2 event type=trial → T1, T2; receive không tăng T
        post("receive", null, null).andExpect(status().isCreated());
        post("trial", "NG", "Ba via\nThiếu nhựa").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trialNo").value(1)).andExpect(jsonPath("$.data.result").value("NG"));
        post("trial", "OK", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trialNo").value(2));
        mockMvc.perform(get("/molds/1/trials").servletPath("/molds/1/trials").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].type").value("receive")); // seq ASC = cũ→mới
    }

    @Test
    void recordWithImageThenServeInline() throws Exception {
        byte[] png = new byte[]{(byte)0x89,'P','N','G',13,10,26,10,0,0,0,0}; // PNG magic (đủ để test)
        var part = new MockMultipartFile("files", "loi.png", "image/png", png);
        String resp = mockMvc.perform(multipart("/molds/1/trials").file(part)
                        .param("type","trial").param("result","NG").param("defects","Ba via")
                        .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.files.length()").value(1))
                .andExpect(jsonPath("$.data.files[0].isImage").value(true))
                .andReturn().getResponse().getContentAsString();
        long fileId = om.readTree(resp).path("data").path("files").get(0).path("fileId").asLong();
        byte[] served = mockMvc.perform(get("/mold-trial-files/"+fileId).servletPath("/mold-trial-files/"+fileId)
                        .header("Authorization","Bearer "+admin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type","image/png"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(png, served);
    }

    @Test
    void recordDeniedWithoutEdit() throws Exception {
        mockMvc.perform(multipart("/molds/1/trials").param("type", "receive").servletPath("/molds/1/trials")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    private ResultActions post(String type, String result, String defects) throws Exception {
        var req = multipart("/molds/1/trials").param("type", type).servletPath("/molds/1/trials")
                .header("Authorization", "Bearer " + admin());
        if (result != null) req.param("result", result);
        if (defects != null) req.param("defects", defects);
        return mockMvc.perform(req);
    }
}
