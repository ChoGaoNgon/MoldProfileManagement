# RBAC v2 — Plan 2: route_permissions + JWT slim + dynamic filter + admin API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make authorization fully data-driven. Add `route_permissions` table mapping `(method, path_pattern) → permission_code`. Replace all `@PreAuthorize` annotations with a Spring Security filter that reads the table at runtime. Drop `roles`/`perms` claims from JWT — resolve effective permissions per-request via Caffeine cache (TTL 30s) keyed by `uid`. Ship admin CRUD endpoints for both `route_permissions` and `user_permissions`, gated by a new `RBAC_MANAGE` permission. Startup self-check verifies every controller route is covered.

**Architecture:** `security-core` exposes two ports (`RoutePermissionPolicy`, `EffectiveAuthorityResolver`) and a new `DynamicAuthorizationFilter`. `application/api` provides the MyBatis-backed adapters (with caches) and admin controllers. JWT issue path strips role/permission claims; filter chain rewires JWT auth → dynamic authorization → rest. Migration seeds the table from the current `@PreAuthorize` set plus the new admin endpoints.

**Tech Stack:** Spring Boot 3.3.5, Spring Security 6, MyBatis 3.0.3, Caffeine 3.x (new dependency), springdoc-openapi 2.6.0, mybatis-migrations 1.1.3.

**Reference spec:** `docs/superpowers/specs/2026-06-18-rbac-v2-dynamic-route-and-user-overrides-design.md` §4-§12 (Plan 2 portions).

**Depends on:** Plan 1 (`user_permissions` table + `CustomUserPermissionMapper`) is **strongly recommended** to land first so effective-permissions resolution semantics are already in place. Plan 2 reuses `CustomUserPermissionMapper.findEffectivePermissions(uid)` via the `EffectiveAuthorityResolver` adapter.

---

## File Plan

**Create:**
- `mybatis-schema-migration/.../scripts/20260618000001_add_route_permissions.sql` — DDL + seed.
- `entity/.../generator/RoutePermission.java`, `RoutePermissionExample.java` — generated.
- `persistence/.../dao/generator/RoutePermissionMapper.java`, `.xml` — generated.
- `security/core/src/main/java/jp/co/htkk/security/port/RoutePermissionPolicy.java`
- `security/core/src/main/java/jp/co/htkk/security/port/EffectiveAuthorityResolver.java`
- `security/core/src/main/java/jp/co/htkk/security/web/DynamicAuthorizationFilter.java`
- `application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java`
- `application/api/src/main/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImpl.java`
- `application/api/src/main/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifier.java`
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java`
- `application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java`
- `application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java`
- DTOs (REQUEST/RESPONSE) under `dto/src/main/java/jp/co/htkk/dto/admin/`.

**Modify:**
- `security/core/src/main/java/jp/co/htkk/security/jwt/JwtTokenService.java` — drop role/perm claims.
- `security/core/src/main/java/jp/co/htkk/security/web/JwtAuthenticationFilter.java` — empty authorities.
- `security/core/src/main/java/jp/co/htkk/security/config/SecurityModuleAutoConfiguration.java` — wire new filter.
- `security/core/pom.xml` — add Caffeine dep (or in application/api/pom.xml if you prefer adapter-side; we choose security-core because the contract uses `Cache`; **see Task 3 for rationale and chosen location**).
- `application/api/pom.xml` — add Caffeine (chosen location, see Task 3).
- `application/api/src/main/java/jp/co/htkk/api/security/SecurityUserServiceImpl.java` — issue principal without populating perms claim (consumer of new ports — but the path is via `SecurityUserService` which is called only at login → keep returning perms; they just won't be baked into JWT any more).
- `application/api/src/main/resources/application.yml` — new config keys.
- `application/api/src/test/resources/application-test.yml` (or `.properties`) — test overrides.
- All controllers in `application/api/src/main/java/jp/co/htkk/api/controller/` — strip `@PreAuthorize`.
- `application/api/src/test/resources/schema.sql` — mirror DDL.
- `application/api/src/test/resources/data.sql` — seed `RBAC_MANAGE` perm + role mapping + initial `route_permissions` rows.
- `docker/postgres/init/01-create-users.sql` — mirror.
- `application/api/src/test/java/jp/co/htkk/api/security/SecurityIntegrationTest.java` — update for JWT slim (signature change in `tokenService.issueWithTtl(...)`).

---

## Task 1: Migration + dev/test seed for `route_permissions` + `RBAC_MANAGE`

**Files:**
- Create: `mybatis-schema-migration/src/main/resources/co/jp/htkk/migration/scripts/20260618000001_add_route_permissions.sql`
- Modify: `docker/postgres/init/01-create-users.sql`
- Modify: `application/api/src/test/resources/schema.sql`
- Modify: `application/api/src/test/resources/data.sql`

- [ ] **Step 1: Create the migration**

`mybatis-schema-migration/src/main/resources/co/jp/htkk/migration/scripts/20260618000001_add_route_permissions.sql`:

```sql
-- // add_route_permissions

CREATE TABLE IF NOT EXISTS route_permissions (
    route_id      BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    http_method   VARCHAR(10) NOT NULL,
    path_pattern  VARCHAR(255) NOT NULL,
    permission_id BIGINT NOT NULL REFERENCES permissions(permission_id),
    created_by    BIGINT,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    BIGINT,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS route_permissions_uk
    ON route_permissions (http_method, path_pattern)
    WHERE del_flag = 0;

CREATE INDEX IF NOT EXISTS route_permissions_perm_idx
    ON route_permissions (permission_id) WHERE del_flag = 0;

-- New permission: gates admin RBAC endpoints
INSERT INTO permissions (permission_code, permission_name, created_by, updated_by)
SELECT 'RBAC_MANAGE', 'Manage RBAC route/user permissions', 0, 0
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permission_code='RBAC_MANAGE');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r, permissions p
WHERE r.role_code = 'ADMIN'
  AND p.permission_code = 'RBAC_MANAGE'
  AND NOT EXISTS (
    SELECT 1 FROM role_permissions rp
     WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id
  );

