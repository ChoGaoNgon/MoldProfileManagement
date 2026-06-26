package vn.htmp.moldprofile.business.service.impl.admin;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.admin.RoutePermissionService;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.entity.generator.PermissionCriteria;
import vn.htmp.moldprofile.entity.generator.RoutePermission;
import vn.htmp.moldprofile.entity.generator.RoutePermissionCriteria;
import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomRoutePermissionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.RoutePermissionMapper;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.AntPathMatcher;

import java.util.List;

// Decoupled from the security module by design: this service does NOT push cache invalidation into the
// security layer. The security adapter RoutePermissionPolicyImpl self-refreshes its in-memory route map
// on a fixed delay (app.security.route-permissions.refresh-interval-seconds), so writes here take effect
// within that window — business-implementation stays free of any security dependency.
@Service
@AllArgsConstructor
public class RoutePermissionServiceImpl extends AbstractBaseService implements RoutePermissionService {

    private final RoutePermissionMapper routePermissionMapper;
    private final CustomRoutePermissionMapper customRoutePermissionMapper;
    private final PermissionMapper permissionMapper;
    private final AntPathMatcher matcher = new AntPathMatcher();

    @Override
    public Page<RoutePermissionWithCode> listRoutePermissions(RoutePermissionListDxo dxo) {
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> customRoutePermissionMapper.findAllWithPermissionCode(dxo.getMethod(), dxo.getPathLike()));
    }

    @Override
    public RoutePermissionWithCode getRoutePermission(Long routeId) {
        RoutePermissionWithCode row = customRoutePermissionMapper.findOneWithPermissionCode(routeId);
        if (row == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + routeId);
        }
        return row;
    }

    @Override
    @Transactional
    public RoutePermissionWithCode createRoutePermission(RoutePermissionCreateDxo dxo) {
        validatePattern(dxo.getPathPattern());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoConflict(dxo.getHttpMethod(), dxo.getPathPattern(), null);

        RoutePermission entity = dxo.toEntity(permId);
        routePermissionMapper.insertSelective(entity);
        return customRoutePermissionMapper.findOneWithPermissionCode(entity.getRouteId());
    }

    @Override
    @Transactional
    public RoutePermissionWithCode updateRoutePermission(RoutePermissionUpdateDxo dxo) {
        validatePattern(dxo.getPathPattern());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoConflict(dxo.getHttpMethod(), dxo.getPathPattern(), dxo.getRouteId());

        RoutePermission existing = routePermissionMapper.selectByPrimaryKey(dxo.getRouteId());
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + dxo.getRouteId());
        }
        existing.setHttpMethod(dxo.getHttpMethod());
        existing.setPathPattern(dxo.getPathPattern());
        existing.setPermissionId(permId);
        routePermissionMapper.updateByPrimaryKey(existing);
        return customRoutePermissionMapper.findOneWithPermissionCode(dxo.getRouteId());
    }

    @Override
    @Transactional
    public void deleteRoutePermission(Long routeId) {
        RoutePermission existing = routePermissionMapper.selectByPrimaryKey(routeId);
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + routeId);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        routePermissionMapper.updateByPrimaryKey(existing);
    }

    private void validatePattern(String pattern) {
        try {
            matcher.match(pattern, "/probe");
        } catch (Exception e) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Invalid path pattern: " + pattern);
        }
    }

    private Long resolvePermissionId(String code) {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria()
                .andPermissionCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Permission p = permissionMapper.selectOneByExample(c);
        if (p == null) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Unknown permission_code: " + code);
        }
        return p.getPermissionId();
    }

    private void ensureNoConflict(String method, String pattern, Long excludeId) {
        RoutePermissionCriteria c = new RoutePermissionCriteria();
        c.createCriteria()
                .andHttpMethodEqualTo(method)
                .andPathPatternEqualTo(pattern)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        List<RoutePermission> existing = routePermissionMapper.selectByExample(c);
        for (RoutePermission rp : existing) {
            if (excludeId != null && rp.getRouteId().equals(excludeId)) continue;
            throw new ServiceException(HttpStatus.CONFLICT, "Route already exists: " + method + " " + pattern);
        }
    }
}
