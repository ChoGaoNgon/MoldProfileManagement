package vn.htmp.moldprofile.api.security.adapter;

import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RoutePermissionPolicyImplIntegrationTest {

    @Autowired private RoutePermissionPolicy policy;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void seededRoute_returnsPermission() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/admin/users");
        assertThat(perm).contains("USER_READ");
    }

    @Test
    void unseededRoute_returnsEmpty() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/api/v1/unknown");
        assertThat(perm).isEmpty();
    }

    @Test
    void pathVariableMatchedByAntPattern() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/admin/users/42");
        assertThat(perm).contains("USER_READ");
    }

    @Test
    void refresh_picksUpNewRow() {
        jdbc.update("INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) " +
                    "VALUES ('GET', '/admin/dynamic-added', 1, 0, 0)");
        try {
            policy.refresh();
            assertThat(policy.requiredPermission(HttpMethod.GET, "/admin/dynamic-added")).contains("USER_READ");
        } finally {
            jdbc.update("DELETE FROM route_permissions WHERE path_pattern='/admin/dynamic-added'");
            policy.refresh();
        }
    }
}
