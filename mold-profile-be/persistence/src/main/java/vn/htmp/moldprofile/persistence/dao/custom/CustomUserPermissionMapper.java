package vn.htmp.moldprofile.persistence.dao.custom;

import vn.htmp.moldprofile.entity.projection.UserPermissionEntryRow;

import java.util.List;

public interface CustomUserPermissionMapper {

    /**
     * Effective permission codes for a user:
     *   (role_perms ∪ direct_grants) − direct_denies
     * Only active rows considered (roles/permissions/user_permissions del_flag=0).
     */
    List<String> findEffectivePermissions(Long userId);

    /** Active role codes for this user. */
    List<String> findRoleCodes(Long userId);

    /** Permission codes inherited from roles only (no direct grants/denies). */
    List<String> findInheritedPermissions(Long userId);

    /** Direct GRANT rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findGrantsByUserId(Long userId);

    /** Direct DENY rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findDeniesByUserId(Long userId);
}