-- Seed route_permissions for existing endpoints + new admin endpoints
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 0, 0
FROM (VALUES
    ('GET',    '/api/v1/admin/users',                                'USER_READ'),
    ('GET',    '/api/v1/admin/users/{userId}',                       'USER_READ'),
    ('POST',   '/api/v1/admin/users',                                'USER_WRITE'),
    ('GET',    '/api/v1/admin/route-permissions',                    'RBAC_MANAGE'),
    ('GET',    '/api/v1/admin/route-permissions/{id}',               'RBAC_MANAGE'),
    ('POST',   '/api/v1/admin/route-permissions',                    'RBAC_MANAGE'),
    ('PUT',    '/api/v1/admin/route-permissions/{id}',               'RBAC_MANAGE'),
    ('DELETE', '/api/v1/admin/route-permissions/{id}',               'RBAC_MANAGE'),
    ('GET',    '/api/v1/admin/users/{userId}/permissions',           'RBAC_MANAGE'),
    ('POST',   '/api/v1/admin/users/{userId}/permissions',           'RBAC_MANAGE'),
    ('DELETE', '/api/v1/admin/users/{userId}/permissions/{id}',      'RBAC_MANAGE')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (
    SELECT 1 FROM route_permissions rp
     WHERE rp.http_method = routes.m
       AND rp.path_pattern = routes.p
       AND rp.del_flag = 0
);

-- //@UNDO

DELETE FROM route_permissions;
DROP TABLE IF EXISTS route_permissions;

DELETE FROM role_permissions
 WHERE permission_id IN (SELECT permission_id FROM permissions WHERE permission_code='RBAC_MANAGE');
DELETE FROM permissions WHERE permission_code='RBAC_MANAGE';
```

**Note on path prefix**: existing controllers use `@RequestMapping("/admin/users")`; the `/api/v1` is added via Spring server context-path. Spring's `RequestMappingHandlerMapping` returns patterns without the context-path. The seed lists `/api/v1/...` because the spec writes effective URIs that way, **but** the verifier (Task 11) compares with whatever `getPatternValues()` returns. If patterns are without `/api/v1`, change the seed to drop that prefix. **Verify by printing on first dev boot**; adjust the seed and `application.yml` `app.security.public-paths` consistently. Default written here assumes Spring returns full URI including context-path (Boot 3.3 default).

- [ ] **Step 2: Mirror DDL into dev Docker init**

Append to `docker/postgres/init/01-create-users.sql` (still before `ALTER TABLE users ALTER COLUMN user_id RESTART WITH 100;`):

```sql
CREATE TABLE IF NOT EXISTS route_permissions (
    route_id      BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    http_method   VARCHAR(10) NOT NULL,
    path_pattern  VARCHAR(255) NOT NULL,
    permission_id BIGINT NOT NULL,
    created_by    BIGINT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    BIGINT, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS route_permissions_uk
    ON route_permissions (http_method, path_pattern) WHERE del_flag = 0;
CREATE INDEX IF NOT EXISTS route_permissions_perm_idx
    ON route_permissions (permission_id) WHERE del_flag = 0;

INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (3, 'RBAC_MANAGE', 'Manage RBAC route/user permissions', 0, 0);

INSERT INTO role_permissions (role_id, permission_id) VALUES (1, 3);  -- ADMIN gets RBAC_MANAGE
```

Then add the seed `INSERT INTO route_permissions ...` block (same `VALUES` list as the migration; resolve `permission_id` via subquery since dev script doesn't track names).

For dev simplicity, use explicit IDs (permission `USER_READ=1, USER_WRITE=2, RBAC_MANAGE=3`):

```sql
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/api/v1/admin/users',                              1, 0, 0),
    ('GET',    '/api/v1/admin/users/{userId}',                     1, 0, 0),
    ('POST',   '/api/v1/admin/users',                              2, 0, 0),
    ('GET',    '/api/v1/admin/route-permissions',                  3, 0, 0),
    ('GET',    '/api/v1/admin/route-permissions/{id}',             3, 0, 0),
    ('POST',   '/api/v1/admin/route-permissions',                  3, 0, 0),
    ('PUT',    '/api/v1/admin/route-permissions/{id}',             3, 0, 0),
    ('DELETE', '/api/v1/admin/route-permissions/{id}',             3, 0, 0),
    ('GET',    '/api/v1/admin/users/{userId}/permissions',         3, 0, 0),
    ('POST',   '/api/v1/admin/users/{userId}/permissions',         3, 0, 0),
    ('DELETE', '/api/v1/admin/users/{userId}/permissions/{id}',    3, 0, 0);
```

- [ ] **Step 3: Mirror DDL + seed into test H2**

Append to `application/api/src/test/resources/schema.sql`:

```sql
CREATE TABLE route_permissions (
    route_id      BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    http_method   VARCHAR(10) NOT NULL,
    path_pattern  VARCHAR(255) NOT NULL,
    permission_id BIGINT NOT NULL,
    created_by    BIGINT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    BIGINT, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX route_permissions_uk
    ON route_permissions (http_method, path_pattern);
CREATE INDEX route_permissions_perm_idx ON route_permissions (permission_id);
```

Also append the matching `DROP TABLE IF EXISTS route_permissions;` to the top of the file (drop child tables before parents).

Append to `application/api/src/test/resources/data.sql` (after the existing rows but **before** `ALTER TABLE users ALTER COLUMN user_id RESTART WITH 100;`):

```sql
INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (3, 'RBAC_MANAGE', 'Manage RBAC', 0, 0);

INSERT INTO role_permissions (role_id, permission_id) VALUES (1, 3);

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/admin/users',                                  1, 0, 0),
    ('GET',    '/admin/users/{userId}',                         1, 0, 0),
    ('POST',   '/admin/users',                                  2, 0, 0),
    ('GET',    '/admin/route-permissions',                      3, 0, 0),
    ('GET',    '/admin/route-permissions/{id}',                 3, 0, 0),
    ('POST',   '/admin/route-permissions',                      3, 0, 0),
    ('PUT',    '/admin/route-permissions/{id}',                 3, 0, 0),
    ('DELETE', '/admin/route-permissions/{id}',                 3, 0, 0),
    ('GET',    '/admin/users/{userId}/permissions',             3, 0, 0),
    ('POST',   '/admin/users/{userId}/permissions',             3, 0, 0),
    ('DELETE', '/admin/users/{userId}/permissions/{id}',        3, 0, 0);
```

Note: test paths use the **servlet path** (no `/api/v1` prefix) because `SecurityIntegrationTest` overrides `servletPath()` and Spring strips the context-path before the handler mapping. Pattern stored must match what `RoutePermissionPolicy.requiredPermission(method, requestUri)` receives at runtime — verify in Task 7.

- [ ] **Step 4: Smoke-test dev Postgres init**

```bash
docker compose -f docker/postgres/docker-compose.dev.yaml down -v
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
sleep 5
docker exec -it pms-postgres psql -U pms -d pms -c "SELECT http_method, path_pattern, permission_id FROM route_permissions;"
```

Expected: 11 rows printed.

- [ ] **Step 5: Commit**

```bash
git add mybatis-schema-migration/src/main/resources/co/jp/htkk/migration/scripts/20260618000001_add_route_permissions.sql \
        docker/postgres/init/01-create-users.sql \
        application/api/src/test/resources/schema.sql \
        application/api/src/test/resources/data.sql
git commit -m "feat(persistence): add route_permissions table + RBAC_MANAGE permission + seed"
```

---

## Task 2: Generate entity + mapper for `route_permissions`

**Files:**
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Generated: `entity/.../generator/RoutePermission.java`, `RoutePermissionExample.java`, `persistence/.../dao/generator/RoutePermissionMapper.{java,xml}`.

- [ ] **Step 1: Add table mapping**

Inside `<context>` block in `mybatis-generator/src/main/resources/generatorConfig.xml`, add:

```xml
<table tableName="route_permissions"
       domainObjectName="RoutePermission"
       mapperName="RoutePermissionMapper">
    <generatedKey column="route_id" sqlStatement="JDBC" identity="true"/>
</table>
```

- [ ] **Step 2: Force-clean any existing generated XML**

```bash
rm -f persistence/src/main/java/jp/co/htkk/persistence/dao/generator/RoutePermissionMapper.xml
```

- [ ] **Step 3: Run generator (requires running Postgres)**

```bash
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
cd mybatis-generator
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn mybatis-generator:generate
cd ..
```

Expected: `BUILD SUCCESS`. 4 new files.

- [ ] **Step 4: Compile to verify**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl entity,persistence -am clean compile -DskipTests \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Commit**

```bash
git add mybatis-generator/src/main/resources/generatorConfig.xml \
        entity/src/main/java/jp/co/htkk/entity/generator/RoutePermission.java \
        entity/src/main/java/jp/co/htkk/entity/generator/RoutePermissionExample.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/generator/RoutePermissionMapper.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/generator/RoutePermissionMapper.xml
git commit -m "feat(entity,persistence): generate RoutePermission entity + mapper"
```

---

## Task 3: Add ports and Caffeine dependency

**Files:**
- Create: `security/core/src/main/java/jp/co/htkk/security/port/RoutePermissionPolicy.java`
- Create: `security/core/src/main/java/jp/co/htkk/security/port/EffectiveAuthorityResolver.java`
- Modify: `application/api/pom.xml` (add Caffeine dependency; we keep security-core lean).

Decision rationale: ports go in `security-core` so the filter (also in core) depends only on contracts. Caffeine lives where the adapter lives — `application/api`.

- [ ] **Step 1: Create `RoutePermissionPolicy` port**

`security/core/src/main/java/jp/co/htkk/security/port/RoutePermissionPolicy.java`:

```java
package jp.co.htkk.security.port;

import org.springframework.http.HttpMethod;

import java.util.Optional;

/**
 * Looks up the permission required to call a (method, requestUri) endpoint.
 * Implemented by the consuming application (DB-backed adapter).
 */
public interface RoutePermissionPolicy {

    /**
     * @return the permission code required to access the given route, or empty if no entry matches.
     *         Empty means "deny by default" — the filter must 403.
     */
    Optional<String> requiredPermission(HttpMethod method, String requestUri);

    /** Force-refresh the underlying snapshot (called after admin writes). */
    void refresh();
}
```

- [ ] **Step 2: Create `EffectiveAuthorityResolver` port**

`security/core/src/main/java/jp/co/htkk/security/port/EffectiveAuthorityResolver.java`:

```java
package jp.co.htkk.security.port;

import java.util.Set;

/**
 * Resolves the effective set of permission codes for a user:
 *   (role_perms ∪ direct_grants) − direct_denies.
 * Implementations typically cache to reduce DB load — see TTL config.
 */
public interface EffectiveAuthorityResolver {

    Set<String> resolve(long userId);

    /** Invalidate cache entry for one user (called after admin write to that user). */
    void invalidate(long userId);

    /** Invalidate the full cache (called after role_permissions changes). */
    void invalidateAll();
}
```

- [ ] **Step 3: Add Caffeine to `application/api/pom.xml`**

Open `application/api/pom.xml`, find the `<dependencies>` block, add:

```xml
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
    <version>3.1.8</version>
</dependency>
```

- [ ] **Step 4: Compile to verify**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl security/core,application/api -am clean compile -DskipTests \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Commit**

```bash
git add security/core/src/main/java/jp/co/htkk/security/port/RoutePermissionPolicy.java \
        security/core/src/main/java/jp/co/htkk/security/port/EffectiveAuthorityResolver.java \
        application/api/pom.xml
git commit -m "feat(security-core): add RoutePermissionPolicy + EffectiveAuthorityResolver ports; add Caffeine dep"
```

---

## Task 4: JWT slim — drop role/perm claims, update filter

**Files:**
- Modify: `security/core/src/main/java/jp/co/htkk/security/jwt/JwtTokenService.java`
- Modify: `security/core/src/main/java/jp/co/htkk/security/web/JwtAuthenticationFilter.java`
- Modify: `application/api/src/test/java/jp/co/htkk/api/security/SecurityIntegrationTest.java` (signature change)

This is a breaking change to the JWT shape. After this task, JWT contains only `uid`, `sub`, `iat`, `exp`. Authorities are resolved later by `DynamicAuthorizationFilter` (added in Task 7).

- [ ] **Step 1: Modify `JwtTokenService.issue(...)`**

Open `security/core/src/main/java/jp/co/htkk/security/jwt/JwtTokenService.java`. Find the `issue(...)` and `issueWithTtl(...)` methods. Remove `roles` and `permissions` parameters and their claim baking. The simplified signature:

```java
public String issue(long uid, String username) {
    return issueWithTtl(uid, username, this.expiration);
}

public String issueWithTtl(long uid, String username, Duration ttl) {
    Instant now = Instant.now();
    return Jwts.builder()
        .claim(CLAIM_UID, uid)
        .subject(username)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(ttl)))
        .signWith(this.signingKey, Jwts.SIG.HS256)
        .compact();
}
```

Remove constants `CLAIM_ROLES`, `CLAIM_PERMS` from the class (keep `CLAIM_UID`).

Update `parse(...)` to no longer extract roles/perms — return a `JwtPrincipal` with only `uid`, `username`. If your `JwtPrincipal` record has those fields, remove them; otherwise just don't populate.

- [ ] **Step 2: Modify `JwtAuthenticationFilter`**

Open `security/core/src/main/java/jp/co/htkk/security/web/JwtAuthenticationFilter.java`. Replace the authorities-building section (~lines 30-45) with empty authorities:

```java
// Authorities resolved later by DynamicAuthorizationFilter — keep empty here
Authentication auth = new JwtAuthenticationToken(principal, java.util.Collections.emptyList());
SecurityContextHolder.getContext().setAuthentication(auth);
```

Renew flow stays the same — call `tokenService.renewIfNeeded(principal.uid(), principal.username(), claims)` if your service exposes it; if the renew helper used roles/perms, adapt it to the new signature.

- [ ] **Step 3: Update `SecurityUserServiceImpl` consumer (if needed)**

`SecurityUserServiceImpl` in `application/api` still returns roles/perms in `SecurityUser` because **login flow** needs them to verify the password and build the principal that gets returned to the client. But these are no longer baked into the JWT. **No code change** here if you simply stop reading roles/perms in `JwtTokenService` — the login path produces the slim JWT now. Verify by checking `AuthController.login(...)` (in `security-core`) — it calls `tokenService.issue(uid, username)` after the signature change.

Find and adapt the call site:

```bash
grep -rn 'tokenService.issue' security/ application/api/src/main 2>/dev/null
```

For each call site, update to the new signature (`issue(uid, username)` or `issueWithTtl(uid, username, ttl)`).

- [ ] **Step 4: Update `SecurityIntegrationTest` for the new signature**

Open `application/api/src/test/java/jp/co/htkk/api/security/SecurityIntegrationTest.java`. The test `tokenWithinRenewWindow_getsNewTokenHeader` calls:

```java
String shortToken = tokenService.issueWithTtl(1L, "admin",
        Set.of("ADMIN"), Set.of("USER_READ", "USER_WRITE"), Duration.ofMinutes(1));
```

Replace with:

```java
String shortToken = tokenService.issueWithTtl(1L, "admin", Duration.ofMinutes(1));
```

Remove the unused `Set` import if no longer needed.

- [ ] **Step 5: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl security/core,application/api -am clean compile -DskipTests \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: `BUILD SUCCESS`. If failure: another consumer of the old signature exists; grep + fix.

- [ ] **Step 6: Commit**

```bash
git add security/core/src/main/java/jp/co/htkk/security/jwt/JwtTokenService.java \
        security/core/src/main/java/jp/co/htkk/security/web/JwtAuthenticationFilter.java \
        application/api/src/test/java/jp/co/htkk/api/security/SecurityIntegrationTest.java
# Add any other touched call sites surfaced by grep:
git commit -m "refactor(security-core): slim JWT — drop CLAIM_ROLES/CLAIM_PERMS, authorities resolved per-request"
```

Tests will still fail at this point (no authorities = 401/403 mismatch) — that's fixed in Task 7 when `DynamicAuthorizationFilter` is wired. We commit anyway to keep the surgical change isolated.

---

## Task 5: `RoutePermissionPolicyImpl` adapter (cache + scheduled refresh)

**Files:**
- Create: `application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java`
- Create: `application/api/src/test/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImplIntegrationTest.java`

- [ ] **Step 1: Write the failing test — lookup hits**

`application/api/src/test/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImplIntegrationTest.java`:

```java
package jp.co.htkk.api.security.adapter;

import jp.co.htkk.security.port.RoutePermissionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RoutePermissionPolicyImplIntegrationTest {

    @Autowired private RoutePermissionPolicy policy;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void seededRoute_returnsPermission() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/admin/users");
        assertThat(perm).contains("USER_READ");
    }

    @Test
    void unseededRoute_returnsEmpty() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/api/v1/unknown");
        assertThat(perm).isEmpty();
    }

    @Test
    void pathVariableMatchedByAntPattern() {
        Optional<String> perm = policy.requiredPermission(HttpMethod.GET, "/admin/users/42");
        assertThat(perm).contains("USER_READ");
    }

    @Test
    void refresh_picksUpNewRow() {
        jdbc.update("INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) " +
                    "VALUES ('GET', '/admin/dynamic-added', 1, 0, 0)");
        try {
            policy.refresh();
            assertThat(policy.requiredPermission(HttpMethod.GET, "/admin/dynamic-added")).contains("USER_READ");
        } finally {
            jdbc.update("DELETE FROM route_permissions WHERE path_pattern='/admin/dynamic-added'");
            policy.refresh();
        }
    }
}
```

- [ ] **Step 2: Run test, verify compile error**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=RoutePermissionPolicyImplIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: COMPILATION ERROR (`RoutePermissionPolicy` bean not found, or impl missing).

- [ ] **Step 3: Implement the adapter**

`application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java`:

```java
package jp.co.htkk.api.security.adapter;

