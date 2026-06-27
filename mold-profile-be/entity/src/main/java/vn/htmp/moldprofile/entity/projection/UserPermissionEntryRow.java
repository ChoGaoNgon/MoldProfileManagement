package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/**
 * Hand-written projection for direct user permission rows joined with permission_code.
 * Lives in entity module so both persistence (mapper) and dto (response factory)
 * can import it without circular dependencies.
 */
@Data
public class UserPermissionEntryRow {
    private Long userPermissionId;
    private String permissionCode;
    private Date createdAt;
    private String createdBy;
}
