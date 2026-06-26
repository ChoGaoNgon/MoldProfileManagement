package vn.htmp.moldprofile.business.service.admin;

import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;

public interface RoutePermissionService {

    Page<RoutePermissionWithCode> listRoutePermissions(RoutePermissionListDxo dxo);

    RoutePermissionWithCode getRoutePermission(Long routeId);

    RoutePermissionWithCode createRoutePermission(RoutePermissionCreateDxo dxo);

    RoutePermissionWithCode updateRoutePermission(RoutePermissionUpdateDxo dxo);

    void deleteRoutePermission(Long routeId);
}
