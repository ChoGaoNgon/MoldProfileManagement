package vn.htmp.moldprofile.persistence.dao.custom;

import vn.htmp.moldprofile.entity.projection.UserPermissionEntryRow;

import java.util.List;

public interface CustomUserPermissionMapper {

    /**
     * Effective permission codes for a user:
     *   (role_perms ∪ direct_grants) − direct_denies
     * Only active rows considered (roles/permissions/user_permissions del_flag=0).
     */
    List<String> findEffectivePermissions(String empCode);

    /** Active role codes for this user. */
    List<String> findRoleCodes(String empCode);

    /** Permission codes inherited from roles only (no direct grants/denies). */
    List<String> findInheritedPermissions(String empCode);

    /** Direct GRANT rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findGrantsByEmpCode(String empCode);

    /** Direct DENY rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findDeniesByEmpCode(String empCode);

    /** Toàn bộ permission_code active — cấp cho SUPERADMIN làm authorities. */
    List<String> findAllActivePermissionCodes();
}
