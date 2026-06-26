package vn.htmp.moldprofile.security.jwt;

import vn.htmp.moldprofile.security.config.SecurityModuleProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenServiceTest {

    private JwtTokenService service;

    @BeforeEach
    void setUp() {
        SecurityModuleProperties props = new SecurityModuleProperties();
        props.getJwt().setSecret("01234567890123456789012345678901234567890123456789"); // >= 32 bytes
        props.getJwt().setExpiration(Duration.ofMinutes(30));
        props.getJwt().setRenewWindow(Duration.ofMinutes(3));
        service = new JwtTokenService(props);
    }

    @Test
    void issueThenParse_roundTrips() {
        String token = service.issue("HP0001", "admin", false);
        JwtPrincipal p = service.parse(token);
        assertThat(p.getEmpCode()).isEqualTo("HP0001");
        assertThat(p.getUsername()).isEqualTo("admin");
        assertThat(p.isSuperadmin()).isFalse();
    }

    @Test
    void issueSuperadmin_parsesSuperadminFlag() {
        String token = service.issue("HP9999", "boss", true);
        assertThat(service.parse(token).isSuperadmin()).isTrue();
    }

    @Test
    void parse_invalidToken_throws() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.parse("not.a.jwt"))
                .isInstanceOf(JwtTokenService.InvalidTokenException.class);
    }

    @Test
    void renewIfNeeded_returnsNewTokenOnlyWhenWithinWindow() {
        // token already inside the renew window (1 min left, window is 3 min)
        String almostExpired = service.issueWithTtl("HP0001", "admin", false, Duration.ofMinutes(1));
        assertThat(service.renewIfNeeded(almostExpired)).isPresent();

        String fresh = service.issue("HP0001", "admin", false);
        assertThat(service.renewIfNeeded(fresh)).isEmpty();
    }
}
