package vn.htmp.moldprofile.business.service.admin;

import vn.htmp.moldprofile.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.entity.projection.UserPermissionEntryRow;

import java.util.List;

public interface UserPermissionService {

    /** Aggregate view: roles, inherited perms, direct grants/denies, effective set. */
    UserPermissionView viewUserPermissions(String empCode);

    /** Add a GRANT or DENY direct user permission. Returns the inserted row. */
    UserPermission addUserPermission(UserPermissionAddDxo dxo);

    /** Soft-delete a user permission row (by user_permission_id, scoped to empCode). */
    void deleteUserPermission(String empCode, Long userPermissionId);

    /** Aggregate view payload returned by viewUserPermissions. */
    final class UserPermissionView {
        public final String empCode;
        public final String fullName;
        public final List<String> roles;
        public final List<String> inheritedPermissions;
        public final List<UserPermissionEntryRow> directGrants;
        public final List<UserPermissionEntryRow> directDenies;
        public final List<String> effectivePermissions;

        public UserPermissionView(String empCode, String fullName, List<String> roles,
                                  List<String> inheritedPermissions,
                                  List<UserPermissionEntryRow> directGrants,
                                  List<UserPermissionEntryRow> directDenies,
                                  List<String> effectivePermissions) {
            this.empCode = empCode;
            this.fullName = fullName;
            this.roles = roles;
            this.inheritedPermissions = inheritedPermissions;
            this.directGrants = directGrants;
            this.directDenies = directDenies;
            this.effectivePermissions = effectivePermissions;
        }
    }
}