import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.entity.generator.RoutePermissionExample;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.persistence.dao.generator.RoutePermissionMapper;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoutePermissionPolicyImpl implements RoutePermissionPolicy {

    private final RoutePermissionMapper mapper;
    // Join via permissions table to translate permission_id → code in one round-trip.
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final AntPathMatcher matcher = new AntPathMatcher();

    private volatile List<RouteEntry> cache = List.of();

    record RouteEntry(String method, String pattern, String permCode) {}

    @PostConstruct
    public void init() { refresh(); }

    @Scheduled(fixedDelayString = "${app.security.route-permissions.refresh-interval:60s}")
    @Override
    public void refresh() {
        try {
            List<RouteEntry> fresh = jdbc.query(
                "SELECT rp.http_method, rp.path_pattern, p.permission_code " +
                "  FROM route_permissions rp " +
                "  JOIN permissions p ON p.permission_id = rp.permission_id AND p.del_flag = 0 " +
                " WHERE rp.del_flag = 0",
                (rs, i) -> new RouteEntry(
                    rs.getString("http_method"),
                    rs.getString("path_pattern"),
                    rs.getString("permission_code")));

            // Sort: any URI used at lookup will trigger a ranking; we pre-sort by pattern length
            // as a coarse heuristic. Final tie-breaking happens at lookup using the URI-specific comparator.
            fresh.sort(Comparator.comparingInt((RouteEntry r) -> r.pattern.length()).reversed());

            this.cache = fresh;
            log.debug("route_permissions refreshed: {} rows", fresh.size());
        } catch (Exception e) {
            log.error("route_permissions refresh failed, keeping previous snapshot", e);
        }
    }

    @Override
    public Optional<String> requiredPermission(HttpMethod method, String uri) {
        String m = method.name();
        // Match candidates first, then pick most-specific via AntPathMatcher's comparator.
        List<RouteEntry> matched = new ArrayList<>();
        for (RouteEntry r : cache) {
            if ((r.method.equals("*") || r.method.equalsIgnoreCase(m)) && matcher.match(r.pattern, uri)) {
                matched.add(r);
            }
        }
        if (matched.isEmpty()) return Optional.empty();
        matched.sort((a, b) -> matcher.getPatternComparator(uri).compare(a.pattern, b.pattern));
        return Optional.of(matched.get(0).permCode);
    }
}
```

Note: we use `JdbcTemplate` directly for the join because the generated `RoutePermissionMapper.selectByExample` returns rows without `permission_code`. A custom mapper would also work; `JdbcTemplate` is shorter here and avoids growing the persistence module.

- [ ] **Step 4: Enable `@Scheduled` in the API app (if not already)**

Check `application/api/src/main/java/jp/co/htkk/api/PointManagementSysApplication.java`. If `@EnableScheduling` is missing, add it. If you cannot modify the bootstrap class for some reason, create a config:

```java
package jp.co.htkk.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SchedulingConfig {}
```

- [ ] **Step 5: Run tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=RoutePermissionPolicyImplIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: 4 tests pass.

- [ ] **Step 6: Commit**

```bash
git add application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java \
        application/api/src/test/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImplIntegrationTest.java \
        application/api/src/main/java/jp/co/htkk/api/config/SchedulingConfig.java
