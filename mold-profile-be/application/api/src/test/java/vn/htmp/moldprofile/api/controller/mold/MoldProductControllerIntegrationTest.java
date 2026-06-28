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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldProductControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /**
     * Hard-delete sản phẩm test tạo sau mỗi ca — giữ nguyên seed SP-001/SP-002.
     * Unique index (mold_id, code) không phân biệt del_flag → phải xóa cứng để test
     * có thể chạy lại nhiều lần không bị UNIQUE constraint.
     */
    @AfterEach
    void cleanTestProducts() {
        jdbc.update("DELETE FROM mold_products WHERE code NOT IN ('SP-001', 'SP-002')");
        // Thao tác SP nay cũng ghi activity_log → dọn để test chạy lại sạch.
        jdbc.update("DELETE FROM activity_log WHERE entity_type = 'MOLD_PRODUCT'");
    }

    // HPM01 = MOLD_ADMIN (full mold.*); HPM02 = MOLD_VIEWER (chỉ mold.view).
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    private String viewer() {
        return tokenService.issue("HPM02", "Mold Viewer", false);
    }

    // ---------- GET /molds/{id}/products ----------

    @Test
    void list_returns_seeded_products() throws Exception {
        mockMvc.perform(get("/molds/1/products").servletPath("/molds/1/products")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", containsInAnyOrder("SP-001", "SP-002")));
    }

    // ---------- POST /molds/{id}/products ----------

    @Test
    void add_product_then_list_shows_it() throws Exception {
        String body = om.writeValueAsString(Map.of("code", "SP-003"));

        // 201 khi thêm mới
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        // List phải chứa SP-003 sau khi thêm
        mockMvc.perform(get("/molds/1/products").servletPath("/molds/1/products")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", containsInAnyOrder("SP-001", "SP-002", "SP-003")));
    }

    @Test
    void add_duplicate_active_code_returns_409() throws Exception {
        String body = om.writeValueAsString(Map.of("code", "SP-003"));

        // Lần 1: thêm thành công
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        // Lần 2: trùng code đang active → 409
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());
    }

    @Test
    void add_empty_code_returns_400() throws Exception {
        String body = om.writeValueAsString(Map.of("code", ""));

        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void add_to_nonexistent_mold_returns_404() throws Exception {
        String body = om.writeValueAsString(Map.of("code", "SP-003"));

        mockMvc.perform(post("/molds/9999/products").servletPath("/molds/9999/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    // ---------- DELETE /molds/{id}/products/{code} ----------

    @Test
    void delete_product_then_list_excludes_it() throws Exception {
        // Tạo SP-003 trước
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("code", "SP-003")))
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        // Xóa SP-003 → 204
        mockMvc.perform(delete("/molds/1/products/SP-003").servletPath("/molds/1/products/SP-003")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // List không còn SP-003
        mockMvc.perform(get("/molds/1/products").servletPath("/molds/1/products")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", containsInAnyOrder("SP-001", "SP-002")))
                .andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void delete_nonexistent_code_returns_404() throws Exception {
        mockMvc.perform(delete("/molds/1/products/KHONG-TON-TAI").servletPath("/molds/1/products/KHONG-TON-TAI")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /molds/{id}/overview ----------

    @Test
    void overview_returns_mold_code_and_products() throws Exception {
        mockMvc.perform(get("/molds/1/overview").servletPath("/molds/1/overview")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("K_TEST-001"))
                .andExpect(jsonPath("$.data.products").isArray())
                .andExpect(jsonPath("$.data.products.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));
    }

    // ---------- Activity log (nhật ký hoạt động) ----------

    @Test
    void add_and_remove_product_write_activity_log() throws Exception {
        // Thêm SP → 1 dòng activity_log CREATE / MOLD_PRODUCT
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("code", "SP-LOG")))
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());

        Map<String, Object> addRow = jdbc.queryForMap(
                "SELECT action, entity_type, mold_id, summary, created_by FROM activity_log "
                        + "WHERE entity_type='MOLD_PRODUCT' AND code=? AND action='CREATE'", "SP-LOG");
        assertThat(addRow.get("action")).isEqualTo("CREATE");
        assertThat(addRow.get("entity_type")).isEqualTo("MOLD_PRODUCT");
        assertThat(((Number) addRow.get("mold_id")).longValue()).isEqualTo(1L);
        assertThat(addRow.get("created_by")).isEqualTo("HPM01");        // actor qua AuditInterceptor
        assertThat((String) addRow.get("summary")).contains("SP-LOG");

        // Xóa SP → 1 dòng activity_log DELETE / MOLD_PRODUCT
        mockMvc.perform(delete("/molds/1/products/SP-LOG").servletPath("/molds/1/products/SP-LOG")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        Integer del = jdbc.queryForObject(
                "SELECT COUNT(*) FROM activity_log WHERE entity_type='MOLD_PRODUCT' AND code=? AND action='DELETE'",
                Integer.class, "SP-LOG");
        assertThat(del).isEqualTo(1);
    }

    // ---------- RBAC ----------

    @Test
    void viewer_cannot_add_product() throws Exception {
        String body = om.writeValueAsString(Map.of("code", "SP-003"));

        // Viewer chỉ có mold.view → POST /molds/{id}/products cần mold.edit → 403
        mockMvc.perform(post("/molds/1/products").servletPath("/molds/1/products")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());
    }
}
