package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.admin.UserPermissionService;
import vn.htmp.moldprofile.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.entity.generator.PermissionCriteria;
import vn.htmp.moldprofile.entity.generator.User;
import vn.htmp.moldprofile.entity.generator.UserCriteria;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.entity.generator.UserPermissionCriteria;
import vn.htmp.moldprofile.entity.projection.UserPermissionEntryRow;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EPermissionCode;
import vn.htmp.moldprofile.framework.enums.EUserPermissionEffect;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.security.model.LoginInfo;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.UserMapper;
import vn.htmp.moldprofile.persistence.dao.generator.UserPermissionMapper;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Decoupled from the security module by design: this service does NOT invalidate the security
// effective-authority cache. That cache (EffectiveAuthorityResolverImpl adapter) expires entries on a
// TTL (app.security.effective-authority.cache-ttl), so grant/deny here take effect within that window —
// business-implementation stays free of any security dependency.
@Service
@AllArgsConstructor
public class UserPermissionServiceImpl extends AbstractBaseService implements UserPermissionService {

    private final UserMapper userMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final PermissionMapper permissionMapper;
    private final CustomUserPermissionMapper customUserPermissionMapper;

    @Override
    public UserPermissionView viewUserPermissions(String empCode) {
        User user = findActiveUser(empCode);

        List<String> roles = customUserPermissionMapper.findRoleCodes(empCode);
        List<String> inherited = customUserPermissionMapper.findInheritedPermissions(empCode);
        List<UserPermissionEntryRow> grants = customUserPermissionMapper.findGrantsByEmpCode(empCode);
        List<UserPermissionEntryRow> denies = customUserPermissionMapper.findDeniesByEmpCode(empCode);
        List<String> effective = customUserPermissionMapper.findEffectivePermissions(empCode);

        return new UserPermissionView(
                user.getEmpCode(), user.getFullName(),
                roles, inherited, grants, denies, effective);
    }

    @Override
    @Transactional
    public UserPermission addUserPermission(UserPermissionAddDxo dxo) {
        String currentEmpCode = LoginInfo.fromContext().getEmpCode();

        // Self-lock guard: cannot DENY permission.manage on yourself
        if (dxo.getEmpCode().equals(currentEmpCode)
                && EPermissionCode.PERMISSION_MANAGE.getCode().equals(dxo.getPermissionCode())
                && EUserPermissionEffect.DENY.getCode().equals(dxo.getEffect())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Cannot DENY permission.manage on yourself");
        }

        findActiveUser(dxo.getEmpCode());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoActiveDuplicate(dxo.getEmpCode(), permId);

        UserPermission entity = dxo.toEntity(permId);
        userPermissionMapper.insertSelective(entity);
        return entity;
    }

    @Override
    @Transactional
    public void deleteUserPermission(String empCode, Long userPermissionId) {
        UserPermission existing = userPermissionMapper.selectByPrimaryKey(userPermissionId);
        if (existing == null
                || !existing.getEmpCode().equals(empCode)
                || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User permission not found: " + userPermissionId);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        userPermissionMapper.updateByPrimaryKey(existing);
    }

    private User findActiveUser(String empCode) {
        UserCriteria c = new UserCriteria();
        c.createCriteria()
                .andEmpCodeEqualTo(empCode)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        User user = userMapper.selectOneByExample(c);
        if (user == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User not found: " + empCode);
        }
        return user;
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

    private void ensureNoActiveDuplicate(String empCode, Long permissionId) {
        UserPermissionCriteria c = new UserPermissionCriteria();
        c.createCriteria()
                .andEmpCodeEqualTo(empCode)
                .andPermissionIdEqualTo(permissionId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        long count = userPermissionMapper.countByExample(c);
        if (count > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Permission already granted/denied");
        }
    }
}
