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

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldActivityLogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM activity_log WHERE code LIKE 'K_AL%'");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_AL%'");
    }

    private long createMold(String code) throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", code, "name", "Tên gốc", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        String resp = mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(resp).at("/data/moldId").asLong();
    }

    @Test
    void create_writesActivityRow() throws Exception {
        createMold("K_AL-1");
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT action, entity_type, code, summary, created_by, detail FROM activity_log WHERE code=?", "K_AL-1");
        assertThat(row.get("action")).isEqualTo("CREATE");
        assertThat(row.get("entity_type")).isEqualTo("MOLD");
        assertThat(row.get("created_by")).isEqualTo("HPM01");          // actor qua AuditInterceptor
        assertThat((String) row.get("summary")).contains("K_AL-1");
        assertThat((String) row.get("detail")).contains("\"code\"");   // snapshot JSON
    }

    @Test
    void update_writesDiffDetail() throws Exception {
        long id = createMold("K_AL-2");
        String body = om.writeValueAsString(Map.of(
                "code", "K_AL-2", "name", "Tên mới", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        mockMvc.perform(put("/molds/" + id).servletPath("/molds/" + id)
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT detail FROM activity_log WHERE code=? AND action='UPDATE'", "K_AL-2");
        assertThat(rows).hasSize(1);
        assertThat((String) rows.get(0).get("detail")).contains("name").contains("Tên mới");
    }

    @Test
    void delete_writesDeleteRow() throws Exception {
        long id = createMold("K_AL-3");
        mockMvc.perform(delete("/molds/" + id).servletPath("/molds/" + id)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM activity_log WHERE code=? AND action='DELETE'", Integer.class, "K_AL-3");
        assertThat(n).isEqualTo(1);
    }
}
