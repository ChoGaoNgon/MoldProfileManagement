package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.framework.constants.CacheNames;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EffectiveAuthorityCacheIntegrationTest {

    @Autowired private EffectiveAuthorityResolver resolver;
    @Autowired private CacheManager cacheManager;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    @Test
    void resolveCachesUnderSpringCache_andEvictTakesEffectImmediately() {
        resolver.invalidateAll();
        assertThat(resolver.resolve("HP0002")).doesNotContain("mold.view");
        // Cache Spring phải có entry
        assertThat(cacheManager.getCache(CacheNames.EFFECTIVE_AUTHORITIES).get("HP0002")).isNotNull();

        // Grant thẳng DB — resolve vẫn trả bản cache (chưa evict)
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) "
                + "VALUES ('HP0002', 4, 'GRANT', 'test', 'test')");
        assertThat(resolver.resolve("HP0002")).doesNotContain("mold.view");

        // Evict → thấy ngay, không chờ TTL
        resolver.invalidate("HP0002");
        assertThat(resolver.resolve("HP0002")).contains("mold.view");
    }
}
