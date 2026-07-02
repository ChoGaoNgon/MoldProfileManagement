package vn.htmp.moldprofile.api.security.adapter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

@Component
public class EffectiveAuthorityResolverImpl implements EffectiveAuthorityResolver {

    private static final String ALL_CODES_KEY = "*";

    private final CustomUserPermissionMapper mapper;
    private final Cache<String, Set<String>> cache;

    public EffectiveAuthorityResolverImpl(
            CustomUserPermissionMapper mapper,
            @Value("${app.security.effective-authority.cache-ttl:30s}") Duration ttl,
            @Value("${app.security.effective-authority.cache-max-size:10000}") long maxSize) {
        this.mapper = mapper;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .build();
    }

    @Override
    public Set<String> resolve(String empCode) {
        return cache.get(empCode, k -> Set.copyOf(mapper.findEffectivePermissions(k)));
    }

    @Override
    public void invalidate(String empCode) {
        cache.invalidate(empCode);
    }

    @Override
    public void invalidateAll() {
        cache.invalidateAll();
    }

    @Override
    public Set<String> allPermissionCodes() {
        return cache.get(ALL_CODES_KEY, k -> Set.copyOf(mapper.findAllActivePermissionCodes()));
    }
}
