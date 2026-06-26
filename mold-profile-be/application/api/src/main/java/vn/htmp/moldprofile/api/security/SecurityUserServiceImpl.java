package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.persistence.dao.custom.CustomUserAuthMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.security.port.SecurityUser;
import vn.htmp.moldprofile.security.port.SecurityUserService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@AllArgsConstructor
public class SecurityUserServiceImpl implements SecurityUserService {

    private final CustomUserAuthMapper userAuthMapper;
    private final CustomUserPermissionMapper userPermissionMapper;

    @Override
    public SecurityUser loadByUsername(String username) {
        CustomUserAuthMapper.UserAuthRow row = userAuthMapper.findByUsername(username);
        if (row == null) {
            return null;
        }
        Set<String> roles = new LinkedHashSet<>(userAuthMapper.findRoleCodes(row.userId));
        Set<String> perms = new LinkedHashSet<>(userPermissionMapper.findEffectivePermissions(row.userId));
        return SecurityUser.builder()
                .uid(row.userId)
                .username(row.username)
                .passwordHash(row.password)
                .enabled(true)
                .roles(roles)
                .permissions(perms)
                .build();
    }
}
