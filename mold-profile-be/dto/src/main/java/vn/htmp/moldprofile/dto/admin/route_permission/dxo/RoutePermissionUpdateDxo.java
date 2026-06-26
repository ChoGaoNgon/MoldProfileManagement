package vn.htmp.moldprofile.dto.admin.route_permission.dxo;

import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import lombok.Data;

@Data
public class RoutePermissionUpdateDxo extends DXO {
    private Long routeId;
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
