# RBAC v2 — Dynamic route authorization + user-direct permission overrides

**Status:** Draft (awaiting user review)
**Date:** 2026-06-18
**Implementation:** to be split into 2 plans (see §9)

## 1. Goal

Lift authorization from compile-time annotations to data-driven policy, with two capabilities:

1. **Dynamic route → permission mapping** in DB, replacing `@PreAuthorize("hasAuthority('X')")` hardcoded on controllers. Admin can add/change which permission a route requires without redeploy.
2. **User-direct permission overrides**: per-user `GRANT` (add a permission outside their role) and `DENY` (remove a permission inherited from their role).

Permission changes take effect **≤ 30s** (Caffeine TTL) without forcing the user to re-login.

## 2. Non-goals (out of scope)

- Temporal grants (`expires_at`) — design extends with a single column later.
- ABAC / attribute-based rules (owner, tenant scoping).
- Postgres `LISTEN/NOTIFY` for instant cache invalidation across instances.
- TestContainers Postgres for tests (current H2 setup retained; partial-index gap accepted, documented in §11).
- Splitting `RBAC_MANAGE` into `RBAC_ROUTE_MANAGE` + `RBAC_USER_MANAGE`.
- Bulk admin endpoints and any frontend UI.
- Immutable audit log table (`created_by/at`+`updated_by/at` on rows is the audit story for v1).

## 3. Decisions (resolved during brainstorming)

| ID | Decision | Notes |
|----|----------|-------|
| Q1 | One spec doc, **two implementation plans** (F2 → F1) | F2 is small + independent; ships first. |
| Q2 | F2 = GRANT + DENY semantics, single table `user_permissions` with `effect` column | DENY always wins: `effective = (role_perms ∪ direct_grants) − direct_denies`. |
| Q3 | One route ↔ one permission (1-to-1) | Compound requirements modelled as compound permissions in `permissions` table, not as multi-row joins. |
| Q4 | Ant pattern matching via Spring `AntPathMatcher` | Most-specific pattern wins (`AntPathMatcher.getPatternComparator(uri)`). |
| Q5 | Default **DENY** for unregistered routes | Paired with full seed + startup self-check (§7) to avoid operational pain. |
| Q6 | In-memory cache for `route_permissions` + scheduled refresh (default 60s) | Volatile `List<RouteEntry>`, atomic swap, fail-safe (keep snapshot on DB error). |
| Q7-stale | **D**: per-uid DB lookup + Caffeine cache (**TTL = 30s**), JWT drops `roles`/`perms` claims | True realtime in practice via explicit `invalidate(uid)` hook from service layer. |
| Q7-schema | Audit + `del_flag` on both new tables; **no** `expires_at`; UNIQUE `(user_id, permission_id) WHERE del_flag=0` | Soft delete preserves audit trail; partial unique allows re-grant after revoke. |
| Q8 | Full CRUD admin endpoints (route_permissions + user_permissions) gated by `RBAC_MANAGE` | Cache-invalidate hooks at service layer make admin changes ~0s effective. |

### Alternatives considered and rejected

- **External policy engine** (Casbin embed / OPA sidecar / Spring Authorization Server): heavier dependency, hides the pattern from devs forking the template. Can be migrated to later.
- **Annotation-driven with SpEL DB lookup** (`@PreAuthorize("dyn.check('USER_LIST')")`): keeps two sources of truth (route→code in code, code→user in DB). Conflicts with the explicit goal of removing `@PreAuthorize`.

## 4. Architecture & module placement

Follows the existing ports-and-adapters pattern (`SecurityUserService` already wired this way).

```
security-core (reusable, auto-config):
├── port/
│   ├── SecurityUserService                [existing]
│   ├── RoutePermissionPolicy              [NEW — port]
│   └── EffectiveAuthorityResolver         [NEW — port]
├── web/
│   ├── JwtAuthenticationFilter            [MODIFY — extract uid only]
│   └── DynamicAuthorizationFilter         [NEW]
├── config/
│   └── SecurityModuleAutoConfiguration    [MODIFY — register new filter, drop method-security reliance]
└── jwt/JwtTokenService                    [MODIFY — issue uid-only tokens]

application/api:
├── adapter/
│   ├── RoutePermissionPolicyImpl          [NEW — MyBatis + in-memory cache + @Scheduled refresh]
│   └── EffectiveAuthorityResolverImpl     [NEW — MyBatis + Caffeine TTL 30s]
├── controller/admin/
│   ├── RoutePermissionController          [NEW — CRUD]
│   └── UserPermissionController           [NEW — CRUD]
├── service/admin/
│   ├── RoutePermissionService             [NEW — invalidates RoutePermissionPolicy on write]
│   └── UserPermissionService              [NEW — invalidates EffectiveAuthorityResolver(uid) on write]
└── config/RoutePermissionCoverageVerifier [NEW — startup self-check]

persistence:
├── dao/generator/{RoutePermissionMapper, UserPermissionMapper}   [NEW — mybatis-generator]
└── dao/custom/CustomUserPermissionMapper                          [NEW — effective-permissions SQL]

entity:
└── generator/{RoutePermission, UserPermission}                    [NEW — mybatis-generator]

mybatis-schema-migration:
└── scripts/20260618000000_add_user_permissions.sql                [NEW — Plan 1]
└── scripts/20260618000001_add_route_permissions.sql               [NEW — Plan 2]

docker/postgres/init/01-create-users.sql                           [MODIFY — mirror seed for dev]
```

