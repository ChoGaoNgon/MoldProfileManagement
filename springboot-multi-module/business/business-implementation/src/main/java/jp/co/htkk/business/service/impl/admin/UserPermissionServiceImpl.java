package jp.co.htkk.business.service.impl.admin;

import jp.co.htkk.business.service.AbstractBaseService;
import jp.co.htkk.business.service.admin.UserPermissionService;
import jp.co.htkk.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import jp.co.htkk.entity.generator.Permission;
import jp.co.htkk.entity.generator.PermissionCriteria;
import jp.co.htkk.entity.generator.User;
import jp.co.htkk.entity.generator.UserCriteria;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.entity.generator.UserPermissionCriteria;
import jp.co.htkk.entity.projection.UserPermissionEntryRow;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.enums.EPermissionCode;
import jp.co.htkk.framework.enums.EUserPermissionEffect;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.framework.security.model.LoginInfo;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper;
import jp.co.htkk.persistence.dao.generator.PermissionMapper;
import jp.co.htkk.persistence.dao.generator.UserMapper;
import jp.co.htkk.persistence.dao.generator.UserPermissionMapper;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class UserPermissionServiceImpl extends AbstractBaseService implements UserPermissionService {

    private final UserMapper userMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final PermissionMapper permissionMapper;
    private final CustomUserPermissionMapper customUserPermissionMapper;
    private final EffectiveAuthorityResolver resolver;

    @Override
    public UserPermissionView viewUserPermissions(Long userId) {
        User user = findActiveUser(userId);

        List<String> roles = customUserPermissionMapper.findRoleCodes(userId);
        List<String> inherited = customUserPermissionMapper.findInheritedPermissions(userId);
        List<UserPermissionEntryRow> grants = customUserPermissionMapper.findGrantsByUserId(userId);
        List<UserPermissionEntryRow> denies = customUserPermissionMapper.findDeniesByUserId(userId);
        List<String> effective = customUserPermissionMapper.findEffectivePermissions(userId);

        return new UserPermissionView(
                user.getUserId(), user.getUsername(),
                roles, inherited, grants, denies, effective);
    }

    @Override
    @Transactional
    public UserPermission addUserPermission(UserPermissionAddDxo dxo) {
        Long currentUid = LoginInfo.fromContext().getUid();

        // Self-lock guard: cannot DENY RBAC_MANAGE on yourself
        if (dxo.getUserId().equals(currentUid)
                && EPermissionCode.RBAC_MANAGE.getCode().equals(dxo.getPermissionCode())
                && EUserPermissionEffect.DENY.getCode().equals(dxo.getEffect())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Cannot DENY RBAC_MANAGE on yourself");
        }

        findActiveUser(dxo.getUserId());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoActiveDuplicate(dxo.getUserId(), permId);

        UserPermission entity = dxo.toEntity(permId);
        userPermissionMapper.insertSelective(entity);
        resolver.invalidate(dxo.getUserId());
        return entity;
    }

    @Override
    @Transactional
    public void deleteUserPermission(Long userId, Long userPermissionId) {
        UserPermission existing = userPermissionMapper.selectByPrimaryKey(userPermissionId);
        if (existing == null
                || !existing.getUserId().equals(userId)
                || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User permission not found: " + userPermissionId);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        userPermissionMapper.updateByPrimaryKey(existing);
        resolver.invalidate(userId);
    }

    private User findActiveUser(Long userId) {
        UserCriteria c = new UserCriteria();
        c.createCriteria()
                .andUserIdEqualTo(userId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        User user = userMapper.selectOneByExample(c);
        if (user == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User not found: " + userId);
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

    private void ensureNoActiveDuplicate(Long userId, Long permissionId) {
        UserPermissionCriteria c = new UserPermissionCriteria();
        c.createCriteria()
                .andUserIdEqualTo(userId)
                .andPermissionIdEqualTo(permissionId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        long count = userPermissionMapper.countByExample(c);
        if (count > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Permission already granted/denied");
        }
    }
}
