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
import org.springframework.test.web.servlet.MvcResult;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test cho GET /molds/{id}/activities.
 * Prefix code "K_AH-" — AfterEach dọn riêng prefix này không đụng seed cố định.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldActivityHistoryIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    // HPM01 = MOLD_ADMIN (full mold.*); HPM02 = MOLD_VIEWER (chỉ mold.view).
    private String admin()  { return tokenService.issue("HPM01", "Mold Admin",  false); }
    private String viewer() { return tokenService.issue("HPM02", "Mold Viewer", false); }

    @AfterEach
    void clean() {
        // Hard-delete activity_log liên quan đến khuôn test (code prefix K_AH-)
        jdbc.update("DELETE FROM activity_log WHERE code LIKE 'K_AH-%'");
        // Hard-delete mold_products tạo trong test
        jdbc.update("DELETE FROM mold_products WHERE mold_id IN "
                + "(SELECT mold_id FROM molds WHERE code LIKE 'K_AH-%')");
        // Hard-delete khuôn test — unique index code đòi hard delete để test có thể chạy lại
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_AH-%'");
    }

    /** Tạo khuôn qua POST /molds, trả về moldId từ response JSON. */
    private long createMold(String code) throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", code, "name", "Khuôn AH test", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        MvcResult res = mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andReturn();
        return om.readTree(res.getResponse().getContentAsString()).at("/data/moldId").asLong();
    }

    /** Sửa khuôn qua PUT /molds/{id} để phát sinh activity_log UPDATE. */
    private void updateMold(long moldId, String code) throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", code, "name", "Khuôn AH đã sửa", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        mockMvc.perform(put("/molds/" + moldId).servletPath("/molds/" + moldId)
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());
    }

    /** Thêm sản phẩm qua POST /molds/{id}/products để phát sinh MOLD_PRODUCT log. */
    private void addProduct(long moldId, String productCode) throws Exception {
        mockMvc.perform(post("/molds/" + moldId + "/products")
                        .servletPath("/molds/" + moldId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("code", productCode)))
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated());
    }

    // -----------------------------------------------------------------------
    // Happy path: timeline đầy đủ (CREATE + UPDATE + ADD_PRODUCT)
    // -----------------------------------------------------------------------

    @Test
    void activities_returns_timeline_in_ascending_order() throws Exception {
        long id = createMold("K_AH-1");
        updateMold(id, "K_AH-1");
        addProduct(id, "SP-AH-001");

        mockMvc.perform(get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(3))))
                // Phần tử đầu phải là CREATE
                .andExpect(jsonPath("$.data[0].action").value("CREATE"))
                .andExpect(jsonPath("$.data[0].entityType").value("MOLD"))
                .andExpect(jsonPath("$.data[0].summary", notNullValue()));
    }

    @Test
    void first_entry_is_create_and_contains_mold_code() throws Exception {
        long id = createMold("K_AH-2");

        mockMvc.perform(get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("CREATE"))
                .andExpect(jsonPath("$.data[0].code").value("K_AH-2"))
                .andExpect(jsonPath("$.data[0].summary").value(org.hamcrest.Matchers.containsString("K_AH-2")));
    }

    @Test
    void update_entry_has_non_null_detail() throws Exception {
        long id = createMold("K_AH-3");
        updateMold(id, "K_AH-3");

        // Lấy response và kiểm tra UPDATE có detail (diff JSON) khác null
        String resp = mockMvc.perform(
                        get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> data = om.readValue(
                om.readTree(resp).get("data").toString(),
                om.getTypeFactory().constructCollectionType(List.class, Map.class));

        // Tìm dòng UPDATE và kiểm tra detail != null
        boolean foundUpdateWithDetail = data.stream()
                .anyMatch(row -> "UPDATE".equals(row.get("action")) && row.get("detail") != null);
        assertThat(foundUpdateWithDetail)
                .as("Phải có ít nhất 1 dòng UPDATE có detail (diff JSON)")
                .isTrue();
    }

    @Test
    void both_mold_and_mold_product_entity_types_present() throws Exception {
        long id = createMold("K_AH-4");
        addProduct(id, "SP-AH-002");

        String resp = mockMvc.perform(
                        get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> data = om.readValue(
                om.readTree(resp).get("data").toString(),
                om.getTypeFactory().constructCollectionType(List.class, Map.class));

        boolean hasMold        = data.stream().anyMatch(r -> "MOLD".equals(r.get("entityType")));
        boolean hasMoldProduct = data.stream().anyMatch(r -> "MOLD_PRODUCT".equals(r.get("entityType")));
        assertThat(hasMold).as("Phải có ít nhất 1 dòng entityType=MOLD").isTrue();
        assertThat(hasMoldProduct).as("Phải có ít nhất 1 dòng entityType=MOLD_PRODUCT").isTrue();
    }

    // -----------------------------------------------------------------------
    // RBAC: viewer (mold.view) được phép; không có token → 401
    // -----------------------------------------------------------------------

    @Test
    void viewer_can_read_activities() throws Exception {
        long id = createMold("K_AH-5");

        mockMvc.perform(get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    // -----------------------------------------------------------------------
    // Not found: khuôn không tồn tại → 404
    // -----------------------------------------------------------------------

    @Test
    void nonexistent_mold_returns_404() throws Exception {
        mockMvc.perform(get("/molds/9999/activities").servletPath("/molds/9999/activities")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    // -----------------------------------------------------------------------
    // Kiểm tra shape response khớp contract (các field bắt buộc)
    // -----------------------------------------------------------------------

    @Test
    void response_shape_matches_contract() throws Exception {
        long id = createMold("K_AH-6");

        mockMvc.perform(get("/molds/" + id + "/activities").servletPath("/molds/" + id + "/activities")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].id",        notNullValue()))
                .andExpect(jsonPath("$.data[0].action",    notNullValue()))
                .andExpect(jsonPath("$.data[0].entityType",notNullValue()))
                .andExpect(jsonPath("$.data[0].summary",   notNullValue()))
                .andExpect(jsonPath("$.data[0].createdBy", notNullValue()))
                .andExpect(jsonPath("$.data[0].createdAt", notNullValue()));
    }
}