`business` module is intentionally untouched: RBAC is cross-cutting (security), not domain logic.

### Per-request runtime flow

```
1. Request /api/v1/users/5 GET
2. JwtAuthenticationFilter:
   - Parse JWT → uid=42 (no roles/perms claims any more)
   - Authentication(uid, authorities=∅) into SecurityContext
3. DynamicAuthorizationFilter:
   a. publicPaths.matches(req) → chain.doFilter; return.
   b. requiredPerm = routePermissionPolicy.requiredPermission(GET, /api/v1/users/5)
        → empty   → throw AccessDeniedException ("route not registered") → 403
        → present → "USER_READ"
   c. effective = effectiveAuthorityResolver.resolve(42)
        cache hit → Set{"USER_READ"}
        cache miss → DB query → cache.put → Set
   d. effective.contains(required) → continue; else AccessDeniedException → 403
4. Controller runs without @PreAuthorize.
```

Filter chain: `JwtAuthenticationFilter → DynamicAuthorizationFilter → UsernamePasswordAuthenticationFilter`.

## 5. Schema

### 5.1 `route_permissions` (Plan 2)

```sql
CREATE TABLE route_permissions (
    route_id      BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    http_method   VARCHAR(10) NOT NULL,    -- GET/POST/PUT/DELETE/PATCH/OPTIONS/HEAD/*
    path_pattern  VARCHAR(255) NOT NULL,   -- Ant pattern
    permission_id BIGINT NOT NULL REFERENCES permissions(permission_id),
    created_by    BIGINT,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    BIGINT,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX route_permissions_uk
    ON route_permissions (http_method, path_pattern)
    WHERE del_flag = 0;
CREATE INDEX route_permissions_perm_idx
    ON route_permissions (permission_id) WHERE del_flag = 0;
```

No `CHECK (http_method IN ...)` — allows `*` wildcard and future methods.

### 5.2 `user_permissions` (Plan 1)

```sql
CREATE TABLE user_permissions (
    user_permission_id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    user_id            BIGINT NOT NULL REFERENCES users(user_id),
    permission_id      BIGINT NOT NULL REFERENCES permissions(permission_id),
    effect             VARCHAR(8) NOT NULL CHECK (effect IN ('GRANT','DENY')),
    created_by         BIGINT,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by         BIGINT,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag           SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX user_permissions_uk
    ON user_permissions (user_id, permission_id)
    WHERE del_flag = 0;
CREATE INDEX user_permissions_user_idx
    ON user_permissions (user_id) WHERE del_flag = 0;
```

One `(user_id, permission_id)` can be in at most one of {absent, GRANT-active, DENY-active}. Switching effect is `UPDATE` (preserves audit) or DELETE+INSERT (admin via REST goes DELETE+INSERT, see §6).

### 5.3 Seed (Plan 2 migration)

```sql
-- New permission: gates admin RBAC endpoints
INSERT INTO permissions (permission_code, permission_name, created_by, updated_by)
VALUES ('RBAC_MANAGE', 'Manage RBAC route/user permissions', 0, 0);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r CROSS JOIN permissions p
WHERE r.role_code = 'ADMIN' AND p.permission_code = 'RBAC_MANAGE';

-- Full route → permission seed (replaces existing @PreAuthorize annotations)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 0, 0
FROM (VALUES
    ('GET',    '/api/v1/users',                                   'USER_READ'),
    ('GET',    '/api/v1/users/{userId}',                          'USER_READ'),
    ('POST',   '/api/v1/users',                                   'USER_WRITE'),
    ('GET',    '/api/v1/admin/route-permissions',                 'RBAC_MANAGE'),
    ('GET',    '/api/v1/admin/route-permissions/{id}',            'RBAC_MANAGE'),
    ('POST',   '/api/v1/admin/route-permissions',                 'RBAC_MANAGE'),
    ('PUT',    '/api/v1/admin/route-permissions/{id}',            'RBAC_MANAGE'),
    ('DELETE', '/api/v1/admin/route-permissions/{id}',            'RBAC_MANAGE'),
    ('GET',    '/api/v1/admin/users/{userId}/permissions',        'RBAC_MANAGE'),
    ('POST',   '/api/v1/admin/users/{userId}/permissions',        'RBAC_MANAGE'),
    ('DELETE', '/api/v1/admin/users/{userId}/permissions/{id}',   'RBAC_MANAGE')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code;
```

