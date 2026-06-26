package vn.htmp.moldprofile.security.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.security.service.SsoBootstrapService;
import vn.htmp.moldprofile.security.web.dto.SessionResponse;

/**
 * Portal SSO bootstrap endpoint. A {@code @RestController} so the consuming app's component scan
 * (scanBasePackages = "vn.htmp.moldprofile") registers it as a handler — mirroring the old
 * AuthController. The path is whitelisted in {@code SecurityModuleAutoConfiguration}.
 *
 * <p>Error translation (no portal cookie -> 401, codien denial -> 403) is handled by the app's
 * {@code @ControllerAdvice}, which maps {@code AuthenticationException} and {@code AccessDeniedException}.
 */
@RestController
public class SsoBootstrapController {

    private final SsoBootstrapService bootstrapService;

    public SsoBootstrapController(SsoBootstrapService bootstrapService) {
        this.bootstrapService = bootstrapService;
    }

    @GetMapping("${app.security.auth.session-path:/auth/session}")
    public ResponseEntity<SessionResponse> session(HttpServletRequest req) {
        return ResponseEntity.ok(bootstrapService.bootstrap(req));
    }
}
