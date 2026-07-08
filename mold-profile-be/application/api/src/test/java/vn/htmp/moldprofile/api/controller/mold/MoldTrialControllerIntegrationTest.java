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

import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
        // mold_milestones.trial_id FK → mold_trials, phải xóa TRƯỚC mold_trials.
        jdbc.update("DELETE FROM mold_milestones WHERE mold_id IN (1,2)");
        // mold_trial_condition_files → mold_trial_conditions (FK trial_id) phải xóa TRƯỚC mold_trial_files/mold_trials.
        jdbc.update("DELETE FROM mold_trial_condition_files WHERE condition_id IN "
                + "(SELECT id FROM mold_trial_conditions WHERE trial_id IN (SELECT id FROM mold_trials WHERE mold_id = 1))");
        jdbc.update("DELETE FROM mold_trial_conditions WHERE trial_id IN (SELECT id FROM mold_trials WHERE mold_id = 1)");
        jdbc.update("DELETE FROM mold_trial_files WHERE trial_id IN (SELECT id FROM mold_trials WHERE mold_id = 1)");
        jdbc.update("DELETE FROM mold_trials WHERE mold_id = 1");
        // Row "mồ côi" insert thẳng qua jdbc (không qua mold_trials) cho test 404 bảo mật.
        jdbc.update("DELETE FROM files WHERE storage_path LIKE 'mold_trial_orphan/%'");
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
                // Lombok isXxx() getter dễ bị Jackson strip "is" → sinh dư key "image" cạnh "isImage".
                .andExpect(jsonPath("$.data.files[0].image").doesNotExist())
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

    /**
     * File tồn tại trong bảng {@code files} nhưng KHÔNG có row liên kết trong
     * {@code mold_trial_files} (mô phỏng file thuộc domain khác, vd CAD, hoặc dữ liệu mồ côi) —
     * {@code GET /mold-trial-files/{id}} phải trả 404, KHÔNG được serve nhầm file ngoài phạm vi
     * thử khuôn (rò dữ liệu qua id đoán được).
     */
    @Test
    void serveFile_notLinkedToAnyTrial_returns404() throws Exception {
        String path = "mold_trial_orphan/" + java.util.UUID.randomUUID() + ".png";
        jdbc.update("INSERT INTO files (original_name, storage_path, ext, content_type, size_bytes, status, "
                        + "created_by, updated_by, del_flag) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)",
                "outside.png", path, "png", "image/png", 10L, "STORED", "HPM01", "HPM01");
        long fileId = jdbc.queryForObject("SELECT id FROM files WHERE storage_path = ?", Long.class, path);

        mockMvc.perform(get("/mold-trial-files/" + fileId).servletPath("/mold-trial-files/" + fileId)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    /**
     * FE luôn gửi {@code eventDate} dạng {@code yyyy-MM-dd}. Bind qua {@code @ModelAttribute}
     * (multipart form) dùng WebDataBinder chứ KHÔNG phải Jackson, nên {@code java.util.Date}
     * cần {@code @DateTimeFormat} — thiếu thì bind lỗi → 400 (ghi nhận thất bại cả khi có/không file).
     */
    @Test
    void recordWithEventDate_bindsAndPersists() throws Exception {
        String resp = mockMvc.perform(multipart("/molds/1/trials")
                        .param("type", "receive").param("eventDate", "2026-08-01")
                        .servletPath("/molds/1/trials").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.eventDate").exists())
                .andReturn().getResponse().getContentAsString();
        // eventDate phải là ngày FE gửi (2026-08-01), KHÔNG phải hôm nay (mặc định server).
        // Serialize UTC có thể lùi về 2026-07-31 do offset +07 (Asia/Ho_Chi_Minh) — chấp nhận cả hai.
        String ed = om.readTree(resp).path("data").path("eventDate").asText();
        org.junit.jupiter.api.Assertions.assertTrue(
                ed.startsWith("2026-08-01") || ed.startsWith("2026-07-31"),
                "eventDate phải giữ đúng ngày FE gửi, nhận: " + ed);
    }

    @Test
    void recordWithMilestoneSetsActual() throws Exception {
        // Seed 1 mốc T1 cho mold 1 (plan 2026-08-01), chưa actual.
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
                + "VALUES (1,'T1',0,DATE '2026-08-01',0,'system','system')");
        long msId = jdbc.queryForObject("SELECT id FROM mold_milestones WHERE mold_id=1 AND code='T1'", Long.class);
        mockMvc.perform(multipart("/molds/1/trials").param("type","trial").param("result","OK")
                        .param("eventDate","2026-08-05").param("milestoneId", String.valueOf(msId))
                        .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.milestoneId").value((int) msId));
        // milestone.actual_date = eventDate + trial_id set
        String actual = jdbc.queryForObject("SELECT actual_date FROM mold_milestones WHERE id=?", String.class, msId);
        org.junit.jupiter.api.Assertions.assertTrue(actual.startsWith("2026-08-05"), "actual=" + actual);
        Long trialId = jdbc.queryForObject("SELECT trial_id FROM mold_milestones WHERE id=?", Long.class, msId);
        org.junit.jupiter.api.Assertions.assertNotNull(trialId);
    }

    @Test
    void recordWithMilestoneOfOtherMold400() throws Exception {
        jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,del_flag,created_by,updated_by) VALUES (2,'X',0,0,'system','system')");
        long msId = jdbc.queryForObject("SELECT id FROM mold_milestones WHERE mold_id=2 AND code='X'", Long.class);
        mockMvc.perform(multipart("/molds/1/trials").param("type","receive").param("milestoneId", String.valueOf(msId))
                        .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
                .andExpect(status().isBadRequest());
    }

    /**
     * Ghi nhận kèm "hiện trạng" (conditions): JSON {@code conditions} + file phẳng
     * {@code conditionFiles} chia theo {@code fileCount} từng dòng. Verify condition trả về
     * trong response record kèm files, và ảnh serve inline qua endpoint riêng
     * {@code /mold-trial-cond-files/{fileId}} (KHÔNG lẫn với {@code /mold-trial-files}).
     */
    @Test
    void recordWithConditions() throws Exception {
        byte[] png = new byte[]{(byte)0x89,'P','N','G',13,10,26,10,0,0,0,0}; // PNG magic (đủ để test)
        var condFile = new MockMultipartFile("conditionFiles", "hientrang.png", "image/png", png);
        String conditions = "[{\"category\":\"Ba via\",\"description\":\"Via o canh khuon\","
                + "\"errorCode\":\"E01\",\"cause\":\"Ap luc cao\",\"fileCount\":1}]";
        String resp = mockMvc.perform(multipart("/molds/1/trials").file(condFile)
                        .param("type", "trial").param("result", "NG").param("conditions", conditions)
                        .servletPath("/molds/1/trials").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.conditions.length()").value(1))
                .andExpect(jsonPath("$.data.conditions[0].category").value("Ba via"))
                .andExpect(jsonPath("$.data.conditions[0].errorCode").value("E01"))
                .andExpect(jsonPath("$.data.conditions[0].resolved").value(false))
                .andExpect(jsonPath("$.data.conditions[0].files.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        long fileId = om.readTree(resp).path("data").path("conditions").get(0).path("files").get(0).path("fileId").asLong();
        byte[] served = mockMvc.perform(get("/mold-trial-cond-files/" + fileId).servletPath("/mold-trial-cond-files/" + fileId)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(png, served);
    }

    /** Tổng {@code fileCount} khai báo trong {@code conditions} lệch với số {@code conditionFiles} thực nhận → 400. */
    @Test
    void conditionsFileCountMismatch400() throws Exception {
        String conditions = "[{\"category\":\"Ba via\",\"fileCount\":2}]"; // khai 2 nhưng không gửi file nào
        mockMvc.perform(multipart("/molds/1/trials")
                        .param("type", "receive").param("conditions", conditions)
                        .servletPath("/molds/1/trials").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recordDeniedWithoutEdit() throws Exception {
        mockMvc.perform(multipart("/molds/1/trials").param("type", "receive").servletPath("/molds/1/trials")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    @Test
    void resolveConditionTogglesResolved() throws Exception {
        long condId = seedOneCondition();
        mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resolved").value(true));
        Short r = jdbc.queryForObject("SELECT resolved FROM mold_trial_conditions WHERE id=?", Short.class, condId);
        org.junit.jupiter.api.Assertions.assertEquals((short) 1, r);
        // toggle lại về chưa
        mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":false}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolved").value(false));
    }

    @Test
    void resolveConditionNotFound404() throws Exception {
        mockMvc.perform(patch("/mold-trial-conditions/999999").servletPath("/mold-trial-conditions/999999")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void resolveConditionDeniedWithoutEdit() throws Exception {
        mockMvc.perform(patch("/mold-trial-conditions/1").servletPath("/mold-trial-conditions/1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                        .header("Authorization", "Bearer " + noMoldPermission()))
                .andExpect(status().isForbidden());
    }

    /**
     * PATCH resolve nhận thêm {@code resolvedAt} (ngày FE nhập tay) — set khi tick, xóa (NULL)
     * khi bỏ tick. Verify cả JSON response lẫn cột DB (custom full update phải set NULL được,
     * KHÔNG dùng {@code updateByPrimaryKeySelective} — method đó bỏ qua field null).
     */
    @Test
    void resolveConditionSetsResolvedAt() throws Exception {
        long condId = seedOneCondition();
        mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true,\"resolvedAt\":\"2026-08-15\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resolved").value(true))
                .andExpect(jsonPath("$.data.resolvedAt").value(org.hamcrest.Matchers.startsWith("2026-08-15")));
        // bỏ tick → resolved_at null
        mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":false,\"resolvedAt\":null}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolved").value(false));
        Object ra = jdbc.queryForMap("SELECT resolved_at FROM mold_trial_conditions WHERE id=?", condId).get("resolved_at");
        org.junit.jupiter.api.Assertions.assertNull(ra, "resolved_at phải null sau khi bỏ tick");
    }

    /** Tick "đã giải quyết" nhưng không gửi {@code resolvedAt} → server mặc định hôm nay. */
    @Test
    void resolveTrueWithoutDateDefaultsToday() throws Exception {
        long condId = seedOneCondition();
        mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolvedAt").isNotEmpty());
    }

    /** Ghi nhận 1 trial kèm 1 "hiện trạng" (0 file, cho gọn) → trả {@code conditions[0].id}. */
    private long seedOneCondition() throws Exception {
        String conditions = "[{\"category\":\"Ba via\",\"description\":\"Via o canh khuon\","
                + "\"errorCode\":\"E01\",\"cause\":\"Ap luc cao\",\"fileCount\":0}]";
        String resp = mockMvc.perform(multipart("/molds/1/trials")
                        .param("type", "trial").param("result", "NG").param("conditions", conditions)
                        .servletPath("/molds/1/trials").header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(resp).path("data").path("conditions").get(0).path("id").asLong();
    }

    private ResultActions post(String type, String result, String defects) throws Exception {
        var req = multipart("/molds/1/trials").param("type", type).servletPath("/molds/1/trials")
                .header("Authorization", "Bearer " + admin());
        if (result != null) req.param("result", result);
        if (defects != null) req.param("defects", defects);
        return mockMvc.perform(req);
    }
}
