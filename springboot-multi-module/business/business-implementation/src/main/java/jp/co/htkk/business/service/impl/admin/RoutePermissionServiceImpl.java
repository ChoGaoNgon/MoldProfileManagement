package jp.co.htkk.business.service.impl.admin;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import jp.co.htkk.business.service.AbstractBaseService;
import jp.co.htkk.business.service.admin.RoutePermissionService;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import jp.co.htkk.entity.generator.Permission;
import jp.co.htkk.entity.generator.PermissionCriteria;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.entity.generator.RoutePermissionCriteria;
import jp.co.htkk.entity.projection.RoutePermissionWithCode;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.persistence.dao.custom.CustomRoutePermissionMapper;
import jp.co.htkk.persistence.dao.generator.PermissionMapper;
import jp.co.htkk.persistence.dao.generator.RoutePermissionMapper;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.AntPathMatcher;

import java.util.List;

@Service
@AllArgsConstructor
public class RoutePermissionServiceImpl extends AbstractBaseService implements RoutePermissionService {

    private final RoutePermissionMapper routePermissionMapper;
    private final CustomRoutePermissionMapper customRoutePermissionMapper;
    private final PermissionMapper permissionMapper;
    private final RoutePermissionPolicy policy;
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
        policy.refresh();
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
        policy.refresh();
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
        policy.refresh();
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
