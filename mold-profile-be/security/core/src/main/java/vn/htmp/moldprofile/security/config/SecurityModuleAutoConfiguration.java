package vn.htmp.moldprofile.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import vn.htmp.moldprofile.security.web.DynamicAuthorizationFilter;
import vn.htmp.moldprofile.security.web.JwtAuthenticationFilter;
import vn.htmp.moldprofile.security.web.RestAccessDeniedHandler;
import vn.htmp.moldprofile.security.web.RestAuthenticationEntryPoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.ArrayList;
import java.util.List;

// Register this module's SecurityFilterChain BEFORE the auto-configs that provide competing chains
// (Boot's default web security AND actuator's management security — both @ConditionalOnMissingBean(
// SecurityFilterChain.class)) so they back off. Without this, auto-config ordering falls back to
// alphabetical FQN: a root package sorting after "org.springframework" (e.g. "vn.*") lets a Boot/actuator
// deny-all chain win and silently disables JWT + RBAC. Actuator class referenced by name to avoid a
// compile-time dependency on spring-boot-actuator from this module.
@AutoConfigureBefore(value = SecurityAutoConfiguration.class,
        name = "org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration")
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "app.security", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(SecurityModuleProperties.class)
@EnableMethodSecurity
public class SecurityModuleAutoConfiguration {
    // @AutoConfiguration (not @Configuration) so Boot's AutoConfigurationExcludeFilter
    // keeps the app's broad scanBasePackages="vn.htmp.moldprofile" from registering it twice.

    private static final String[] DEFAULT_PUBLIC_PATHS = {
            // Portal SSO bootstrap: public so an unauthenticated request can exchange the portal
            // cookie for a local JWT. Replaces the removed password-login endpoint (/auth/login).
            "/auth/session", "/swagger-ui/**", "/swagger-ui.html",
            "/api-docs/**", "/api-docs.yaml", "/v3/api-docs/**", "/actuator/health"
    };

    @Bean
    @ConditionalOnMissingBean
    public JwtTokenService jwtTokenService(SecurityModuleProperties props) {
        return new JwtTokenService(props);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationEntryPoint restAuthenticationEntryPoint(ObjectMapper objectMapper) {
        return new RestAuthenticationEntryPoint(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public AccessDeniedHandler restAccessDeniedHandler(ObjectMapper objectMapper) {
        return new RestAccessDeniedHandler(objectMapper);
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtTokenService tokenService) {
        return new JwtAuthenticationFilter(tokenService);
    }

    // SsoBootstrapController is a @RestController picked up by the app's component scan, not registered
    // here, so it is not double-registered. The consuming app provides the security ports it needs
    // (MoldProfileAccessGate, PortalTokenReader, UserProvisioningService, ...).

    @Bean
    public DynamicAuthorizationFilter dynamicAuthorizationFilter(RoutePermissionPolicy policy,
                                                                 EffectiveAuthorityResolver resolver,
                                                                 AuthenticationEntryPoint entryPoint,
                                                                 AccessDeniedHandler accessDeniedHandler,
                                                                 SecurityModuleProperties props) {
        RequestMatcher publicMatcher = buildPublicPathsMatcher(allPublicPaths(props));
        return new DynamicAuthorizationFilter(policy, resolver, publicMatcher, entryPoint, accessDeniedHandler);
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtFilter,
                                                   DynamicAuthorizationFilter dynamicAuthzFilter,
                                                   AuthenticationEntryPoint entryPoint,
                                                   AccessDeniedHandler accessDeniedHandler,
                                                   SecurityModuleProperties props) throws Exception {
        List<String> publicPaths = allPublicPaths(props);

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(publicPaths.toArray(new String[0])).permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDeniedHandler))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(dynamicAuthzFilter, JwtAuthenticationFilter.class);
        return http.build();
    }

    private static List<String> allPublicPaths(SecurityModuleProperties props) {
        List<String> publicPaths = new ArrayList<>(List.of(DEFAULT_PUBLIC_PATHS));
        publicPaths.addAll(props.getPublicPaths());
        return publicPaths;
    }

    private static RequestMatcher buildPublicPathsMatcher(List<String> publicPaths) {
        if (publicPaths.isEmpty()) {
            return request -> false;
        }
        List<RequestMatcher> matchers = new ArrayList<>(publicPaths.size());
        for (String p : publicPaths) {
            matchers.add(new AntPathRequestMatcher(p));
        }
        return new OrRequestMatcher(matchers);
    }
}
