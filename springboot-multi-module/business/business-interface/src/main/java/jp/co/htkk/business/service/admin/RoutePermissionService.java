package jp.co.htkk.business.service.admin;

import com.github.pagehelper.Page;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import jp.co.htkk.entity.projection.RoutePermissionWithCode;

public interface RoutePermissionService {

    Page<RoutePermissionWithCode> listRoutePermissions(RoutePermissionListDxo dxo);

    RoutePermissionWithCode getRoutePermission(Long routeId);

    RoutePermissionWithCode createRoutePermission(RoutePermissionCreateDxo dxo);

    RoutePermissionWithCode updateRoutePermission(RoutePermissionUpdateDxo dxo);

    void deleteRoutePermission(Long routeId);
}
