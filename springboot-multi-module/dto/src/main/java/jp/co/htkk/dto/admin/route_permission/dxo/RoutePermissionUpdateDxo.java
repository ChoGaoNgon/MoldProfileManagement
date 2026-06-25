package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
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
