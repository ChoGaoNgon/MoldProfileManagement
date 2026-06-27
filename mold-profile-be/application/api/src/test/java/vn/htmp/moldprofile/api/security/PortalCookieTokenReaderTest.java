package vn.htmp.moldprofile.api.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import vn.htmp.moldprofile.api.security.adapter.PortalCookieTokenReader;
import vn.htmp.moldprofile.security.port.PortalIdentity;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class PortalCookieTokenReaderTest {

    private static String base64Url(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static String fakeJwt(String payloadJson) {
        return base64Url("{\"alg\":\"HS256\"}") + "." + base64Url(payloadJson) + ".sig";
    }

    @Test
    void decodesCookieWithoutVerifying() {
        String jwt = fakeJwt("{\"sub\":\"HP4667\",\"role\":\"SUPERADMIN\",\"uid\":6925}");
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setCookies(new Cookie("access_token", jwt));

        PortalIdentity id = new PortalCookieTokenReader().read(req).orElseThrow();

        assertThat(id.maNV()).isEqualTo("HP4667");
        assertThat(id.uid()).isEqualTo(6925L);
        assertThat(id.role()).isEqualTo("SUPERADMIN");
    }

    @Test
    void noCookie_returnsEmpty() {
        assertThat(new PortalCookieTokenReader().read(new MockHttpServletRequest())).isEmpty();
    }

    @Test
    void malformedToken_returnsEmpty() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setCookies(new Cookie("access_token", "not-a-jwt"));
        assertThat(new PortalCookieTokenReader().read(req)).isEmpty();
    }

    @Test
    void wrongCookieName_returnsEmpty() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setCookies(new Cookie("other", fakeJwt("{\"sub\":\"HP1\",\"uid\":1}")));
        assertThat(new PortalCookieTokenReader().read(req)).isEmpty();
    }
}
