package vn.htmp.moldprofile.api.security.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.htmp.moldprofile.entity.generator.User;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.UserMapper;
import vn.htmp.moldprofile.security.port.HrEmployee;
import vn.htmp.moldprofile.security.port.UserProvisioningService;

/**
 * Idempotently upserts the local {@code users} row for a portal-authenticated identity. Called on
 * every SSO bootstrap: inserts the user on first login, otherwise refreshes the portal uid and the
 * HR-sourced profile fields. Audit columns are stamped by {@code AuditInterceptor}.
 */
@Slf4j
@Service
public class UserProvisioningServiceImpl implements UserProvisioningService {

    private final UserMapper userMapper;

    public UserProvisioningServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public void provision(String empCode, long uid, HrEmployee hr) {
        User existing = userMapper.selectByPrimaryKey(empCode);
        if (existing == null) {
            User user = new User();
            user.setEmpCode(empCode);
            user.setPortalUid(uid);
            user.setFullName(hr != null ? hr.hoVaTen() : null);
            user.setEmail(hr != null ? hr.email() : null);
            user.setActive((short) 1);
            user.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            userMapper.insertSelective(user);
            log.info("Provisioned new user empCode={} uid={}", empCode, uid);
        } else {
            User update = new User();
            update.setEmpCode(empCode);
            update.setPortalUid(uid);
            if (hr != null) {
                update.setFullName(hr.hoVaTen());
                update.setEmail(hr.email());
            }
            userMapper.updateByPrimaryKeySelective(update);
            log.debug("Refreshed user empCode={} uid={}", empCode, uid);
        }
    }
}
