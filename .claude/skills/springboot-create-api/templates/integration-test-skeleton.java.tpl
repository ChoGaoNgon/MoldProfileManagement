package {{groupId}}.api.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class {{Entity}}ControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    // TODO: helper to acquire access token via POST /auth/login if security is enabled.
    // private String accessToken() throws Exception { ... }

    // {{TEST_BLOCK_INSERT_HERE}}
    // LLM: add 2 @Test methods per verb (happy + 1 negative). Example for Create:
    //
    // @Test
    // void create_happy_path_returns200() throws Exception {
    //     // TODO: prepare valid Create{{Entity}}Request payload
    //     String body = objectMapper.writeValueAsString(/* request */);
    //     mockMvc.perform(post("/api/v1/admin/{{entity_kebab}}")
    //                 // .header("Authorization", "Bearer " + accessToken())
    //                 .contentType(MediaType.APPLICATION_JSON).content(body))
    //             .andExpect(status().isOk())
    //             .andExpect(jsonPath("$.data.id").exists());
    // }
    //
    // @Test
    // void create_validation_failure_returns400() throws Exception {
    //     // TODO: payload missing required field
    //     mockMvc.perform(post("/api/v1/admin/{{entity_kebab}}")
    //                 .contentType(MediaType.APPLICATION_JSON).content("{}"))
    //             .andExpect(status().isBadRequest());
    // }
}
