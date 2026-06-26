package vn.htmp.moldprofile.security.port;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

/**
 * Reads the portal SSO identity from an inbound request (typically the {@code access_token} cookie).
 * The token is decoded WITHOUT signature verification — the portal's signing key is not available,
 * and the real authorization boundary is the codien gate + local RBAC, not this token.
 */
public interface PortalTokenReader {
    /** @return the decoded identity, or empty when no/invalid portal token is present. */
    Optional<PortalIdentity> read(HttpServletRequest req);
}
