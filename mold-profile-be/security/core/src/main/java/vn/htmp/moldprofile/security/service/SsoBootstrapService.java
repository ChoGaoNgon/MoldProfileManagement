package vn.htmp.moldprofile.security.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import vn.htmp.moldprofile.security.config.HrDirectoryCache;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import vn.htmp.moldprofile.security.port.GateUnavailableException;
import vn.htmp.moldprofile.security.port.HrEmployee;
import vn.htmp.moldprofile.security.port.MoldProfileAccessGate;
import vn.htmp.moldprofile.security.port.PortalIdentity;
import vn.htmp.moldprofile.security.port.PortalTokenReader;
import vn.htmp.moldprofile.security.port.UserProvisioningService;
import vn.htmp.moldprofile.security.web.dto.SessionResponse;

import java.util.List;
import java.util.Set;

/**
 * Single bootstrap entry point for portal SSO. Decodes the portal cookie, gates the user against
 * codien (fail-closed), provisions a local user row, resolves local RBAC permissions, and issues the
 * application's own signed JWT used as a Bearer for all subsequent calls.
 *
 * <p>Authorization rule: SUPERADMIN only needs to exist in codien; everyone else must hold the codien
 * MOLD_PROFILE grant. A gate outage ({@link GateUnavailableException}) is treated as a denial.
 */
@Slf4j
@Service
public class SsoBootstrapService {

    private static final String ROLE_SUPERADMIN = "SUPERADMIN";

    private final PortalTokenReader tokenReader;
    private final MoldProfileAccessGate gate;
    private final HrDirectoryCache hrCache;
    private final UserProvisioningService provisioning;
    private final EffectiveAuthorityResolver resolver;
    private final JwtTokenService jwt;

    public SsoBootstrapService(PortalTokenReader tokenReader, MoldProfileAccessGate gate,
                               HrDirectoryCache hrCache, UserProvisioningService provisioning,
                               EffectiveAuthorityResolver resolver, JwtTokenService jwt) {
        this.tokenReader = tokenReader;
        this.gate = gate;
        this.hrCache = hrCache;
        this.provisioning = provisioning;
        this.resolver = resolver;
        this.jwt = jwt;
    }

    public SessionResponse bootstrap(HttpServletRequest req) {
        PortalIdentity id = tokenReader.read(req)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("No portal cookie"));

        boolean superadmin = ROLE_SUPERADMIN.equalsIgnoreCase(id.role());
        boolean allowed = checkGate(superadmin, id);
        if (!allowed) {
            log.info("SSO denied empCode={} uid={} role={} (no codien access)", id.maNV(), id.uid(), id.role());
            throw new AccessDeniedException("No MOLD_PROFILE access");
        }

        HrEmployee hr = hrCache.findByMaNV(id.maNV()).orElse(null);
        provisioning.provision(id.maNV(), id.uid(), hr);

        Set<String> perms = superadmin ? Set.of("*") : resolver.resolve(id.maNV());
        String fullName = hr != null ? hr.hoVaTen() : id.maNV();
        String token = jwt.issue(id.maNV(), fullName, superadmin);
        log.info("SSO bootstrap ok empCode={} superadmin={} permissions={}", id.maNV(), superadmin, perms.size());

        return new SessionResponse(token,
                new SessionResponse.UserDto(id.maNV(), hr != null ? hr.hoVaTen() : null, id.role(), superadmin),
                List.copyOf(perms));
    }

    /** Fail-closed: any codien outage is a denial, not a 500. */
    private boolean checkGate(boolean superadmin, PortalIdentity id) {
        try {
            return superadmin ? gate.exists(id.uid()) : gate.hasMoldProfile(id.uid());
        } catch (GateUnavailableException ex) {
            log.warn("Codien gate unavailable for uid={}; denying (fail-closed): {}", id.uid(), ex.getMessage());
            return false;
        }
    }
}
