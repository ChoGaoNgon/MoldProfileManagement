package vn.htmp.moldprofile.api.security.adapter;

import vn.htmp.moldprofile.framework.constants.CacheNames;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import lombok.AllArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Effective = (role_perms ∪ direct_grants) − direct_denies, cache qua Spring Cache
 * (CacheConfig): TTL an toàn + evict chủ động từ business khi đổi quyền.
 * Key "*" (không phải empCode hợp lệ) chứa toàn bộ codes cho SUPERADMIN.
 */
@Component
@AllArgsConstructor
public class EffectiveAuthorityResolverImpl implements EffectiveAuthorityResolver {

    private static final String ALL_CODES_KEY = "*";

    private final CustomUserPermissionMapper mapper;

    @Override
    @Cacheable(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "#empCode")
    public Set<String> resolve(String empCode) {
        return Set.copyOf(mapper.findEffectivePermissions(empCode));
    }

    @Override
    @Cacheable(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "'" + ALL_CODES_KEY + "'")
    public Set<String> allPermissionCodes() {
        return Set.copyOf(mapper.findAllActivePermissionCodes());
    }

    @Override
    @CacheEvict(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "#empCode")
    public void invalidate(String empCode) {
        // Spring Cache evict qua annotation.
    }

    @Override
    @CacheEvict(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, allEntries = true)
    public void invalidateAll() {
        // Spring Cache evict qua annotation.
    }
}
