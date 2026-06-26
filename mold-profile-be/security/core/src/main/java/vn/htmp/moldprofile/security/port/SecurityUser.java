package vn.htmp.moldprofile.security.port;

import lombok.Builder;
import lombok.Value;

import java.util.Set;

@Value
@Builder
public class SecurityUser {
    String empCode;
    String username;
    String passwordHash;
    boolean enabled;
    Set<String> roles;
    Set<String> permissions;
}
