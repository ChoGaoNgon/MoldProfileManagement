package vn.htmp.moldprofile.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import vn.htmp.moldprofile.security.config.SecurityModuleProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

public class JwtTokenService {

    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private static final String CLAIM_EMP = "empCode";
    private static final String CLAIM_SUPERADMIN = "superadmin";

    private final SecretKey key;
    private final SecurityModuleProperties props;

    public JwtTokenService(SecurityModuleProperties props) {
        this.props = props;
        String secret = props.getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.security.jwt.secret must be set and at least 32 bytes for HS256");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issue(String empCode, String username, boolean superadmin) {
        return issueWithTtl(empCode, username, superadmin, props.getJwt().getExpiration());
    }

    public String issueWithTtl(String empCode, String username, boolean superadmin, Duration ttl) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + ttl.toMillis());
        return Jwts.builder()
                .subject(username)
                .claim(CLAIM_EMP, empCode)
                .claim(CLAIM_SUPERADMIN, superadmin)
                .issuedAt(now)
                .expiration(exp)
                .signWith(key)
                .compact();
    }

    public JwtPrincipal parse(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return new JwtPrincipal(
                    c.get(CLAIM_EMP, String.class),
                    c.getSubject(),
                    Boolean.TRUE.equals(c.get(CLAIM_SUPERADMIN, Boolean.class)));
        } catch (JwtException | IllegalArgumentException | NullPointerException ex) {
            throw new InvalidTokenException("Invalid or expired JWT", ex);
        }
    }

    /** Returns a fresh token (same identity, new TTL) iff the current token is still valid and within the renew window. */
    public Optional<String> renewIfNeeded(String token) {
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty(); // expired/invalid -> caller handles as 401, never renew
        }
        long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
        if (remaining > props.getJwt().getRenewWindow().toMillis()) {
            return Optional.empty();
        }
        JwtPrincipal p = parse(token);
        return Optional.of(issue(p.getEmpCode(), p.getUsername(), p.isSuperadmin()));
    }
}