Public/whitelist paths (`/auth/login`, `/auth/google/callback`, `/actuator/health`, swagger) **stay in YAML** (`app.security.publicPaths`). Bootstrap reason: these must work before DB is reachable (cold start, migration in progress, health probes).

`docker/postgres/init/01-create-users.sql` mirrors the migration so a fresh dev environment starts ready (consistent with how `google_sub` was synchronised).

## 6. Runtime details

### 6.1 JWT changes

`JwtTokenService.issue()` keeps `uid`, `sub` (username), `iat`, `exp`. Drops `roles`, `perms` claims. Renew (`X-New-Access-Token`) flow unchanged.

`JwtAuthenticationFilter` builds `Authentication(JwtPrincipal(uid, username), authorities=∅)` — authorities resolved later in `DynamicAuthorizationFilter`.

### 6.2 Ports (security-core)

```java
public interface RoutePermissionPolicy {
    Optional<String> requiredPermission(HttpMethod method, String requestUri);
    void refresh();
}

public interface EffectiveAuthorityResolver {
    Set<String> resolve(long userId);
    void invalidate(long userId);
    void invalidateAll();
}
```

### 6.3 Adapters (application/api)

`RoutePermissionPolicyImpl`:
- `volatile List<RouteEntry>` sorted by `AntPathMatcher.getPatternComparator(uri)` (most-specific first).
- `@PostConstruct init() → refresh()`; `@Scheduled(fixedDelayString="${app.security.route-permissions.refresh-interval:60s}") refresh()`.
- `refresh()` on DB error: log + keep previous snapshot (no fail-open, no crash).
- Lookup walks the list, returns the first match (Ant comparator already ordered them).

`EffectiveAuthorityResolverImpl`:
- `Caffeine.newBuilder().expireAfterWrite(Duration.ofSeconds(30)).maximumSize(10_000).build()`.
- `resolve(uid)` = `cache.get(uid, k -> Set.copyOf(mapper.findEffectivePermissions(k)))`.
- `invalidate(uid)` from service layer after grant/deny mutations.
- Test seam: optional `Ticker` injection for deterministic TTL tests (Caffeine `.ticker(...)`).

### 6.4 Effective-permissions SQL (`CustomUserPermissionMapper.xml`)

```xml
<select id="findEffectivePermissions" resultType="string" parameterType="long">
    SELECT DISTINCT p.permission_code
    FROM permissions p
    WHERE p.del_flag = 0
      AND p.permission_id IN (
          SELECT rp.permission_id
            FROM user_roles ur
            JOIN role_permissions rp ON rp.role_id = ur.role_id
            JOIN roles r ON r.role_id = ur.role_id AND r.del_flag = 0
           WHERE ur.user_id = #{userId}
          UNION
          SELECT up.permission_id
            FROM user_permissions up
           WHERE up.user_id = #{userId}
             AND up.effect = 'GRANT'
             AND up.del_flag = 0
      )
      AND p.permission_id NOT IN (
          SELECT up.permission_id
            FROM user_permissions up
           WHERE up.user_id = #{userId}
             AND up.effect = 'DENY'
             AND up.del_flag = 0
      )
</select>
```

Indexed columns (`user_roles.user_id`, `user_permissions.user_id` partial WHERE `del_flag=0`) keep this under 1ms at expected scale.

### 6.5 Cache-invalidation hooks (service layer)

- `UserPermissionService.grant/revoke` → `resolver.invalidate(userId)`.
- `RolePermissionService.*` (future) → `resolver.invalidateAll()`.
- `RoutePermissionService.create/update/delete` → `policy.refresh()`.

Result: admin REST call returns and the change is effective on the very next request.

### 6.6 Failure modes

