package vn.htmp.moldprofile.api.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import vn.htmp.moldprofile.framework.constants.CacheNames;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Spring Cache (Caffeine) cho effectiveAuthorities: TTL là lưới an toàn,
 * evict chủ động khi đổi quyền để hiệu lực tức thì. Caffeine cục bộ từng
 * instance — deploy 1 instance (Compose) đúng; multi-instance cần Redis (ngoài scope).
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            @Value("${app.security.effective-authority.cache-ttl:30s}") Duration ttl,
            @Value("${app.security.effective-authority.cache-max-size:10000}") long maxSize) {
        CaffeineCacheManager manager = new CaffeineCacheManager(CacheNames.EFFECTIVE_AUTHORITIES);
        manager.setCaffeine(Caffeine.newBuilder().expireAfterWrite(ttl).maximumSize(maxSize));
        return manager;
    }
}
