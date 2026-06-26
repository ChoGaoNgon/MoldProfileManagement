package vn.htmp.moldprofile.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import vn.htmp.moldprofile.dto.common.PaginatedListRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class RoutePermissionListRequest extends PaginatedListRequest {

    @Schema(description = "Filter by exact HTTP method (optional)", example = "GET")
    private String method;

    @Schema(description = "Filter by path_pattern substring (optional)", example = "/admin/users")
    private String pathLike;

    @Override
    public RoutePermissionListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionListDxo dxo = new RoutePermissionListDxo();
        dxo.setPageNum(this.getPageNum());
        dxo.setPageSize(this.getPageSize());
        dxo.setMethod(this.method);
        dxo.setPathLike(this.pathLike);
        return dxo;
    }
}
