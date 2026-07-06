package vn.htmp.moldprofile.security.port;

import java.util.Set;

/**
 * Resolves the effective set of permission codes for a user:
 *   (role_perms ∪ direct_grants) − direct_denies.
 * Implementations typically cache to reduce DB load.
 */
public interface EffectiveAuthorityResolver {

    Set<String> resolve(String empCode);

    /** Invalidate cache entry for one user (called after admin write to that user). */
    void invalidate(String empCode);

    /** Invalidate the full cache (called after role_permissions changes). */
    void invalidateAll();

    /**
     * Toàn bộ permission codes active trong hệ thống — dùng cấp authorities cho
     * SUPERADMIN (bypass RBAC cục bộ nhưng vẫn phải qua @PreAuthorize).
     */
    Set<String> allPermissionCodes();
}