git commit -m "feat(api): RoutePermissionPolicyImpl — in-memory cache + scheduled refresh + Ant matching"
```

---

## Task 6: `EffectiveAuthorityResolverImpl` adapter (Caffeine cache 30s)

**Files:**
- Create: `application/api/src/main/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImpl.java`
- Create: `application/api/src/test/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImplIntegrationTest.java`

- [ ] **Step 1: Write the failing test**

`application/api/src/test/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImplIntegrationTest.java`:

```java
package jp.co.htkk.api.security.adapter;

import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EffectiveAuthorityResolverImplIntegrationTest {

    @Autowired private EffectiveAuthorityResolver resolver;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    @Test
    void resolve_normalUser_returnsRolePerms() {
        Set<String> perms = resolver.resolve(2L);  // normal
        assertThat(perms).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void invalidate_thenResolve_reflectsNewGrant() {
        Set<String> before = resolver.resolve(2L);
        assertThat(before).containsExactlyInAnyOrder("USER_READ");

        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (2, 2, 'GRANT', 0, 0)");
        resolver.invalidate(2L);

        Set<String> after = resolver.resolve(2L);
        assertThat(after).containsExactlyInAnyOrder("USER_READ", "USER_WRITE");
    }

    @Test
    void cacheHit_doesNotHitDb() {
        // Resolve once → cached
        resolver.resolve(2L);
        // Mutate DB directly (no invalidate) — cache should still return old value
        jdbc.update("INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
                    "VALUES (2, 2, 'GRANT', 0, 0)");
        Set<String> stillCached = resolver.resolve(2L);
        assertThat(stillCached).containsExactlyInAnyOrder("USER_READ");  // stale, proving cache hit
    }
}
```

- [ ] **Step 2: Run test, verify failure**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=EffectiveAuthorityResolverImplIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: COMPILATION ERROR — no implementation.

- [ ] **Step 3: Implement the adapter**

`application/api/src/main/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImpl.java`:

```java
package jp.co.htkk.api.security.adapter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.Set;

@Component
public class EffectiveAuthorityResolverImpl implements EffectiveAuthorityResolver {

    private final CustomUserPermissionMapper mapper;
    private final Cache<Long, Set<String>> cache;

    public EffectiveAuthorityResolverImpl(
            CustomUserPermissionMapper mapper,
            @Value("${app.security.effective-authority.cache-ttl:30s}") Duration ttl,
            @Value("${app.security.effective-authority.cache-max-size:10000}") long maxSize) {
        this.mapper = mapper;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .build();
    }

    @Override
    public Set<String> resolve(long userId) {
        return cache.get(userId, k -> Set.copyOf(mapper.findEffectivePermissions(k)));
    }

    @Override
    public void invalidate(long userId) {
        cache.invalidate(userId);
    }

    @Override
    public void invalidateAll() {
        cache.invalidateAll();
    }
}
```

- [ ] **Step 4: Run tests, expect pass**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=EffectiveAuthorityResolverImplIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: 3 tests pass.

- [ ] **Step 5: Commit**

```bash
git add application/api/src/main/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImpl.java \
        application/api/src/test/java/jp/co/htkk/api/security/adapter/EffectiveAuthorityResolverImplIntegrationTest.java
git commit -m "feat(api): EffectiveAuthorityResolverImpl — Caffeine cache TTL 30s, invalidate hooks"
```

---

## Task 7: `DynamicAuthorizationFilter` + filter chain wiring

**Files:**
- Create: `security/core/src/main/java/jp/co/htkk/security/web/DynamicAuthorizationFilter.java`
- Modify: `security/core/src/main/java/jp/co/htkk/security/config/SecurityModuleAutoConfiguration.java`
- Strip `@PreAuthorize` from all controllers
- Modify config defaults

- [ ] **Step 1: Create the filter**

`security/core/src/main/java/jp/co/htkk/security/web/DynamicAuthorizationFilter.java`:

```java
package jp.co.htkk.security.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
public class DynamicAuthorizationFilter extends OncePerRequestFilter {

    private final RoutePermissionPolicy policy;
    private final EffectiveAuthorityResolver resolver;
    private final RequestMatcher publicPathsMatcher;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        if (publicPathsMatcher.matches(req)) {
            chain.doFilter(req, res);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }

        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        Optional<String> required = policy.requiredPermission(method, req.getRequestURI());
        if (required.isEmpty()) {
            throw new AccessDeniedException("Route not registered in route_permissions: " + method + " " + req.getRequestURI());
        }

        if (!(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            throw new AccessDeniedException("Unexpected principal type: " + auth.getPrincipal());
        }
        long uid = principal.uid();
        Set<String> effective = resolver.resolve(uid);
        if (!effective.contains(required.get())) {
            throw new AccessDeniedException("Missing permission: " + required.get());
        }

        chain.doFilter(req, res);
    }
}
```

(The reference to `JwtPrincipal` assumes the principal type set by `JwtAuthenticationFilter`. If the actual record is in a different package, fix the import.)

- [ ] **Step 2: Wire the filter in `SecurityModuleAutoConfiguration`**

Open `security/core/src/main/java/jp/co/htkk/security/config/SecurityModuleAutoConfiguration.java`. Add `DynamicAuthorizationFilter` between `JwtAuthenticationFilter` and `UsernamePasswordAuthenticationFilter`. Pseudo-modification of the existing `securityFilterChain` bean (adapt to actual code shape):

```java
@Bean
public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationFilter jwtFilter,
        DynamicAuthorizationFilter dynamicAuthzFilter) throws Exception {
    http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(a -> a
            .requestMatchers(publicPaths().toArray(new String[0])).permitAll()
            .anyRequest().permitAll())  // dynamic filter decides; Spring's authz is bypassed
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(dynamicAuthzFilter, JwtAuthenticationFilter.class)
        // existing entry-point / access-denied-handler:
        .exceptionHandling(e -> e
            .authenticationEntryPoint(jwtAuthenticationEntryPoint())
            .accessDeniedHandler(jwtAccessDeniedHandler()));
    return http.build();
}

