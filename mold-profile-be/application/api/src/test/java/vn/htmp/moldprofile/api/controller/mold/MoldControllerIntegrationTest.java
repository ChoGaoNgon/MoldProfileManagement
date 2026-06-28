package vn.htmp.moldprofile.api.controller.mold;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;

    private String admin() {
        return tokenService.issue("HP0001", "Admin Test", false);
    }

    private String viewer() {
        return tokenService.issue("HP0002", "Normal Test", false);
    }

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
    void viewer_with_mold_view_can_read() throws Exception {
        mockMvc.perform(get("/molds").servletPath("/molds")
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isOk());
    }
}
