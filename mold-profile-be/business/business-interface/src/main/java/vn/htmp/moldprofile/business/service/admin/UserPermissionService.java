package vn.htmp.moldprofile.business.service.admin;

import vn.htmp.moldprofile.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.entity.projection.UserPermissionEntryRow;

import java.util.List;

public interface UserPermissionService {

    /** Aggregate view: roles, inherited perms, direct grants/denies, effective set. */
    UserPermissionView viewUserPermissions(Long userId);

    /** Add a GRANT or DENY direct user permission. Returns the inserted row. */
    UserPermission addUserPermission(UserPermissionAddDxo dxo);

    /** Soft-delete a user permission row (by user_permission_id, scoped to userId). */
    void deleteUserPermission(Long userId, Long userPermissionId);

    /** Aggregate view payload returned by viewUserPermissions. */
    final class UserPermissionView {
        public final Long userId;
        public final String username;
        public final List<String> roles;
        public final List<String> inheritedPermissions;
        public final List<UserPermissionEntryRow> directGrants;
        public final List<UserPermissionEntryRow> directDenies;
        public final List<String> effectivePermissions;

        public UserPermissionView(Long userId, String username, List<String> roles,
                                  List<String> inheritedPermissions,
                                  List<UserPermissionEntryRow> directGrants,
                                  List<UserPermissionEntryRow> directDenies,
                                  List<String> effectivePermissions) {
            this.userId = userId;
            this.username = username;
            this.roles = roles;
            this.inheritedPermissions = inheritedPermissions;
            this.directGrants = directGrants;
            this.directDenies = directDenies;
            this.effectivePermissions = effectivePermissions;
        }
    }
}
