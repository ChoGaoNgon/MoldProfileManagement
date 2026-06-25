package jp.co.htkk.security.jwt;

import lombok.Value;

@Value
public class JwtPrincipal {
    Long uid;
    String username;
}
