package vn.htmp.moldprofile.api.security.adapter;

import jakarta.annotation.PostConstruct;
import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;
import vn.htmp.moldprofile.framework.constants.HttpMethods;
import vn.htmp.moldprofile.persistence.dao.custom.CustomRoutePermissionMapper;
import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * In-memory cache of route_permissions, refreshed on a fixed delay.
 * Lookup uses {@link AntPathMatcher} so seeded patterns like
 * {@code /admin/users/{userId}} match concrete URIs and Spring's
 * pattern comparator picks the most-specific match on conflict.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoutePermissionPolicyImpl implements RoutePermissionPolicy {

    private final CustomRoutePermissionMapper customRoutePermissionMapper;
    private final AntPathMatcher matcher = new AntPathMatcher();

    private volatile List<RouteEntry> cache = List.of();

    record RouteEntry(String method, String pattern, String permCode) {}

    @PostConstruct
    public void init() {
        refresh();
    }

    @Scheduled(
            fixedDelayString = "${app.security.route-permissions.refresh-interval-seconds:60}",
            timeUnit = TimeUnit.SECONDS)
    @Override
    public void refresh() {
        try {
            List<RoutePermissionWithCode> rows = customRoutePermissionMapper.findAllWithPermissionCode(null, null);
            List<RouteEntry> fresh = new ArrayList<>(rows.size());
            for (RoutePermissionWithCode row : rows) {
                fresh.add(new RouteEntry(row.getHttpMethod(), row.getPathPattern(), row.getPermissionCode()));
            }
            fresh.sort(Comparator.comparingInt((RouteEntry r) -> r.pattern.length()).reversed());
            this.cache = fresh;
            log.debug("route_permissions refreshed: {} rows", fresh.size());
        } catch (Exception e) {
            log.error("route_permissions refresh failed, keeping previous snapshot", e);
        }
    }

    @Override
    public Optional<String> requiredPermission(HttpMethod method, String uri) {
        String m = method.name();
        List<RouteEntry> matched = new ArrayList<>();
        for (RouteEntry r : cache) {
            if ((HttpMethods.WILDCARD.equals(r.method) || r.method.equalsIgnoreCase(m)) && matcher.match(r.pattern, uri)) {
                matched.add(r);
            }
        }
        if (matched.isEmpty()) {
            return Optional.empty();
        }
        matched.sort((a, b) -> matcher.getPatternComparator(uri).compare(a.pattern, b.pattern));
        return Optional.of(matched.get(0).permCode);
    }
}
