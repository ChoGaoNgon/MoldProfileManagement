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

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    @Test
    void resolve_normalUser_returnsRolePerms() {
        Set<String> perms = resolver.resolve(2L);  // normal user, role USER → USER_READ
        assertThat(perms).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void invalidate_thenResolve_reflectsNewGrant() {
        Set<String> before = resolver.resolve(2L);
        assertThat(before).containsExactlyInAnyOrder("USER_READ");

        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (2, 2, 'GRANT', 0, 0)");
        resolver.invalidate(2L);

        Set<String> after = resolver.resolve(2L);
        assertThat(after).containsExactlyInAnyOrder("USER_READ", "USER_WRITE");
    }

    @Test
    void cacheHit_doesNotHitDb() {
        // Resolve once → cached
        resolver.resolve(2L);
        // Mutate DB directly (no invalidate) — cache should still return old value
        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (2, 2, 'GRANT', 0, 0)");
        Set<String> stillCached = resolver.resolve(2L);
        assertThat(stillCached).containsExactlyInAnyOrder("USER_READ");  // stale, proving cache hit
    }
}
