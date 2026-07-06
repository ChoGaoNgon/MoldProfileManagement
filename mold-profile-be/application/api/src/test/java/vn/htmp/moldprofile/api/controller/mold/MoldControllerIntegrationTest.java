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

import java.util.Map;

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
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_W%'");
    }

    // HPM01 = MOLD_ADMIN (full mold.*); HPM02 = MOLD_VIEWER (chỉ mold.view).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    private String viewer() {
        return tokenService.issue("HPM02", "Mold Viewer", false);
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
}
