package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.dto.common.PaginatedListDxo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RoutePermissionListDxo extends PaginatedListDxo {

    private String method;
    private String pathLike;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
