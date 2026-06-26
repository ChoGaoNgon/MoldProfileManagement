package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.persistence.dao.custom.CustomUserAuthMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.security.port.SecurityUser;
import vn.htmp.moldprofile.security.port.SecurityUserService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

// Identity is now keyed by emp_code (MaNV). Password login is obsolete after the SSO refactor;
// this bean only needs to resolve a user + authorities by emp_code and is superseded by the
// SSO provisioning path in Milestone B.
@Service
@AllArgsConstructor
public class SecurityUserServiceImpl implements SecurityUserService {

    private final CustomUserAuthMapper userAuthMapper;
    private final CustomUserPermissionMapper userPermissionMapper;

    @Override
    public SecurityUser loadByUsername(String empCode) {
        CustomUserAuthMapper.UserAuthRow row = userAuthMapper.findByEmpCode(empCode);
        if (row == null) {
            return null;
        }
        Set<String> roles = new LinkedHashSet<>(userAuthMapper.findRoleCodes(row.empCode));
        Set<String> perms = new LinkedHashSet<>(userPermissionMapper.findEffectivePermissions(row.empCode));
        return SecurityUser.builder()
                .empCode(row.empCode)
                .username(row.fullName != null ? row.fullName : row.empCode)
                .passwordHash("")
                .enabled(true)
                .roles(roles)
                .permissions(perms)
                .build();
    }
}
