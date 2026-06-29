package vn.htmp.moldprofile.api.controller.masterdata;

import com.fasterxml.jackson.databind.JsonNode;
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

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test cho MasterDataController (CRUD master_data, gated master.manage).
 *
 * <p>Users (seed data.sql):
 * HPMM01 = MASTER_MGR — có master.manage.
 * HPD01  = DOC_ADMIN  — có document.*, KHÔNG có master.manage.</p>
 *
 * <p>Seed master_data: MOLD(id=1), QC(id=2), STANDARD(id=3) — sequence restart ở 100.</p>
 *
 * <p>Cleanup @AfterEach: hard-delete master_data WHERE id >= 100 (giữ seed 1-3 nguyên vẹn).</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MasterDataControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /** Hard-delete test-created entries (id >= 100); giữ seed (id 1-3). */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM master_data WHERE id >= 100");
    }

    /** HPMM01 = MASTER_MGR — có master.manage. */
    private String masterMgr() {
        return tokenService.issue("HPMM01", "Master Mgr", false);
    }

    /** HPD01 = DOC_ADMIN — document.*, KHÔNG có master.manage. */
    private String docAdmin() {
        return tokenService.issue("HPD01", "Doc Admin", false);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 1: HPMM01 GET /master-data/documentCategory → 200 + ít nhất 3 seed items
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void list_masterMgr_returns200_atLeast3SeedItems() throws Exception {
        String body = mockMvc.perform(
                        get("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andReturn().getResponse().getContentAsString();

        JsonNode data = om.readTree(body).get("data");
        assertThat(data.size()).describedAs("Phải có ít nhất 3 seed items").isGreaterThanOrEqualTo(3);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 2: HPMM01 POST → 201 + item mới; list thấy entry
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_masterMgr_returns201_itemVisible() throws Exception {
        String json = "{\"value\":\"TEST_CREATE\",\"label\":\"Tạo mới test\"}";

        String body = mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode item = om.readTree(body);
        assertThat(item.get("value").asText()).isEqualTo("TEST_CREATE");
        assertThat(item.get("label").asText()).isEqualTo("Tạo mới test");
        assertThat(item.get("id").asLong()).isPositive();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 3: HPMM01 PUT /master-data/documentCategory/{id} → 204
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void update_masterMgr_returns204() throws Exception {
        // Tạo item trước
        String createBody = mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":\"TEST_UPDATE\"}")
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = om.readTree(createBody).get("id").asLong();

        // Cập nhật label
        mockMvc.perform(
                        put("/master-data/documentCategory/" + id)
                                .servletPath("/master-data/documentCategory/" + id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"label\":\"Nhãn mới sau update\"}")
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isNoContent());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 4: HPMM01 DELETE → 204; list không còn entry (soft-delete)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void delete_masterMgr_returns204_entryGone() throws Exception {
        // Tạo item
        String createBody = mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":\"TEST_DELETE\"}")
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = om.readTree(createBody).get("id").asLong();

        // Xóa mềm → 204
        mockMvc.perform(
                        delete("/master-data/documentCategory/" + id)
                                .servletPath("/master-data/documentCategory/" + id)
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isNoContent());

        // List: entry bị soft-delete không xuất hiện
        String listBody = mockMvc.perform(
                        get("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .header("Authorization", "Bearer " + masterMgr()))
                .andReturn().getResponse().getContentAsString();

        JsonNode data = om.readTree(listBody).get("data");
        boolean found = false;
        for (JsonNode it : data) {
            if (it.get("id").asLong() == id) { found = true; break; }
        }
        assertThat(found).describedAs("Entry đã xóa mềm không được xuất hiện trong list").isFalse();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 5 (RBAC): HPD01 (không có master.manage) → 403 trên mọi route
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void noMasterManage_returns403OnAllRoutes() throws Exception {
        // GET list
        mockMvc.perform(
                        get("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .header("Authorization", "Bearer " + docAdmin()))
                .andExpect(status().isForbidden());

        // POST create
        mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":\"UNAUTHORIZED\"}")
                                .header("Authorization", "Bearer " + docAdmin()))
                .andExpect(status().isForbidden());

        // PUT update (dùng seed id=1 để không cần tạo mới)
        mockMvc.perform(
                        put("/master-data/documentCategory/1")
                                .servletPath("/master-data/documentCategory/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"label\":\"Hack\"}")
                                .header("Authorization", "Bearer " + docAdmin()))
                .andExpect(status().isForbidden());

        // DELETE (dùng seed id=1)
        mockMvc.perform(
                        delete("/master-data/documentCategory/1")
                                .servletPath("/master-data/documentCategory/1")
                                .header("Authorization", "Bearer " + docAdmin()))
                .andExpect(status().isForbidden());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 6: tạo trùng value → 409 Conflict
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_duplicateValue_returns409() throws Exception {
        String json = "{\"value\":\"DUP_VALUE\"}";

        // Lần 1 → 201 Created
        mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isCreated());

        // Lần 2 cùng value → 409 Conflict
        mockMvc.perform(
                        post("/master-data/documentCategory")
                                .servletPath("/master-data/documentCategory")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                                .header("Authorization", "Bearer " + masterMgr()))
                .andExpect(status().isConflict());
    }
}
