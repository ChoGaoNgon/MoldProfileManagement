package vn.htmp.moldprofile.security.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.htmp.moldprofile.framework.security.model.LoginInfo;
import vn.htmp.moldprofile.security.jwt.JwtPrincipal;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String RENEW_HEADER = "X-New-Access-Token";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenService tokenService;

    public JwtAuthenticationFilter(JwtTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length());
            try {
                JwtPrincipal principal = tokenService.parse(token);

                // Authorities intentionally empty here; DynamicAuthorizationFilter resolves
                // effective authorities per-request and re-sets the Authentication so
                // method security (@PreAuthorize) sees real GrantedAuthorities.
                // Principal is the JwtPrincipal object so DynamicAuthorizationFilter can read uid.
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());
                SecurityContextHolder.getContext().setAuthentication(auth);
                LoginInfo.set(new LoginInfo(principal.getEmpCode(), principal.getUsername(), principal.isSuperadmin()));

                tokenService.renewIfNeeded(token).ifPresent(t -> response.setHeader(RENEW_HEADER, t));
            } catch (JwtTokenService.InvalidTokenException ignored) {
                // leave context empty -> entry point returns 401
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
            LoginInfo.clear();
        }
    }
}
