package vn.htmp.moldprofile.api.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.port.GateUnavailableException;
import vn.htmp.moldprofile.security.port.MoldProfileAccessGate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fail-closed contract: when codien is unavailable (gate throws {@link GateUnavailableException}), the
 * bootstrap denies with 403 rather than surfacing a 500. The gate is mocked to throw.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SsoBootstrapGateFailureIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private MoldProfileAccessGate gate;

    private static String b64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static Cookie portalCookie(String sub, long uid, String role) {
        String jwt = b64("{\"alg\":\"HS256\"}") + "."
                + b64(String.format("{\"sub\":\"%s\",\"role\":\"%s\",\"uid\":%d}", sub, role, uid)) + ".sig";
        return new Cookie("access_token", jwt);
    }

    @Test
    void gateUnavailable_returns403() throws Exception {
        when(gate.hasMoldProfile(anyLong()))
                .thenThrow(new GateUnavailableException("codien down", new RuntimeException()));

        mockMvc.perform(get("/auth/session").servletPath("/auth/session")
                        .cookie(portalCookie("HP0002", 2, "USER")))
                .andExpect(status().isForbidden());
    }
}