| Scenario | Behaviour |
|----------|-----------|
| DB down during `route_permissions` refresh | Keep previous snapshot; log error. No fail-open, no crash. |
| DB down during effective-permissions cache miss | Exception propagates; filter throws → 500 via catch-all advice. Not fail-open. |
| Row with invalid Ant pattern | Log warning at refresh, skip row, do not crash. |
| Admin self-locks (`RBAC_MANAGE` self-DENY) | Service-level check refuses with 400 `EFORBIDDEN_SELF_LOCK`. |
| Migration script run twice | Idempotent via mybatis-migrations changelog. |

## 7. Startup self-check (`RoutePermissionCoverageVerifier`)

`ApplicationRunner` that:

1. Iterates `RequestMappingHandlerMapping.getHandlerMethods()`.
2. For every `(method, pattern)` not matching `publicPaths`, asks `RoutePermissionPolicy.requiredPermission(...)`.
3. Collects misses; if non-empty:
   - `app.security.route-permissions.fail-fast-on-missing=true` (staging/prod default) → throw, app refuses to start.
   - `=false` (dev default) → log warning, app starts.

Edge cases handled: methods absent (treat as all), multiple patterns per method, Spring's path-patterns vs ant-patterns conditions.

## 8. Admin API surface

All under `RBAC_MANAGE` gate.

### 8.1 `route_permissions`

| Method | Path | Notes |
|--------|------|-------|
| GET | `/api/v1/admin/route-permissions` | `?page=&size=&method=&pathLike=` |
| GET | `/api/v1/admin/route-permissions/{id}` | 404 if not found or soft-deleted |
| POST | `/api/v1/admin/route-permissions` | 201 |
| PUT | `/api/v1/admin/route-permissions/{id}` | 200 |
| DELETE | `/api/v1/admin/route-permissions/{id}` | 204 (soft delete) |

Validation:
- `httpMethod` ∈ {GET, POST, PUT, DELETE, PATCH, OPTIONS, HEAD, `*`}.
- `pathPattern`: non-blank, ≤ 255 chars, starts with `/`, parse-tested via `AntPathMatcher.match(pattern, "/test")` — invalid → `EINVAL_ROUTE_PATTERN`.
- `permissionCode`: must exist and be active in `permissions` (service-level, for clean error code).

Service mutation → `policy.refresh()`.

### 8.2 `user_permissions`

| Method | Path | Notes |
|--------|------|-------|
| GET | `/api/v1/admin/users/{userId}/permissions` | Returns `UserPermissionView` (see below) |
| POST | `/api/v1/admin/users/{userId}/permissions` | `{permissionCode, effect}` — 201 |
| DELETE | `/api/v1/admin/users/{userId}/permissions/{userPermissionId}` | 204 (soft delete) |

No PUT. Switch GRANT↔DENY = DELETE then POST (audit clarity).

`UserPermissionView`:
```json
{
  "userId": 42,
  "username": "alice",
  "roles": ["USER", "EDITOR"],
  "inheritedPermissions": ["USER_READ", "POST_READ", "POST_WRITE"],
  "directGrants": [
    {"id": 17, "permissionCode": "USER_WRITE", "createdAt": "...", "createdBy": 1}
  ],
  "directDenies": [
    {"id": 18, "permissionCode": "POST_WRITE", "createdAt": "...", "createdBy": 1}
  ],
  "effectivePermissions": ["USER_READ", "USER_WRITE", "POST_READ"]
}
```

Service-side checks beyond validation:
- Conflict (already-active GRANT/DENY for same `(user_id, permission_id)`): 409 `ECONFLICT`.
- Self-DENY of `RBAC_MANAGE` by the currently authenticated user (uid match): 400 `EFORBIDDEN_SELF_LOCK`.

Service mutation → `resolver.invalidate(userId)`.

### 8.3 New error codes (`framework/.../ErrorCode.java`)

```java
EINVAL_ROUTE_PATTERN("EINVAL_ROUTE_PATTERN"),
ECONFLICT("ECONFLICT"),
EFORBIDDEN_SELF_LOCK("EFORBIDDEN_SELF_LOCK")
```

### 8.4 OpenAPI

springdoc tags: `"Admin RBAC"`. Each endpoint documents 200/201/204, 400, 403, 404, 409.

## 9. Implementation plans (split)

### Plan 1 — `user_permissions` (F2)

1. Migration `20260618000000_add_user_permissions.sql` (table + index).
2. Mirror seed in `docker/postgres/init/01-create-users.sql`.
3. Generate entity + mapper (delete existing XML before regenerating, per CLAUDE.md).
4. `CustomUserPermissionMapper.findEffectivePermissions(userId)`.
5. Switch `SecurityUserServiceImpl.loadByUsername()` to `CustomUserPermissionMapper.findEffectivePermissions` (replacing `CustomUserAuthMapper.findPermissionCodes`).
6. Integration tests: role-only, role + GRANT, role + DENY (DENY wins), GRANT + DENY same code (DENY wins), unique constraint conflict.