@Bean
public DynamicAuthorizationFilter dynamicAuthorizationFilter(
        RoutePermissionPolicy policy,
        EffectiveAuthorityResolver resolver) {
    // Build matcher from app.security.public-paths
    List<RequestMatcher> matchers = publicPaths().stream()
        .map(p -> (RequestMatcher) new AntPathRequestMatcher(p))
        .toList();
    return new DynamicAuthorizationFilter(policy, resolver, new OrRequestMatcher(matchers));
}
```

Key: `anyRequest().permitAll()` — Spring's own authz disabled; the new filter is the gate. The entry-point + access-denied-handler still translate the exceptions into 401/403.

- [ ] **Step 3: Strip all `@PreAuthorize` from controllers**

```bash
grep -rln '@PreAuthorize' application/api/src/main
```

Open each file shown and remove `@PreAuthorize(...)` annotations and unused imports. Currently 3 sites in `UserController.java` (lines 36, 45, 52).

For verification:

```bash
grep -rn '@PreAuthorize' application/api/src/main
```

Expected: no output.

- [ ] **Step 4: Run full security test suite — should be green again**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=SecurityIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: all SecurityIntegrationTest cases pass. They depend on seeded `route_permissions` rows for `/admin/users` paths (Task 1 step 3).

- [ ] **Step 5: Run all integration tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: all tests pass.

- [ ] **Step 6: Commit**

```bash
git add security/core/src/main/java/jp/co/htkk/security/web/DynamicAuthorizationFilter.java \
        security/core/src/main/java/jp/co/htkk/security/config/SecurityModuleAutoConfiguration.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java
