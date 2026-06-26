package vn.htmp.moldprofile.dto.admin.route_permission.dxo;

import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.dto.common.PaginatedListDxo;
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
