package vn.htmp.moldprofile.api.config;

import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Startup self-check: enumerate every controller endpoint exposed by Spring MVC and verify that
 * either (a) it is whitelisted as a public path or (b) {@link RoutePermissionPolicy} can resolve a
 * required permission for it. Routes that satisfy neither are reported.
 *
 * <p>Mirrors {@code SecurityModuleAutoConfiguration.DEFAULT_PUBLIC_PATHS} so the verifier's notion
 * of "public" matches the actual filter chain. The {@code app.security.public-paths} property is
 * unioned on top, matching the chain's {@code allPublicPaths(...)} logic.
 *
 * <p>Behaviour on missing entries is governed by
 * {@code app.security.route-permissions.fail-fast-on-missing} — fail in prod, warn in dev/test.
 */
@Slf4j
@Component
public class RoutePermissionCoverageVerifier implements ApplicationRunner {

    /**
     * Mirror of {@code SecurityModuleAutoConfiguration.DEFAULT_PUBLIC_PATHS}. Kept in sync manually:
     * the security module owns the chain-level whitelist; this verifier honours the same set so it
     * does not flag routes the chain already lets through.
     */
    private static final List<String> SECURITY_DEFAULT_PUBLIC_PATHS = List.of(
            "/auth/session",
            "/swagger-ui/**", "/swagger-ui.html",
            "/api-docs/**", "/api-docs.yaml", "/v3/api-docs/**",
            "/actuator/health"
    );

    /** Spring's built-in error dispatcher mapping — not a real controller, ignore. */
    private static final List<String> FRAMEWORK_PATHS = List.of("/error");

    private final RequestMappingHandlerMapping handlerMapping;
    private final RoutePermissionPolicy policy;
    private final AntPathMatcher matcher = new AntPathMatcher();

    private final List<String> publicPaths;
    private final boolean failFast;

    public RoutePermissionCoverageVerifier(
            // Use the MVC handler mapping, not the actuator's controllerEndpointHandlerMapping —
            // both beans are typed RequestMappingHandlerMapping when actuator is on the classpath.
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping,
            RoutePermissionPolicy policy,
            @Value("${app.security.public-paths:}") List<String> publicPaths,
            @Value("${app.security.route-permissions.fail-fast-on-missing:true}") boolean failFast) {
        this.handlerMapping = handlerMapping;
        this.policy = policy;
        List<String> all = new ArrayList<>();
        all.addAll(SECURITY_DEFAULT_PUBLIC_PATHS);
        all.addAll(FRAMEWORK_PATHS);
        if (publicPaths != null) {
            all.addAll(publicPaths);
        }
        this.publicPaths = all;
        this.failFast = failFast;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = new ArrayList<>();
        int total = 0;
        int publicCount = 0;

        for (var entry : handlerMapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = entry.getKey();
            Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
            if (methods.isEmpty()) {
                methods = EnumSet.allOf(RequestMethod.class);
            }

            Set<String> patterns = info.getPathPatternsCondition() != null
                    ? info.getPathPatternsCondition().getPatternValues()
                    : info.getPatternsCondition().getPatterns();

            for (RequestMethod m : methods) {
                for (String pattern : patterns) {
                    total++;
                    if (isPublic(pattern)) {
                        publicCount++;
                        continue;
                    }
                    if (policy.requiredPermission(HttpMethod.valueOf(m.name()), pattern).isEmpty()) {
                        missing.add(m + " " + pattern);
                    }
                }
            }
        }

        if (missing.isEmpty()) {
            log.info("RoutePermissionCoverageVerifier: {} routes verified, 0 missing, {} public",
                    total, publicCount);
            return;
        }

        String msg = String.format(
                "Routes missing route_permissions entry (%d):%n  %s",
                missing.size(), String.join("\n  ", missing));
        if (failFast) {
            throw new IllegalStateException(msg);
        }
        log.warn(msg);
    }

    private boolean isPublic(String pattern) {
        for (String p : publicPaths) {
            if (matcher.match(p, pattern)) {
                return true;
            }
        }
        return false;
    }

    // Exposed for tests / diagnostics.
    List<String> getEffectivePublicPaths() {
        return List.copyOf(publicPaths);
    }

    static List<String> defaultSecurityPublicPathsMirror() {
        return Arrays.asList(SECURITY_DEFAULT_PUBLIC_PATHS.toArray(new String[0]));
    }
}
