package vn.htmp.moldprofile.persistence.dao.custom;

import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CustomRoutePermissionMapper {

    /**
     * List active route_permissions with permission_code joined.
     * Filters by method/pathLike when non-null/non-empty.
     */
    List<RoutePermissionWithCode> findAllWithPermissionCode(
            @Param("method") String method,
            @Param("pathLike") String pathLike);

    /** Get one active route_permission by id, joined with permission_code. Returns null if not found. */
    RoutePermissionWithCode findOneWithPermissionCode(@Param("routeId") Long routeId);
}
