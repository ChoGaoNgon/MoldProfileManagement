package jp.co.htkk.dto.admin.user_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.dto.common.RESPONSE;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.entity.projection.UserPermissionEntryRow;
import lombok.Data;

import java.util.Date;

@Data
public class UserPermissionEntryResponse extends RESPONSE {

    @JsonProperty("data")
    private UserPermissionEntryData data;

    public static UserPermissionEntryResponse of(UserPermission entity, String permissionCode) {
        UserPermissionEntryResponse r = new UserPermissionEntryResponse();
        r.setData(UserPermissionEntryData.of(entity, permissionCode));
        return r;
    }

    public static UserPermissionEntryResponse of(UserPermissionEntryRow row) {
        UserPermissionEntryResponse r = new UserPermissionEntryResponse();
        r.setData(UserPermissionEntryData.of(row));
        return r;
    }

    @Schema(name = "UserPermissionEntryResponse.Data")
    @Data
    public static class UserPermissionEntryData {
        private Long id;
        private String permissionCode;
        private Date createdAt;
        private Long createdBy;

        public static UserPermissionEntryData of(UserPermission entity, String permissionCode) {
            UserPermissionEntryData d = new UserPermissionEntryData();
            d.setId(entity.getUserPermissionId());
            d.setPermissionCode(permissionCode);
            d.setCreatedAt(entity.getCreatedAt());
            d.setCreatedBy(entity.getCreatedBy());
            return d;
        }

        public static UserPermissionEntryData of(UserPermissionEntryRow row) {
            UserPermissionEntryData d = new UserPermissionEntryData();
            d.setId(row.getUserPermissionId());
            d.setPermissionCode(row.getPermissionCode());
            d.setCreatedAt(row.getCreatedAt());
            d.setCreatedBy(row.getCreatedBy());
            return d;
        }
    }
}
