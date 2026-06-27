package vn.htmp.moldprofile.api.security.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.security.port.PortalIdentity;
import vn.htmp.moldprofile.security.port.PortalTokenReader;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * Reads the portal {@code access_token} cookie and decodes its JWT payload WITHOUT verifying the
 * signature (the portal's signing key is not available to us). The decoded identity is only an input
 * to the codien gate + local RBAC, which are the actual authorization boundary. Any missing or
 * malformed token yields {@link Optional#empty()}.
 */
@Slf4j
@Component
public class PortalCookieTokenReader implements PortalTokenReader {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final String cookieName;

    /** Default constructor used by tests; cookie name defaults to {@code access_token}. */
    public PortalCookieTokenReader() {
        this("access_token");
    }

    @Autowired
    public PortalCookieTokenReader(@Value("${app.portal.cookie-name:access_token}") String cookieName) {
        this.cookieName = cookieName;
    }

    @Override
    public Optional<PortalIdentity> read(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                return decode(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    private Optional<PortalIdentity> decode(String jwt) {
        if (jwt == null || jwt.isBlank()) {
            return Optional.empty();
        }
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) {
                return Optional.empty();
            }
            byte[] payload = URL_DECODER.decode(parts[1]);
            JsonNode node = MAPPER.readTree(new String(payload, StandardCharsets.UTF_8));
            JsonNode sub = node.get("sub");
            JsonNode uid = node.get("uid");
            JsonNode role = node.get("role");
            if (sub == null || uid == null) {
                return Optional.empty();
            }
            return Optional.of(new PortalIdentity(
                    sub.asText(),
                    uid.asLong(),
                    role != null ? role.asText() : null));
        } catch (Exception ex) {
            // Malformed/non-JSON payload, bad base64, etc. — treat as no identity (caller -> 401).
            log.debug("Failed to decode portal cookie: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
