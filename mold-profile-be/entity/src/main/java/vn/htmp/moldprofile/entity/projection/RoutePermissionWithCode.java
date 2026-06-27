package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/**
 * Hand-written projection for joins (route_permissions + permissions).
 * Lives in entity module so both persistence (mapper) and dto (response factory)
 * can import it without creating circular dependencies.
 */
@Data
public class RoutePermissionWithCode {
    private Long routeId;
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;
    private String createdBy;
    private Date createdAt;
    private String updatedBy;
    private Date updatedAt;
}
