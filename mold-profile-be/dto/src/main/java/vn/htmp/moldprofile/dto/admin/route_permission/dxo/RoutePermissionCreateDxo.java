package vn.htmp.moldprofile.dto.admin.route_permission.dxo;

import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.RoutePermission;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import lombok.Data;

@Data
public class RoutePermissionCreateDxo extends DXO {
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;

    /** Build the entity; AuditInterceptor fills created_by/at from LoginInfo ThreadLocal. */
    public RoutePermission toEntity(Long permissionId) {
        RoutePermission e = new RoutePermission();
        e.setHttpMethod(httpMethod);
        e.setPathPattern(pathPattern);
        e.setPermissionId(permissionId);
        e.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return e;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
