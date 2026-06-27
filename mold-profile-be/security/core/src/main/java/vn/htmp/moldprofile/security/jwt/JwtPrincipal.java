package vn.htmp.moldprofile.security.jwt;

import lombok.Value;

@Value
public class JwtPrincipal {
    String empCode;
    String username;
    boolean superadmin;
}
