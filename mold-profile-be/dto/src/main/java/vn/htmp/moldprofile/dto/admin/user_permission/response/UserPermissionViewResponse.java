package vn.htmp.moldprofile.dto.admin.user_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import lombok.Data;

import java.util.List;

@Data
public class UserPermissionViewResponse extends RESPONSE {

    @JsonProperty("data")
    private UserPermissionViewData data;

    public static UserPermissionViewResponse of(
            String empCode,
            String fullName,
            List<String> roles,
            List<String> inheritedPermissions,
            List<UserPermissionEntryResponse.UserPermissionEntryData> directGrants,
            List<UserPermissionEntryResponse.UserPermissionEntryData> directDenies,
            List<String> effectivePermissions) {
        UserPermissionViewResponse r = new UserPermissionViewResponse();
        UserPermissionViewData d = new UserPermissionViewData();
        d.setEmpCode(empCode);
        d.setFullName(fullName);
        d.setRoles(roles);
        d.setInheritedPermissions(inheritedPermissions);
        d.setDirectGrants(directGrants);
        d.setDirectDenies(directDenies);
        d.setEffectivePermissions(effectivePermissions);
        r.setData(d);
        return r;
    }

    @Schema(name = "UserPermissionViewResponse.Data")
    @Data
    public static class UserPermissionViewData {
        private String empCode;
        private String fullName;
        private List<String> roles;
        private List<String> inheritedPermissions;
        private List<UserPermissionEntryResponse.UserPermissionEntryData> directGrants;
        private List<UserPermissionEntryResponse.UserPermissionEntryData> directDenies;
        private List<String> effectivePermissions;
    }
}
