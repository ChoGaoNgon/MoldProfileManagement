package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.framework.enums.EDeleteFlag;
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
