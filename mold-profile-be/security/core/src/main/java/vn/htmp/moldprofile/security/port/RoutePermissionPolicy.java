package vn.htmp.moldprofile.security.port;

import org.springframework.http.HttpMethod;

import java.util.Optional;

/**
 * Looks up the permission required to call a (method, requestUri) endpoint.
 * Implemented by the consuming application (DB-backed adapter).
 */
public interface RoutePermissionPolicy {

    /**
     * @return the permission code required to access the given route, or empty if no entry matches.
     *         Empty means "deny by default" — the filter must respond 403.
     */
    Optional<String> requiredPermission(HttpMethod method, String requestUri);

    /** Force-refresh the underlying snapshot (called after admin writes). */
    void refresh();
}