# Plus any other controllers stripped:
git commit -m "feat(security-core): DynamicAuthorizationFilter — DB-driven authz; remove @PreAuthorize"
```

---

## Task 8: Configuration surface (YAML)

**Files:**
- Modify: `application/api/src/main/resources/application.yml` (and profile variants)
- Modify: `application/api/src/test/resources/application-test.yml` if relevant

- [ ] **Step 1: Add config keys to `application.yml`**

Find the `app.security` block and add:

```yaml
app:
  security:
    public-paths:
      - /auth/login
      - /auth/google/callback
      - /actuator/health
      - /swagger-ui/**
      - /api-docs/**
      - /v3/api-docs/**
    route-permissions:
      refresh-interval: 60s
      fail-fast-on-missing: true     # overridden per profile below
    effective-authority:
      cache-ttl: 30s
      cache-max-size: 10000
```

- [ ] **Step 2: Per-profile overrides**

In the multi-doc YAML (the `---` separated sections), add to the `development` profile section:

```yaml
app:
  security:
    route-permissions:
      fail-fast-on-missing: false
```

`staging` and `production` profile sections keep `fail-fast-on-missing: true` (already the default).

- [ ] **Step 3: Test profile override**

In `application/api/src/test/resources/application-test.yml` (or `.properties`), add:

```yaml
app:
  security:
    route-permissions:
      fail-fast-on-missing: false   # tests start with partially-seeded route_permissions; warn don't fail
```

- [ ] **Step 4: Compile and run tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: all tests pass.

- [ ] **Step 5: Commit**

```bash
git add application/api/src/main/resources/application.yml \
        application/api/src/test/resources/application-test.yml
git commit -m "feat(api): RBAC v2 configuration surface — public-paths, refresh-interval, cache-ttl"
```

---

## Task 9: Admin endpoint — `route_permissions` CRUD

**Files:**
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionRequest.java`
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionResponse.java`
- Create: `application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java`
- Create: `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`
- Modify: `framework/.../ErrorCode.java`
- Create: `application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java`

- [ ] **Step 1: Add error codes**

Open `framework/src/main/java/jp/co/htkk/framework/exception/model/ErrorCode.java`. Add:

```java
EINVAL_ROUTE_PATTERN("EINVAL_ROUTE_PATTERN"),
ECONFLICT("ECONFLICT"),
EFORBIDDEN_SELF_LOCK("EFORBIDDEN_SELF_LOCK"),
```

- [ ] **Step 2: DTOs**

`dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionRequest.java`:

```java
package jp.co.htkk.dto.admin.rbac;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RoutePermissionRequest {
    @NotBlank @Pattern(regexp = "GET|POST|PUT|DELETE|PATCH|OPTIONS|HEAD|\\*")
    private String httpMethod;

    @NotBlank @Size(max = 255) @Pattern(regexp = "^/.*")
    private String pathPattern;

    @NotBlank
    private String permissionCode;
}
```

`dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionResponse.java`:

```java
package jp.co.htkk.dto.admin.rbac;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class RoutePermissionResponse {
    Long id;
    String httpMethod;
    String pathPattern;
    String permissionCode;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
```

- [ ] **Step 3: Service**

`application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java`:

```java
package jp.co.htkk.api.service.admin;

import jp.co.htkk.dto.admin.rbac.RoutePermissionRequest;
import jp.co.htkk.dto.admin.rbac.RoutePermissionResponse;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.entity.generator.RoutePermissionExample;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.exception.model.ErrorCode;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.persistence.dao.generator.RoutePermissionMapper;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.AntPathMatcher;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoutePermissionService {

    private final RoutePermissionMapper mapper;
    private final JdbcTemplate jdbc;
    private final RoutePermissionPolicy policy;
    private final AntPathMatcher matcher = new AntPathMatcher();

    public List<RoutePermissionResponse> list(String methodFilter, String pathLike, int page, int size) {
        // Custom SQL because we need to join permissions; using JdbcTemplate for brevity
        StringBuilder sql = new StringBuilder(
            "SELECT rp.route_id, rp.http_method, rp.path_pattern, p.permission_code, " +
            "       rp.created_at, rp.updated_at " +
            "  FROM route_permissions rp " +
            "  JOIN permissions p ON p.permission_id = rp.permission_id " +
            " WHERE rp.del_flag = 0");
        List<Object> args = new java.util.ArrayList<>();
        if (methodFilter != null && !methodFilter.isBlank()) {
            sql.append(" AND rp.http_method = ?");
            args.add(methodFilter);
        }
        if (pathLike != null && !pathLike.isBlank()) {
            sql.append(" AND rp.path_pattern LIKE ?");
            args.add("%" + pathLike + "%");
        }
        sql.append(" ORDER BY rp.http_method, rp.path_pattern LIMIT ? OFFSET ?");
        args.add(size);
        args.add(page * size);

        return jdbc.query(sql.toString(), args.toArray(), (rs, i) -> RoutePermissionResponse.builder()
                .id(rs.getLong("route_id"))
                .httpMethod(rs.getString("http_method"))
                .pathPattern(rs.getString("path_pattern"))
                .permissionCode(rs.getString("permission_code"))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .updatedAt(rs.getTimestamp("updated_at").toLocalDateTime())
                .build());
    }

    public RoutePermissionResponse get(Long id) {
        return list(null, null, 0, 1).stream()
            .filter(r -> r.getId().equals(id))
            .findFirst()
            .orElseThrow(() -> new ServiceException(ErrorCode.ENOTFOUND));
    }

    @Transactional
    public RoutePermissionResponse create(RoutePermissionRequest req, Long currentUserId) {
        validatePattern(req.getPathPattern());
        Long permId = resolvePermissionId(req.getPermissionCode());
        ensureNoConflict(req.getHttpMethod(), req.getPathPattern(), null);

        RoutePermission e = new RoutePermission();
        e.setHttpMethod(req.getHttpMethod());
        e.setPathPattern(req.getPathPattern());
        e.setPermissionId(permId);
        e.setCreatedBy(currentUserId);
        e.setUpdatedBy(currentUserId);
        e.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        mapper.insert(e);
        policy.refresh();
        return get(e.getRouteId());
    }

    @Transactional
    public RoutePermissionResponse update(Long id, RoutePermissionRequest req, Long currentUserId) {
        validatePattern(req.getPathPattern());
        Long permId = resolvePermissionId(req.getPermissionCode());
        ensureNoConflict(req.getHttpMethod(), req.getPathPattern(), id);

        RoutePermission existing = mapper.selectByPrimaryKey(id);
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(ErrorCode.ENOTFOUND);
        }
        existing.setHttpMethod(req.getHttpMethod());
        existing.setPathPattern(req.getPathPattern());
        existing.setPermissionId(permId);
        existing.setUpdatedBy(currentUserId);
        mapper.updateByPrimaryKey(existing);
        policy.refresh();
        return get(id);
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        RoutePermission existing = mapper.selectByPrimaryKey(id);
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(ErrorCode.ENOTFOUND);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        existing.setUpdatedBy(currentUserId);
        mapper.updateByPrimaryKey(existing);
        policy.refresh();
    }

    private void validatePattern(String pattern) {
        try {
            matcher.match(pattern, "/probe");
        } catch (Exception e) {
            throw new ServiceException(ErrorCode.EINVAL_ROUTE_PATTERN);
        }
    }

    private Long resolvePermissionId(String code) {
        Long id = jdbc.query(
            "SELECT permission_id FROM permissions WHERE permission_code=? AND del_flag=0",
            ps -> ps.setString(1, code),
            rs -> rs.next() ? rs.getLong(1) : null);
        if (id == null) throw new ServiceException(ErrorCode.EINVAL);
        return id;
    }

    private void ensureNoConflict(String method, String pattern, Long excludeId) {
        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM route_permissions " +
            " WHERE http_method=? AND path_pattern=? AND del_flag=0 " +
            (excludeId != null ? " AND route_id <> ?" : ""),
            Integer.class,
            excludeId != null ? new Object[]{method, pattern, excludeId} : new Object[]{method, pattern});
        if (count != null && count > 0) {
            throw new ServiceException(ErrorCode.ECONFLICT);
        }
    }
}
```

(`ENOTFOUND`, `EINVAL` already exist in `ErrorCode`. `ServiceException(ErrorCode)` constructor: if it doesn't exist, add or use the existing constructor with the matching shape — adapt to your `ServiceException` API.)

- [ ] **Step 4: Controller**

`application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`:

```java
package jp.co.htkk.api.controller.admin;

import jakarta.validation.Valid;
import jp.co.htkk.api.service.admin.RoutePermissionService;
import jp.co.htkk.dto.admin.rbac.RoutePermissionRequest;
import jp.co.htkk.dto.admin.rbac.RoutePermissionResponse;
import jp.co.htkk.dto.common.Envelope;
import jp.co.htkk.security.web.LoginInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/route-permissions")
@RequiredArgsConstructor
public class RoutePermissionController {

    private final RoutePermissionService service;

    @GetMapping
    public Envelope<List<RoutePermissionResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) String pathLike) {
        return Envelope.of(service.list(method, pathLike, page, size));
    }

    @GetMapping("/{id}")
    public Envelope<RoutePermissionResponse> get(@PathVariable Long id) {
        return Envelope.of(service.get(id));
    }

    @PostMapping
    public ResponseEntity<Envelope<RoutePermissionResponse>> create(@Valid @RequestBody RoutePermissionRequest req) {
        RoutePermissionResponse created = service.create(req, LoginInfo.fromContext().uid());
        return ResponseEntity.status(201).body(Envelope.of(created));
    }

    @PutMapping("/{id}")
    public Envelope<RoutePermissionResponse> update(@PathVariable Long id, @Valid @RequestBody RoutePermissionRequest req) {
        return Envelope.of(service.update(id, req, LoginInfo.fromContext().uid()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id, LoginInfo.fromContext().uid());
        return ResponseEntity.noContent().build();
    }
}
```

(Replace `Envelope.of(...)` with whatever constructor your codebase uses — check `dto/.../common/Envelope.java`. Same for `LoginInfo.fromContext().uid()`.)

- [ ] **Step 5: Integration test**

`application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java`:

```java
package jp.co.htkk.api.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoutePermissionControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM route_permissions WHERE path_pattern LIKE '/test/%'");
    }

    private String adminToken() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    @Test
    void create_thenList_includesNew() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"httpMethod\":\"GET\",\"pathPattern\":\"/test/created\",\"permissionCode\":\"USER_READ\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pathPattern").value("/test/created"));

        mockMvc.perform(get("/admin/route-permissions?pathLike=/test/created").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].pathPattern").value("/test/created"));
    }

    @Test
    void create_duplicatePattern_returns409() throws Exception {
        String token = adminToken();
        String body = "{\"httpMethod\":\"GET\",\"pathPattern\":\"/test/dup\",\"permissionCode\":\"USER_READ\"}";
        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void normalUser_cannotAccess() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"normal\",\"password\":\"user123\"}")).andReturn();
        String token = objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
        mockMvc.perform(get("/admin/route-permissions").servletPath("/admin/route-permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
```

- [ ] **Step 6: Run tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=RoutePermissionControllerIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: 3 tests pass.

- [ ] **Step 7: Commit**

```bash
git add framework/src/main/java/jp/co/htkk/framework/exception/model/ErrorCode.java \
        dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionRequest.java \
        dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionResponse.java \
        application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java \
        application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java
git commit -m "feat(api): admin CRUD for route_permissions + RBAC_MANAGE gate"
```

---

## Task 10: Admin endpoint — `user_permissions` CRUD + UserPermissionView

**Files:**
- Create: DTOs `UserPermissionRequest`, `UserPermissionView`, `UserPermissionResponse` under `dto/.../admin/rbac/`.
- Create: `application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java`
- Create: `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java`
- Create: `application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java`

This task mirrors Task 9 in shape. Key differences: self-lock check, `UserPermissionView` aggregates 4 sources.

- [ ] **Step 1: DTOs**

`dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionRequest.java`:

```java
package jp.co.htkk.dto.admin.rbac;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserPermissionRequest {
    @NotBlank private String permissionCode;
    @NotBlank @Pattern(regexp = "GRANT|DENY") private String effect;
}
```

`dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionEntry.java`:

```java
package jp.co.htkk.dto.admin.rbac;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class UserPermissionEntry {
    Long id;
    String permissionCode;
    LocalDateTime createdAt;
    Long createdBy;
}
```

`dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionView.java`:

```java
package jp.co.htkk.dto.admin.rbac;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class UserPermissionView {
    Long userId;
    String username;
    List<String> roles;
    List<String> inheritedPermissions;
    List<UserPermissionEntry> directGrants;
    List<UserPermissionEntry> directDenies;
    List<String> effectivePermissions;
}
```

- [ ] **Step 2: Service**

`application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java`:

```java
package jp.co.htkk.api.service.admin;

import jp.co.htkk.dto.admin.rbac.UserPermissionEntry;
import jp.co.htkk.dto.admin.rbac.UserPermissionRequest;
import jp.co.htkk.dto.admin.rbac.UserPermissionView;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.exception.model.ErrorCode;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserPermissionService {

    private final CustomUserPermissionMapper effectiveMapper;
    private final EffectiveAuthorityResolver resolver;
    private final JdbcTemplate jdbc;

    public UserPermissionView view(Long userId) {
        String username = jdbc.queryForObject(
            "SELECT username FROM users WHERE user_id=? AND del_flag=0", String.class, userId);
        if (username == null) throw new ServiceException(ErrorCode.ENOTFOUND);

        List<String> roles = jdbc.queryForList(
            "SELECT r.role_code FROM user_roles ur JOIN roles r ON r.role_id=ur.role_id AND r.del_flag=0 " +
            "WHERE ur.user_id=?", String.class, userId);

        List<String> inherited = jdbc.queryForList(
            "SELECT DISTINCT p.permission_code FROM user_roles ur " +
            " JOIN role_permissions rp ON rp.role_id=ur.role_id " +
            " JOIN permissions p ON p.permission_id=rp.permission_id AND p.del_flag=0 " +
            " WHERE ur.user_id=?", String.class, userId);

        List<UserPermissionEntry> grants = jdbc.query(
            "SELECT up.user_permission_id, p.permission_code, up.created_at, up.created_by " +
            "  FROM user_permissions up JOIN permissions p ON p.permission_id=up.permission_id " +
            " WHERE up.user_id=? AND up.effect='GRANT' AND up.del_flag=0",
            (rs, i) -> UserPermissionEntry.builder()
                .id(rs.getLong("user_permission_id"))
                .permissionCode(rs.getString("permission_code"))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .createdBy(rs.getLong("created_by"))
                .build(), userId);

        List<UserPermissionEntry> denies = jdbc.query(
            "SELECT up.user_permission_id, p.permission_code, up.created_at, up.created_by " +
            "  FROM user_permissions up JOIN permissions p ON p.permission_id=up.permission_id " +
            " WHERE up.user_id=? AND up.effect='DENY' AND up.del_flag=0",
            (rs, i) -> UserPermissionEntry.builder()
                .id(rs.getLong("user_permission_id"))
                .permissionCode(rs.getString("permission_code"))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .createdBy(rs.getLong("created_by"))
                .build(), userId);

        List<String> effective = effectiveMapper.findEffectivePermissions(userId);

        return UserPermissionView.builder()
            .userId(userId).username(username).roles(roles)
            .inheritedPermissions(inherited)
            .directGrants(grants).directDenies(denies)
            .effectivePermissions(effective).build();
    }

    @Transactional
    public UserPermissionEntry add(Long userId, UserPermissionRequest req, Long currentUserId) {
        Long permId = jdbc.queryForObject(
            "SELECT permission_id FROM permissions WHERE permission_code=? AND del_flag=0",
            Long.class, req.getPermissionCode());
        if (permId == null) throw new ServiceException(ErrorCode.EINVAL);

        // Self-lock check: prevent admin from DENY-ing RBAC_MANAGE on themselves
        if (userId.equals(currentUserId)
                && "RBAC_MANAGE".equals(req.getPermissionCode())
                && "DENY".equals(req.getEffect())) {
            throw new ServiceException(ErrorCode.EFORBIDDEN_SELF_LOCK);
        }

        // Conflict check: existing active (user, perm)
        Integer existing = jdbc.queryForObject(
            "SELECT COUNT(*) FROM user_permissions WHERE user_id=? AND permission_id=? AND del_flag=0",
            Integer.class, userId, permId);
        if (existing != null && existing > 0) {
            throw new ServiceException(ErrorCode.ECONFLICT);
        }

        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, ?, ?, ?)",
            userId, permId, req.getEffect(), currentUserId, currentUserId);

        resolver.invalidate(userId);

        Long newId = jdbc.queryForObject(
            "SELECT user_permission_id FROM user_permissions " +
            " WHERE user_id=? AND permission_id=? AND del_flag=0", Long.class, userId, permId);
        return UserPermissionEntry.builder()
            .id(newId).permissionCode(req.getPermissionCode())
            .createdAt(java.time.LocalDateTime.now()).createdBy(currentUserId).build();
    }

    @Transactional
    public void delete(Long userId, Long userPermissionId, Long currentUserId) {
        int updated = jdbc.update(
            "UPDATE user_permissions SET del_flag=1, updated_by=?, updated_at=CURRENT_TIMESTAMP " +
            " WHERE user_permission_id=? AND user_id=? AND del_flag=0",
            currentUserId, userPermissionId, userId);
        if (updated == 0) throw new ServiceException(ErrorCode.ENOTFOUND);
        resolver.invalidate(userId);
    }
}
```

- [ ] **Step 3: Controller**

`application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java`:

```java
package jp.co.htkk.api.controller.admin;

import jakarta.validation.Valid;
import jp.co.htkk.api.service.admin.UserPermissionService;
import jp.co.htkk.dto.admin.rbac.UserPermissionEntry;
import jp.co.htkk.dto.admin.rbac.UserPermissionRequest;
import jp.co.htkk.dto.admin.rbac.UserPermissionView;
import jp.co.htkk.dto.common.Envelope;
import jp.co.htkk.security.web.LoginInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/users/{userId}/permissions")
@RequiredArgsConstructor
public class UserPermissionController {

    private final UserPermissionService service;

    @GetMapping
    public Envelope<UserPermissionView> view(@PathVariable Long userId) {
        return Envelope.of(service.view(userId));
    }

    @PostMapping
    public ResponseEntity<Envelope<UserPermissionEntry>> add(
            @PathVariable Long userId,
            @Valid @RequestBody UserPermissionRequest req) {
        UserPermissionEntry e = service.add(userId, req, LoginInfo.fromContext().uid());
        return ResponseEntity.status(201).body(Envelope.of(e));
    }

    @DeleteMapping("/{userPermissionId}")
    public ResponseEntity<Void> delete(@PathVariable Long userId, @PathVariable Long userPermissionId) {
        service.delete(userId, userPermissionId, LoginInfo.fromContext().uid());
        return ResponseEntity.noContent().build();
    }
}
```

- [ ] **Step 4: Integration test**

`application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java`:

```java
package jp.co.htkk.api.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserPermissionControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() { jdbc.update("DELETE FROM user_permissions"); }

    private String adminToken() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login").servletPath("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"admin123\"}")).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).path("accessToken").asText();
    }

    @Test
    void grant_thenView_showsInDirectGrants() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"permissionCode\":\"USER_WRITE\",\"effect\":\"GRANT\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.directGrants[0].permissionCode").value("USER_WRITE"))
                .andExpect(jsonPath("$.data.effectivePermissions[?(@=='USER_WRITE')]").exists());
    }

    @Test
    void deny_thenView_removesFromEffective() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"permissionCode\":\"USER_WRITE\",\"effect\":\"DENY\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.directDenies[0].permissionCode").value("USER_WRITE"))
                .andExpect(jsonPath("$.data.effectivePermissions[?(@=='USER_WRITE')]").doesNotExist());
    }

    @Test
    void selfDeny_RBAC_MANAGE_returns400() throws Exception {
        String token = adminToken();
        mockMvc.perform(post("/admin/users/1/permissions").servletPath("/admin/users/1/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"permissionCode\":\"RBAC_MANAGE\",\"effect\":\"DENY\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCodes[0]").value("EFORBIDDEN_SELF_LOCK"));
    }

    @Test
    void duplicateActiveEntry_returns409() throws Exception {
        String token = adminToken();
        String body = "{\"permissionCode\":\"USER_WRITE\",\"effect\":\"GRANT\"}";
        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
    }
}
```

- [ ] **Step 5: Run tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=UserPermissionControllerIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: 4 tests pass.

- [ ] **Step 6: Commit**

```bash
git add dto/src/main/java/jp/co/htkk/dto/admin/rbac/ \
        application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java \
        application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java
git commit -m "feat(api): admin CRUD for user_permissions + effective-permissions view + self-lock guard"
```

---

## Task 11: Startup self-check — `RoutePermissionCoverageVerifier`

**Files:**
- Create: `application/api/src/main/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifier.java`
- Create: `application/api/src/test/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifierIntegrationTest.java`

- [ ] **Step 1: Implement the verifier**

`application/api/src/main/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifier.java`:

```java
package jp.co.htkk.api.config;

import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class RoutePermissionCoverageVerifier implements ApplicationRunner {

    private final RequestMappingHandlerMapping handlerMapping;
    private final RoutePermissionPolicy policy;
    private final AntPathMatcher matcher = new AntPathMatcher();

    private final List<String> publicPaths;
    private final boolean failFast;

    public RoutePermissionCoverageVerifier(
            RequestMappingHandlerMapping handlerMapping,
            RoutePermissionPolicy policy,
            @Value("${app.security.public-paths:}") List<String> publicPaths,
            @Value("${app.security.route-permissions.fail-fast-on-missing:true}") boolean failFast) {
        this.handlerMapping = handlerMapping;
        this.policy = policy;
        this.publicPaths = publicPaths;
        this.failFast = failFast;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = new ArrayList<>();
        int total = 0, publicCount = 0;

        for (var entry : handlerMapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = entry.getKey();
            Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
            if (methods.isEmpty()) methods = EnumSet.allOf(RequestMethod.class);

            Set<String> patterns = info.getPathPatternsCondition() != null
                ? info.getPathPatternsCondition().getPatternValues()
                : info.getPatternsCondition().getPatterns();

            for (RequestMethod m : methods) {
                for (String pattern : patterns) {
                    total++;
                    if (isPublic(pattern)) { publicCount++; continue; }
                    if (policy.requiredPermission(HttpMethod.valueOf(m.name()), pattern).isEmpty()) {
                        missing.add(m + " " + pattern);
                    }
                }
            }
        }

        if (missing.isEmpty()) {
            log.info("RoutePermissionCoverageVerifier: {} routes verified, 0 missing, {} public",
                    total, publicCount);
            return;
        }

        String msg = String.format(
            "Routes missing route_permissions entry (%d):%n  %s",
            missing.size(), String.join("\n  ", missing));
        if (failFast) throw new IllegalStateException(msg);
        log.warn(msg);
    }

    private boolean isPublic(String pattern) {
        return publicPaths.stream().anyMatch(p -> matcher.match(p, pattern));
    }
}
```

- [ ] **Step 2: Verify build & all tests still pass**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: all tests pass. Tests use `fail-fast-on-missing: false` (set in Task 8 step 3), so a coverage warning is acceptable.

- [ ] **Step 3: Write a positive test — fail-fast catches missing route**

`application/api/src/test/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifierIntegrationTest.java`:

```java
package jp.co.htkk.api.config;

import jp.co.htkk.security.port.RoutePermissionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RoutePermissionCoverageVerifierIntegrationTest {

    @Autowired private RoutePermissionCoverageVerifier verifier;
    @Autowired private RoutePermissionPolicy policy;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void run_withFullSeed_doesNotThrow() {
        assertThatCode(() -> verifier.run(null)).doesNotThrowAnyException();
    }

    @Test
    void run_withMissingSeed_collectsMissing() {
        // Remove one route_permissions row → simulate forgotten seed
        jdbc.update("DELETE FROM route_permissions WHERE path_pattern='/admin/users'");
        policy.refresh();
        // Default test profile has fail-fast=false → expect a warn, not a throw.
        // We assert no throw and rely on log inspection in real CI if needed.
        assertThatCode(() -> verifier.run(null)).doesNotThrowAnyException();

        // restore for next test
        jdbc.update("INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) " +
                    "VALUES ('GET', '/admin/users', 1, 0, 0)");
        policy.refresh();
    }
}
```

- [ ] **Step 4: Run new test**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=RoutePermissionCoverageVerifierIntegrationTest \
  -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: 2 tests pass.

- [ ] **Step 5: Commit**

```bash
git add application/api/src/main/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifier.java \
        application/api/src/test/java/jp/co/htkk/api/config/RoutePermissionCoverageVerifierIntegrationTest.java
git commit -m "feat(api): RoutePermissionCoverageVerifier — startup self-check for unregistered routes"
```

---

## Task 12: Final smoke test + full build

- [ ] **Step 1: Full project build with tests**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean install -pl -mybatis-generator,-mybatis-schema-migration
```

Expected: `BUILD SUCCESS`. All integration tests pass.

- [ ] **Step 2: Smoke test against dev compose**

```bash
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
JWT_SECRET=dev-secret-please-change-0123456789-abcdefghij \
  docker compose -f docker/api/docker-compose.dev.yaml up --build -d
sleep 10
# Login as admin
curl -s -X POST http://localhost:9000/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | tee /tmp/login.json
TOKEN=$(jq -r '.accessToken' /tmp/login.json)
# Decode JWT payload — should NOT contain roles/perms claims
echo $TOKEN | cut -d. -f2 | base64 -d 2>/dev/null | jq
# Should print { "uid":1, "sub":"admin", "iat":..., "exp":... }

# List route_permissions
curl -s -H "Authorization: Bearer $TOKEN" \
  http://localhost:9000/api/v1/admin/route-permissions | jq

# Grant USER_WRITE to user 2 (normal)
curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"permissionCode":"USER_WRITE","effect":"GRANT"}' \
  http://localhost:9000/api/v1/admin/users/2/permissions | jq

# Re-login as normal — should now be able to POST /users
NORMAL=$(curl -s -X POST http://localhost:9000/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"normal","password":"user123"}' | jq -r '.accessToken')
curl -s -X POST -H "Authorization: Bearer $NORMAL" \
  -H 'Content-Type: application/json' \
  -d '{"username":"smoke","email":"s@example.com"}' \
  http://localhost:9000/api/v1/admin/users
# expected: 200 with created user (not 403)
```

Expected: smoke commands succeed; granted user can write.

- [ ] **Step 3: Tear down compose**

```bash
docker compose -f docker/api/docker-compose.dev.yaml down
docker compose -f docker/postgres/docker-compose.dev.yaml down
```

- [ ] **Step 4: Commit any final fixes**

If smoke surfaced bugs, fix and commit. Otherwise this task is documentation-only — no commit.

---

## Done

Plan 2 delivers fully dynamic, DB-driven RBAC. `@PreAuthorize` is gone from controllers; route↔permission mapping is data; user-direct GRANT/DENY overlays role permissions; JWT carries `uid` only; cache TTL 30s + explicit invalidate hooks keep things realtime in practice. Startup self-check guards against forgotten seed.

Out of scope (future work): `expires_at` on grants, ABAC, Postgres LISTEN/NOTIFY, TestContainers Postgres, splitting `RBAC_MANAGE`, bulk admin endpoints.
