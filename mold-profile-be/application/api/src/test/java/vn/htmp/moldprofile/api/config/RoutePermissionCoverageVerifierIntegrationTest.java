package vn.htmp.moldprofile.api.config;

import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThatCode;

@SpringBootTest
@ActiveProfiles("test")
class RoutePermissionCoverageVerifierIntegrationTest {

    @Autowired private RoutePermissionCoverageVerifier verifier;
    @Autowired private RoutePermissionPolicy policy;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void run_withFullSeed_doesNotThrow() {
        assertThatCode(() -> verifier.run(null)).doesNotThrowAnyException();
    }

    @Test
    void run_withMissingSeed_warnsButDoesNotThrowInDev() {
        // Test profile has fail-fast-on-missing=false → expect warn, not throw.
        Long deletedId = jdbc.queryForObject(
                "SELECT route_id FROM route_permissions WHERE path_pattern='/admin/route-permissions' AND http_method='GET' LIMIT 1",
                Long.class);
        jdbc.update("DELETE FROM route_permissions WHERE route_id=?", deletedId);
        policy.refresh();
        try {
            assertThatCode(() -> verifier.run(null)).doesNotThrowAnyException();
        } finally {
            // Restore — keep state for sibling tests in the suite.
            jdbc.update("INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) "
                    + "VALUES ('GET', '/admin/route-permissions', 3, 'system', 'system')");
            policy.refresh();
        }
    }
}