Outcome: GRANT/DENY semantics live; JWT still carries perms (no breaking change to clients).

### Plan 2 — `route_permissions` + JWT slim + cache + admin API (F1)

1. Migration `20260618000001_add_route_permissions.sql` + full seed (§5.3).
2. Mirror seed in `docker/postgres/init/01-create-users.sql`.
3. Generate entity + mapper for `RoutePermission`.
4. Ports `RoutePermissionPolicy`, `EffectiveAuthorityResolver` in security-core.
5. `DynamicAuthorizationFilter` + filter-chain rewire in `SecurityModuleAutoConfiguration`.
6. JWT slim: drop `CLAIM_ROLES`/`CLAIM_PERMS` in `JwtTokenService.issue()`; update `JwtAuthenticationFilter`.
7. Adapters `RoutePermissionPolicyImpl`, `EffectiveAuthorityResolverImpl` (Caffeine TTL 30s; scheduled 60s).
8. Admin controllers + services + mappers (CRUD).
9. Remove all `@PreAuthorize` from `application/api` (currently 3 in `UserController`).
10. `RoutePermissionCoverageVerifier`.
11. Integration tests (§10) + cache tests with `Ticker` injection.

Plan 2 depends on Plan 1 only in the sense that it expects the new effective-permissions resolution; the route-permissions feature itself is independent.

## 10. Testing strategy

Integration tests follow the project's existing pattern (real H2 in PostgreSQL mode + MockMvc + Spring context).

| Class | Plan | Scenarios |
|-------|------|-----------|
| `UserPermissionSemanticsIT` | 1 | role-only; role+GRANT; role+DENY (DENY wins); GRANT+DENY same code (DENY wins); del_flag re-grant |
| `RoutePermissionFilterIT` | 2 | exact path; Ant `**`; no match → 403; public path bypass; `*` method wildcard; precedence (specific > generic) |
| `RoutePermissionCacheIT` | 2 | refresh picks up new row; refresh on DB error keeps snapshot; manual `policy.refresh()` after admin write |
| `EffectiveAuthorityCacheIT` | 2 | cache hit avoids mapper; `invalidate(uid)` reloads; TTL expiry via `Ticker` |
| `AdminRbacControllerIT` | 2 | full CRUD; `RBAC_MANAGE` gate; self-lock 400; conflict 409; pattern-validation 400 |
| `JwtSlimClaimsIT` | 2 | JWT carries no `roles`/`perms`; filter chain still authorises; renew header still works |
| `StartupSelfCheckIT` | 2 | missing endpoint → fail-fast in prod-mock profile; → warn in dev profile |

H2 partial-index limitation is acknowledged (audit Q4); TestContainers Postgres remains out of scope.

## 11. Risks

| Risk | Mitigation |
|------|------------|
| Dev forgets to seed `route_permissions` for new endpoint | Startup self-check (fail-fast prod, warn dev) + dedicated CI test |
| Pattern precedence ambiguity | `AntPathMatcher.getPatternComparator` ordering; explicit precedence tests |
| Stale cache after admin change | Explicit `invalidate(uid)` / `policy.refresh()` hooks at service layer; TTL is safety net |
| Admin self-locks `RBAC_MANAGE` | Self-DENY check on POST; recovery via SQL if it slips through |
| H2 cannot model partial unique indexes | Documented; revisit when TestContainers Postgres is adopted |
| O(N) pattern match becomes slow at >1000 routes | Sorted list keeps cache-friendly; switch to Trie if observed (out of scope) |
| Two seed sources of truth (Docker init script + migration) | Manual sync, same pattern already used for `google_sub` |

## 12. Configuration surface

```yaml
app:
  security:
    public-paths:                       # whitelist (existing)
      - /auth/login
      - /auth/google/callback
      - /actuator/health
      - /swagger-ui/**
      - /v3/api-docs/**
    route-permissions:
      refresh-interval: 60s             # scheduled refresh of route_permissions cache
      fail-fast-on-missing: true        # startup self-check: throw on missing route
    effective-authority:
      cache-ttl: 30s                    # Caffeine TTL for per-user effective perms
      cache-max-size: 10000
```

Per-profile defaults:
- `development`: `fail-fast-on-missing: false`.
- `staging`, `production`: `fail-fast-on-missing: true`.
