package vn.htmp.moldprofile.security.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.htmp.moldprofile.security.jwt.JwtPrincipal;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Per-request authorization gate driven by {@link RoutePermissionPolicy} (route → required permission)
 * and {@link EffectiveAuthorityResolver} (user → effective permission codes). Runs immediately after
 * {@link JwtAuthenticationFilter}; public paths bypass the gate, missing authn surfaces a 401 via
 * the supplied {@link AuthenticationEntryPoint}, and any other denial writes a 403 via the supplied
 * {@link AccessDeniedHandler} — handlers are invoked directly so the response is produced without
 * relying on Spring Security's downstream exception translation.
 *
 * <p>Uses {@link HttpServletRequest#getServletPath()} for matching so seeded patterns are written
 * relative to the app context-path (e.g. {@code /admin/users} matches under context {@code /api/v1/}).
 */
@Slf4j
public class DynamicAuthorizationFilter extends OncePerRequestFilter {

    private final RoutePermissionPolicy policy;
    private final EffectiveAuthorityResolver resolver;
    private final RequestMatcher publicPathsMatcher;
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final AccessDeniedHandler accessDeniedHandler;

    public DynamicAuthorizationFilter(RoutePermissionPolicy policy,
                                      EffectiveAuthorityResolver resolver,
                                      RequestMatcher publicPathsMatcher,
                                      AuthenticationEntryPoint authenticationEntryPoint,
                                      AccessDeniedHandler accessDeniedHandler) {
        this.policy = policy;
        this.resolver = resolver;
        this.publicPathsMatcher = publicPathsMatcher;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        if (publicPathsMatcher.matches(req)) {
            chain.doFilter(req, res);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            AuthenticationException ex =
                    new AuthenticationCredentialsNotFoundException("Authentication required");
            authenticationEntryPoint.commence(req, res, ex);
            return;
        }

        // SUPERADMIN (portal role) bypasses route lookup; still needs authorities so
        // @PreAuthorize passes -> grant every active permission code.
        boolean superadmin = (auth.getPrincipal() instanceof JwtPrincipal sp) && sp.isSuperadmin();
        if (superadmin) {
            applyAuthorities(auth, resolver.allPermissionCodes());
            chain.doFilter(req, res);
            return;
        }

        String lookupPath = req.getServletPath();
        if (lookupPath == null || lookupPath.isEmpty()) {
            // Fallback when servlet path is not set (some test harnesses); strip context-path if present.
            String uri = req.getRequestURI();
            String ctx = req.getContextPath();
            lookupPath = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
        }

        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        Optional<String> required = policy.requiredPermission(method, lookupPath);
        if (required.isEmpty()) {
            log.debug("Route not registered in route_permissions: {} {}", method, lookupPath);
            accessDeniedHandler.handle(req, res,
                    new AccessDeniedException("Route not registered: " + method + " " + lookupPath));
            return;
        }

        String empCode = (auth.getPrincipal() instanceof JwtPrincipal p) ? p.getEmpCode() : null;
        if (empCode == null) {
            accessDeniedHandler.handle(req, res,
                    new AccessDeniedException("Unexpected principal type"));
            return;
        }

        Set<String> effective = resolver.resolve(empCode);
        if (!effective.contains(required.get())) {
            log.debug("User {} missing permission {} for {} {}", empCode, required.get(), method, lookupPath);
            accessDeniedHandler.handle(req, res,
                    new AccessDeniedException("Missing permission: " + required.get()));
            return;
        }

        // Nạp effective codes làm GrantedAuthority để method security (@PreAuthorize)
        // hoạt động như lớp sàn cứng thứ 2 (defense in depth với route_permissions).
        applyAuthorities(auth, effective);
        chain.doFilter(req, res);
    }

    private void applyAuthorities(Authentication auth, Set<String> codes) {
        var granted = codes.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());
        var enriched = new UsernamePasswordAuthenticationToken(
                auth.getPrincipal(), auth.getCredentials(), granted);
        SecurityContextHolder.getContext().setAuthentication(enriched);
    }
}
