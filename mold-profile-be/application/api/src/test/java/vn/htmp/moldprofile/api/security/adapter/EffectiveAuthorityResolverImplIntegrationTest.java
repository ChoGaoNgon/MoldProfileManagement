package vn.htmp.moldprofile.api.security.adapter;

import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EffectiveAuthorityResolverImplIntegrationTest {

    @Autowired private EffectiveAuthorityResolver resolver;
    @Autowired private JdbcTemplate jdbc;

    private static final String NORMAL = "HP0002"; // role USER → USER_READ

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    @Test
    void resolve_normalUser_returnsRolePerms() {
        Set<String> perms = resolver.resolve(NORMAL);
        assertThat(perms).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void invalidate_thenResolve_reflectsNewGrant() {
        Set<String> before = resolver.resolve(NORMAL);
        assertThat(before).containsExactlyInAnyOrder("USER_READ");

        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
                    "VALUES ('HP0002', 2, 'GRANT', 'system', 'system')");
        resolver.invalidate(NORMAL);

        Set<String> after = resolver.resolve(NORMAL);
        assertThat(after).containsExactlyInAnyOrder("USER_READ", "USER_WRITE");
    }

    @Test
    void cacheHit_doesNotHitDb() {
        // Resolve once → cached
        resolver.resolve(NORMAL);
        // Mutate DB directly (no invalidate) — cache should still return old value
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
                    "VALUES ('HP0002', 2, 'GRANT', 'system', 'system')");
        Set<String> stillCached = resolver.resolve(NORMAL);
        assertThat(stillCached).containsExactlyInAnyOrder("USER_READ");  // stale, proving cache hit
    }
}
