# Auth SSO (portal cookie) + Local RBAC Foundation — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace password-login with cookie-SSO from the portal, gate access via the codien (MySQL) permission DB, and keep the existing local RBAC for fine-grained 24-key permissions — with the user identity changed from numeric `uid` to string `empCode` (MaNV).

**Architecture:** Backend reads the portal's `access_token` cookie at a single bootstrap endpoint (`GET /api/v1/auth/session`), decodes it WITHOUT verifying the signature, gates the user against codien (SUPERADMIN → existence; others → `MOLD_PROFILE`), provisions a local `users` row keyed by `emp_code`, then issues its own signed JWT used (Bearer) for all later calls. Fine-grained authorization stays in local Postgres RBAC (roles ∪ grants − denies), enforced by the existing filters. Two external systems (codien MySQL, HR REST API) are hidden behind ports with config-driven stubs for tests.

**Tech Stack:** Java 21, Spring Boot 3.3.5, MyBatis 3.0.3, jjwt 0.12.6, PostgreSQL 16 (primary), MySQL (codien, secondary read-only), Caffeine cache, H2 (test, PostgreSQL mode). Frontend: Vue 3 + Pinia + Axios.

## Global Constraints

- Build with **JDK 21**; run all `mvn` from `mold-profile-be/` (PowerShell: `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`).
- Verify per phase: `mvn clean package -pl application/api -am` (api 37+ tests on H2). Full: `mvn clean install -pl '!mybatis-generator,!mybatis-schema-migration'`.
- Java package root `vn.htmp.moldprofile`; context path `/api/v1/`; soft delete `del_flag` (0=active).
- MyBatis: explicit `resultMap`, XML colocated with mapper interface, `mapUnderscoreToCamelCase=true`, `jdbcTypeForNull=NULL`.
- Business modules MUST NOT depend on `security`; `application/api` owns the security adapters and declares `security-core` directly.
- NO secrets in code/commits — codien creds + HR URL via env (gitignored). JWT secret = `app.security.jwt.secret`.
- Identity is **`empCode` (String, = MaNV)** everywhere in security-core/RBAC/audit; numeric `uid` is used ONLY to query codien.
- Cookie JWT is **decoded, not signature-verified** (portal public key unavailable). The real gate is codien + RBAC. **Fail-closed**: codien error/timeout → deny.

---

## File Structure

**Migration (Postgres)** — `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/`
- Create `20260626000000_sso_identity_refactor.sql` — revise `users` (emp_code PK, portal_uid, drop password/google_sub), repoint RBAC FKs + audit cols to VARCHAR emp_code, add `permissions.category`, seed 24 keys.

**entity** — `entity/src/main/java/vn/htmp/moldprofile/entity/generator/User.java` (hand-edit: PK String empCode).

**persistence** — `persistence/.../dao/custom/`
- Modify `CustomUserAuthMapper.java` + `.xml`, `CustomUserPermissionMapper.java` + `.xml` (Long → String empCode).

**security-core** — `security/core/src/main/java/vn/htmp/moldprofile/security/`
- Modify identity type (String empCode + superadmin flag): `jwt/JwtPrincipal.java`, `jwt/JwtTokenService.java`, `web/JwtAuthenticationFilter.java`, `web/DynamicAuthorizationFilter.java`, `port/SecurityUser.java`, `port/EffectiveAuthorityResolver.java`.
- New ports: `port/PortalTokenReader.java` (+ value `PortalIdentity`), `port/MoldProfileAccessGate.java`, `port/HrDirectoryClient.java` (+ value `HrEmployee`).
- New: `web/SsoBootstrapController.java`, `service/SsoBootstrapService.java`, `web/dto/SessionResponse.java`, `config/HrDirectoryCache.java`.
- Modify config: `config/SecurityModuleAutoConfiguration.java` (whitelist `/auth/session`, wire new beans), `config/SecurityModuleProperties.java` (hr + codien props).
- Remove: `web/AuthController.java`, `web/dto/LoginRequest.java`, `web/dto/LoginResponse.java`.

**framework** — `framework/.../security/model/LoginInfo.java` (uid Long → empCode String).

**application/api** — `application/api/src/main/java/vn/htmp/moldprofile/api/`
- Modify: `security/SecurityUserServiceImpl.java` (→ provisioning service or removed), `security/adapter/EffectiveAuthorityResolverImpl.java` (long → String key), `config/mybatis/intercept/AuditInterceptor.java` (Long → String), `MoldProfileApplication.java` (enable scheduling if needed).
- New adapters: `security/adapter/CodienAccessGateAdapter.java`, `security/adapter/PortalCookieTokenReader.java`, `security/adapter/HrApiClient.java`, `security/adapter/UserProvisioningServiceImpl.java`.
- New config: `config/CodienDataSourceConfig.java` (secondary MySQL datasource + SqlSessionFactory).
- `application/api/pom.xml`: add MySQL driver dep.

**frontend** — `mold-profile-fe/src/`
- Modify `shared/api/httpClient.ts` (Bearer from auth store), `features/auth/` (bootstrap store), router guard.

---

## MILESTONE A — Identity refactor (Long `uid` → String `empCode`) + schema

> Outcome: local RBAC works keyed by `empCode`; all api tests green. Password-login still present (removed in Milestone B). This milestone is a pure refactor + schema change; behavior of RBAC enforcement is unchanged except the key type.

### Task A1: Migration — revise `users` + RBAC schema to `emp_code`

**Files:**
- Create: `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260626000000_sso_identity_refactor.sql`

**Interfaces:**
- Produces: `users(emp_code VARCHAR PK, portal_uid BIGINT, full_name, email, active, audit VARCHAR, del_flag)`; `user_roles(emp_code, role_id)`; `user_permissions(emp_code, permission_id, effect, audit VARCHAR)`; `permissions(... , category VARCHAR)`; 24 seeded permission codes.

- [ ] **Step 1: Write the migration (up + undo)**

```sql
-- // sso_identity_refactor
-- Repoint user identity from numeric user_id to emp_code (MaNV) and add permission.category.
-- Greenfield domain: safe to drop/recreate RBAC membership tables.

-- 1. users: emp_code becomes the PK; add portal_uid + HR cache cols; drop password/google_sub
DROP TABLE IF EXISTS user_permissions;
DROP TABLE IF EXISTS user_roles;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    emp_code    VARCHAR(50) PRIMARY KEY,              -- = MaNV
    portal_uid  BIGINT,                               -- = cookie uid (codien gate only)
    full_name   VARCHAR(255),
    email       VARCHAR(255),
    active      SMALLINT NOT NULL DEFAULT 1,
    created_by  VARCHAR(50),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by  VARCHAR(50),
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag    SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE user_roles (
    emp_code VARCHAR(50) NOT NULL REFERENCES users(emp_code),
    role_id  BIGINT NOT NULL REFERENCES roles(role_id),
    PRIMARY KEY (emp_code, role_id)
);

CREATE TABLE user_permissions (
    user_permission_id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    emp_code      VARCHAR(50) NOT NULL REFERENCES users(emp_code),
    permission_id BIGINT NOT NULL REFERENCES permissions(permission_id),
    effect        VARCHAR(8) NOT NULL CHECK (effect IN ('GRANT','DENY')),
    created_by    VARCHAR(50),
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    VARCHAR(50),
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX user_permissions_uk ON user_permissions (emp_code, permission_id) WHERE del_flag = 0;

-- 2. permissions.category for §3.7 grouping
ALTER TABLE permissions ADD COLUMN IF NOT EXISTS category VARCHAR(50);

-- 3. Seed the 24 mold-profile permission codes (idempotent)
INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT code, name, cat, 'system', 'system' FROM (VALUES
  ('mold.view','Xem danh sách & chi tiết khuôn','Quản lý khuôn'),
  ('mold.create','Thêm khuôn mới','Quản lý khuôn'),
  ('mold.edit','Sửa thông tin khuôn','Quản lý khuôn'),
  ('mold.delete','Xóa khuôn','Quản lý khuôn'),
  ('trial.view','Xem lịch sử thử khuôn','Thử khuôn (NMD)'),
  ('trial.record','Ghi nhận thử khuôn','Thử khuôn (NMD)'),
  ('handover.view','Xem lịch sử bàn giao','Bàn giao'),
  ('handover.submit','Đề nghị bàn giao','Bàn giao'),
  ('handover.approve','Ký nhận / Reject bàn giao','Bàn giao'),
  ('incident.view','Xem sự cố','Khuôn sự cố'),
  ('incident.create','Ghi nhận sự cố NG','Khuôn sự cố'),
  ('incident.fix','Ghi nhận sửa chữa xong','Khuôn sự cố'),
  ('maintenance.view','Xem lịch sử bảo trì','Bảo trì & bảo dưỡng'),
  ('maintenance.record','Ghi nhận bảo dưỡng','Bảo trì & bảo dưỡng'),
  ('maintenance.config','Cấu hình ngưỡng bảo trì','Bảo trì & bảo dưỡng'),
  ('shot.view','Xem lịch sử shot','Nhập số shot SX'),
  ('shot.record','Nhập số shot sản xuất','Nhập số shot SX'),
  ('document.view','Xem tài liệu','Tài liệu'),
  ('document.upload','Tải lên tài liệu / version','Tài liệu'),
  ('document.create','Thêm tài liệu mới','Tài liệu'),
  ('dashboard.view','Xem tổng quan','Hệ thống'),
  ('activity.view','Xem nhật ký hoạt động','Hệ thống'),
  ('master.manage','Quản lý Master Data','Hệ thống'),
  ('permission.manage','Cấu hình quyền người dùng','Hệ thống')
) AS seed(code, name, cat)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.permission_code = seed.code);

-- //@UNDO
DROP TABLE IF EXISTS user_permissions;
DROP TABLE IF EXISTS user_roles;
DROP TABLE IF EXISTS users;
ALTER TABLE permissions DROP COLUMN IF EXISTS category;
CREATE TABLE users (
    user_id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    username VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL, password VARCHAR(255) NOT NULL DEFAULT '',
    created_by BIGINT, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by BIGINT, updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, del_flag SMALLINT NOT NULL DEFAULT 0
);
```

- [ ] **Step 2: Mirror the schema in test resources** — update `application/api/src/test/resources/schema.sql` so `users`, `user_roles`, `user_permissions`, `permissions.category` match the new shape (H2 PostgreSQL mode). Update `data.sql` seeds (see Task A5).

- [ ] **Step 3: Commit**

```bash
git add mybatis-schema-migration/.../20260626000000_sso_identity_refactor.sql application/api/src/test/resources/schema.sql
git commit -m "feat(db): repoint user identity to emp_code + permission category + seed 24 keys"
```

### Task A2: Regenerate-equivalent `User` entity + mapper signatures

**Files:**
- Modify: `entity/src/main/java/vn/htmp/moldprofile/entity/generator/User.java`
- Modify: `persistence/.../dao/custom/CustomUserAuthMapper.java` + `CustomUserAuthMapper.xml`
- Modify: `persistence/.../dao/custom/CustomUserPermissionMapper.java` + `CustomUserPermissionMapper.xml`

**Interfaces:**
- Produces: `User{ String empCode; Long portalUid; String fullName; String email; String createdBy; String updatedBy; ... }`; `CustomUserAuthMapper.findByEmpCode(String)`, `findRoleCodes(String empCode)`; `CustomUserPermissionMapper.findEffectivePermissions(String empCode)`, `findRoleCodes/findInheritedPermissions/findGrantsByUserId/findDeniesByUserId(String empCode)`.

> NOTE: `User`/`UserMapper` are normally mybatis-generated, but the PK type change is a one-time foundational edit; hand-edit the generated `User` entity and the custom mappers. Update `mybatis-generator/.../generatorConfig.xml` table mapping for `users` later if regenerating.

- [ ] **Step 1: Rewrite `User` entity fields** to match the new `users` table:

```java
@Data @ToString
public class User implements Serializable {
    private String empCode;     // PK (= MaNV)
    private Long portalUid;
    private String fullName;
    private String email;
    private Short active;
    private String createdBy;
    private Date createdAt;
    private String updatedBy;
    private Date updatedAt;
    private Short delFlag;
}
```

- [ ] **Step 2: Change custom mapper interface param types** `Long userId` → `String empCode` in `CustomUserAuthMapper` (`findRoleCodes`, `findPermissionCodes`; rename `findByUsername`→`findByEmpCode(String empCode)` returning a row with `empCode`, `fullName`) and `CustomUserPermissionMapper` (all five methods take `String empCode`).

- [ ] **Step 3: Update the mapper XML** — change the SQL/`resultMap` to use `emp_code` columns and `#{empCode}` params (e.g. `WHERE u.emp_code = #{empCode}`, role/permission joins via `user_roles.emp_code` / `user_permissions.emp_code`). Keep explicit `resultMap`.

- [ ] **Step 4: Compile persistence + entity**

Run: `mvn -q -pl entity,persistence -am test-compile`
Expected: BUILD SUCCESS.

- [ ] **Step 5: Commit**

```bash
git add entity/ persistence/
git commit -m "refactor(persistence): key user RBAC lookups by emp_code (String)"
```

### Task A3: security-core identity type → `String empCode` (+ superadmin flag)

**Files:**
- Modify: `security/core/.../jwt/JwtPrincipal.java`, `jwt/JwtTokenService.java`, `web/JwtAuthenticationFilter.java`, `web/DynamicAuthorizationFilter.java`, `port/SecurityUser.java`, `port/EffectiveAuthorityResolver.java`
- Modify: `framework/.../security/model/LoginInfo.java`

**Interfaces:**
- Produces: `JwtPrincipal{ String empCode; String username; boolean superadmin }`; `LoginInfo{ String empCode; String username; boolean superadmin }` + `getEmpCode()`; `JwtTokenService.issue(String empCode, String username, boolean superadmin)` and `parse(String)→JwtPrincipal`; `EffectiveAuthorityResolver.resolve(String empCode)` / `invalidate(String empCode)` / `invalidateAll()`.
- Consumes: nothing new.

- [ ] **Step 1: `JwtPrincipal`** — fields `String empCode, String username, boolean superadmin` (keep `@Value`). `getUid()` callers updated below.

- [ ] **Step 2: `LoginInfo`** (framework) — fields `String empCode, String username, boolean superadmin`; rename getter usage `getUid()`→`getEmpCode()`. Keep ThreadLocal `set/fromContext/clear`.

- [ ] **Step 3: `SecurityUser` port** — field `Long uid` → `String empCode` (keep username/passwordHash/enabled/roles/permissions for now; passwordHash removed in Milestone B).

- [ ] **Step 4: `EffectiveAuthorityResolver` port** — change all three methods: `Set<String> resolve(String empCode)`, `void invalidate(String empCode)`, `void invalidateAll()`.

- [ ] **Step 5: `JwtTokenService`** — claims:

```java
private static final String CLAIM_EMP = "empCode";
private static final String CLAIM_SUPERADMIN = "superadmin";

public String issue(String empCode, String username, boolean superadmin) {
    return issueWithTtl(empCode, username, superadmin, props.getJwt().getExpiration());
}
public String issueWithTtl(String empCode, String username, boolean superadmin, Duration ttl) {
    Date now = new Date(); Date exp = new Date(now.getTime() + ttl.toMillis());
    return Jwts.builder().subject(username)
        .claim(CLAIM_EMP, empCode).claim(CLAIM_SUPERADMIN, superadmin)
        .issuedAt(now).expiration(exp).signWith(key).compact();
}
public JwtPrincipal parse(String token) {
    Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    return new JwtPrincipal(c.get(CLAIM_EMP, String.class), c.getSubject(),
                            Boolean.TRUE.equals(c.get(CLAIM_SUPERADMIN, Boolean.class)));
}
```
Update `renewIfNeeded` to `issue(p.getEmpCode(), p.getUsername(), p.isSuperadmin())`.

- [ ] **Step 6: `JwtAuthenticationFilter`** — line 43 becomes `LoginInfo.set(new LoginInfo(principal.getEmpCode(), principal.getUsername(), principal.isSuperadmin()))`.

- [ ] **Step 7: `DynamicAuthorizationFilter`** — replace numeric uid extraction:

```java
String empCode = (auth.getPrincipal() instanceof JwtPrincipal p) ? p.getEmpCode() : null;
boolean superadmin = (auth.getPrincipal() instanceof JwtPrincipal p) && p.isSuperadmin();
if (superadmin) { chain.doFilter(req, res); return; }   // SUPERADMIN bypass
if (empCode == null) { accessDeniedHandler.handle(req, res, new AccessDeniedException("Unexpected principal")); return; }
// ... route lookup unchanged ...
Set<String> effective = resolver.resolve(empCode);
```
(Place the superadmin bypass right after the `publicPathsMatcher` check, before route lookup.)

- [ ] **Step 8: Compile security-core + framework**

Run: `mvn -q -pl framework,security/core -am test-compile`
Expected: BUILD SUCCESS (note: `JwtTokenServiceTest` updated in A5).

- [ ] **Step 9: Commit**

```bash
git add security/core/ framework/
git commit -m "refactor(security): user identity Long uid -> String empCode + superadmin flag"
```

### Task A4: application/api adapters → `String empCode`

**Files:**
- Modify: `application/api/.../security/adapter/EffectiveAuthorityResolverImpl.java`
- Modify: `application/api/.../security/SecurityUserServiceImpl.java`
- Modify: `application/api/.../config/mybatis/intercept/AuditInterceptor.java`

**Interfaces:**
- Consumes: `EffectiveAuthorityResolver.resolve(String)`, `CustomUserPermissionMapper.findEffectivePermissions(String)`, `LoginInfo.getEmpCode()`.

- [ ] **Step 1: `EffectiveAuthorityResolverImpl`** — `Cache<String, Set<String>>`; `resolve(String empCode)` / `invalidate(String empCode)`; `cache.get(empCode, k -> Set.copyOf(mapper.findEffectivePermissions(k)))`.

- [ ] **Step 2: `SecurityUserServiceImpl`** — `loadByUsername` now keyed by emp_code path: call `userAuthMapper.findByEmpCode(...)` mapping to `.empCode(row.empCode)`. (This bean is superseded by provisioning in Milestone B; keep compiling here.)

- [ ] **Step 3: `AuditInterceptor`** — `getUid(LoginInfo)` → `getEmpCode(LoginInfo)` returning `String` (fallback `"system"` instead of `0L`):

```java
private String getEmpCode(LoginInfo li) {
    return li != null && li.getEmpCode() != null ? li.getEmpCode() : "system";
}
```
Update the two call sites (createdBy/updatedBy). Reflective `setAuditingFields` now assigns a `String` to `createdBy`/`updatedBy` (entity fields are `String` per A2).

- [ ] **Step 4: Commit**

```bash
git add application/api/
git commit -m "refactor(api): security adapters + audit interceptor keyed by empCode"
```

### Task A5: Update tests + seed data; full api suite green

**Files:**
- Modify: `application/api/src/test/resources/data.sql`, `schema.sql`
- Modify: `security/core/src/test/java/.../jwt/JwtTokenServiceTest.java`
- Modify: api integration tests that reference numeric user ids (e.g. `SecurityIntegrationTest`, `UserPermissionGrantDenyE2EIntegrationTest`, `EffectivePermissionsIntegrationTest`, `UserCrudIntegrationTest`).

- [ ] **Step 1: Seed `data.sql`** with emp_code-keyed users + roles + grants. Example:

```sql
INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HP0001', 1, 'Admin Test', 'admin@htmp.vn', 1, 'system', 'system'),
       ('HP0002', 2, 'Normal Test', 'normal@htmp.vn', 1, 'system', 'system');
-- roles/role_permissions seed (ADMIN role with USER_READ/USER_WRITE) keyed via user_roles(emp_code, role_id)
INSERT INTO user_roles (emp_code, role_id) SELECT 'HP0001', role_id FROM roles WHERE role_code='ADMIN';
```

- [ ] **Step 2: Fix `JwtTokenServiceTest`** to use `issue("HP0001","admin",false)` + assert `parse(...).getEmpCode()=="HP0001"` and `isSuperadmin()==false`.

- [ ] **Step 3: Update api integration tests** — replace numeric-id assumptions with emp_code; where tests minted tokens or invalidated by numeric id, use empCode (e.g. `authorityResolver.invalidate("HP0002")`).

- [ ] **Step 4: Run full api suite**

Run: `mvn clean package -pl application/api -am`
Expected: `Tests run: N, Failures: 0, Errors: 0` + BUILD SUCCESS.

- [ ] **Step 5: Commit**

```bash
git add application/api/ security/core/
git commit -m "test: adapt RBAC + jwt tests to empCode identity"
```

---

## MILESTONE B — codien datasource, 3 ports, SSO bootstrap, remove password login

> Outcome: cookie-SSO works end-to-end with stubs; password login removed. Tests use port stubs (no real codien/HR needed).

### Task B1: Secondary codien MySQL datasource (read-only)

**Files:**
- Modify: `application/api/pom.xml` (add `com.mysql:mysql-connector-j` runtime dep)
- Create: `application/api/.../config/CodienDataSourceConfig.java`
- Modify: `application/api/src/main/resources/application.yml` (add `app.codien.*` + a `codien` datasource block)

**Interfaces:**
- Produces: a `@Qualifier("codienSqlSessionFactory")` `SqlSessionFactory` + a `codien` mapper scan limited to `vn.htmp.moldprofile.persistence.dao.codien` (new package), so codien mappers don't collide with the primary factory.

- [ ] **Step 1:** Add MySQL driver to `application/api/pom.xml` dependencies:

```xml
<dependency><groupId>com.mysql</groupId><artifactId>mysql-connector-j</artifactId><scope>runtime</scope></dependency>
```

- [ ] **Step 2:** Add codien config to `application.yml` (env-driven, read-only):

```yaml
app:
  codien:
    enabled: ${CODIEN_ENABLED:false}        # stub when false
    jdbc-url: ${CODIEN_URL:}
    username: ${CODIEN_USER:}
    password: ${CODIEN_PASSWORD:}
```

- [ ] **Step 3:** Create `CodienDataSourceConfig` — `@ConditionalOnProperty(prefix="app.codien", name="enabled", havingValue="true")`; builds a `HikariDataSource` (read-only) + a dedicated `SqlSessionFactoryBean` scanning `classpath*:.../dao/codien/*.xml`, registered under `codienSqlSessionFactory`. Do NOT attach `AuditInterceptor`.

- [ ] **Step 4: Commit**

```bash
git add application/api/pom.xml application/api/src/main/java/.../config/CodienDataSourceConfig.java application/api/src/main/resources/application.yml
git commit -m "feat(api): secondary read-only codien MySQL datasource (conditional)"
```

### Task B2: `MoldProfileAccessGate` port + codien adapter + stub

**Files:**
- Create: `security/core/.../port/MoldProfileAccessGate.java`
- Create: `application/api/.../security/adapter/CodienAccessGateAdapter.java` (+ codien mapper `persistence/.../dao/codien/CodienPermissionMapper.java` + `.xml`)
- Create stub: `application/api/.../security/adapter/StubAccessGate.java`
- Test: `application/api/src/test/java/.../security/CodienAccessGateTest.java` (stub-based)

**Interfaces:**
- Produces: `interface MoldProfileAccessGate { boolean exists(long uid); boolean hasMoldProfile(long uid); }`.

- [ ] **Step 1: Write the failing test** (stub gate behavior the bootstrap relies on):

```java
@Test void stubGate_existsAndMoldProfile() {
    StubAccessGate gate = new StubAccessGate(Set.of(6925L), Set.of(6925L));
    assertThat(gate.exists(6925L)).isTrue();
    assertThat(gate.exists(999L)).isFalse();
    assertThat(gate.hasMoldProfile(6925L)).isTrue();
}
```

- [ ] **Step 2: Run → fail** (`StubAccessGate` undefined). Run: `mvn -q -pl application/api -am test -Dtest=CodienAccessGateTest -Dsurefire.failIfNoSpecifiedTests=false`. Expected: compile/FAIL.

- [ ] **Step 3: Define the port**:

```java
public interface MoldProfileAccessGate {
    boolean exists(long uid);          // SUPERADMIN: portal user exists in codien
    boolean hasMoldProfile(long uid);  // normal: codien grants MOLD_PROFILE
}
```

- [ ] **Step 4: Implement `StubAccessGate`** (config-driven; `@ConditionalOnProperty(prefix="app.codien", name="enabled", havingValue="false", matchIfMissing=true)`): constructor takes two `Set<Long>` (existing uids, mold-profile uids) sourced from `@Value("${app.codien.stub.existing-uids:}")` / `${app.codien.stub.moldprofile-uids:}`.

- [ ] **Step 5: Implement `CodienAccessGateAdapter`** (`@ConditionalOnProperty(... enabled=true)`): uses `codienSqlSessionFactory` mapper `CodienPermissionMapper` with two queries:

```xml
<select id="existsEmployee" resultType="int">SELECT COUNT(1) FROM employees WHERE id = #{uid}</select>
<select id="hasMoldProfile" resultType="int">
  SELECT COUNT(1) FROM permissions p
  JOIN role_permissions rp ON rp.permission_id = p.id
  JOIN employees e ON e.role = rp.role_name
  WHERE e.id = #{uid} AND p.code = 'MOLD_PROFILE'
    AND NOT EXISTS (SELECT 1 FROM employee_permissions ep WHERE ep.employee_id=#{uid} AND ep.permission_id=p.id AND ep.is_granted=0)
  UNION
  SELECT COUNT(1) FROM permissions p JOIN employee_permissions ep ON ep.permission_id=p.id
  WHERE ep.employee_id=#{uid} AND ep.is_granted=1 AND p.code='MOLD_PROFILE'
</select>
```
`hasMoldProfile` returns true if any count > 0. Wrap calls in try/catch → on `Exception` rethrow as `GateUnavailableException` (fail-closed handled by caller).

- [ ] **Step 6: Run test → pass.** Run same command. Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add security/core/ application/api/ persistence/
git commit -m "feat(security): MoldProfileAccessGate port + codien adapter + stub"
```

### Task B3: `PortalTokenReader` port + cookie decoder + stub

**Files:**
- Create: `security/core/.../port/PortalTokenReader.java` (+ `port/PortalIdentity.java`)
- Create: `application/api/.../security/adapter/PortalCookieTokenReader.java`
- Test: `application/api/src/test/java/.../security/PortalCookieTokenReaderTest.java`

**Interfaces:**
- Produces: `record PortalIdentity(String maNV, long uid, String role)`; `interface PortalTokenReader { Optional<PortalIdentity> read(HttpServletRequest req); }`.

- [ ] **Step 1: Write the failing test** — decode a sample unsigned-parse JWT cookie:

```java
@Test void decodesCookieWithoutVerifying() {
    String payload = base64Url("{\"sub\":\"HP4667\",\"role\":\"SUPERADMIN\",\"uid\":6925}");
    String jwt = base64Url("{\"alg\":\"HS256\"}") + "." + payload + ".sig";
    MockHttpServletRequest req = new MockHttpServletRequest();
    req.setCookies(new Cookie("access_token", jwt));
    PortalIdentity id = new PortalCookieTokenReader().read(req).orElseThrow();
    assertThat(id.maNV()).isEqualTo("HP4667");
    assertThat(id.uid()).isEqualTo(6925L);
    assertThat(id.role()).isEqualTo("SUPERADMIN");
}
```

- [ ] **Step 2: Run → fail.** Run: `mvn -q -pl application/api -am test -Dtest=PortalCookieTokenReaderTest -Dsurefire.failIfNoSpecifiedTests=false`. Expected FAIL.

- [ ] **Step 3: Implement** — find cookie `access_token` (name from `${app.portal.cookie-name:access_token}`), split on `.`, base64url-decode the middle segment, parse JSON (Jackson) → `PortalIdentity(sub, uid, role)`. Missing cookie/malformed → `Optional.empty()`. **No signature verification.**

- [ ] **Step 4: Run → pass.** Expected PASS.

- [ ] **Step 5: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): PortalTokenReader (decode cookie, no verify)"
```

### Task B4: `HrDirectoryClient` port + adapter + `HrDirectoryCache`

**Files:**
- Create: `security/core/.../port/HrDirectoryClient.java` (+ `port/HrEmployee.java`)
- Create: `application/api/.../security/adapter/HrApiClient.java`
- Create: `security/core/.../config/HrDirectoryCache.java`
- Modify: `application/api/src/main/resources/application.yml` (`app.hr.url`, `app.hr.reload-interval`)
- Test: `application/api/src/test/java/.../security/HrDirectoryCacheTest.java` (stub client)

**Interfaces:**
- Produces: `record HrEmployee(String maNV, String hoVaTen, String email, String boPhan, String phongBan, String chucDanh, String trangThai)`; `interface HrDirectoryClient { List<HrEmployee> fetchEmployees(); }`; `HrDirectoryCache.findByMaNV(String): Optional<HrEmployee>` + `all(): List<HrEmployee>`.

- [ ] **Step 1: Write the failing test** — cache loads from a stub client, serves by MaNV, keeps old snapshot on reload error:

```java
@Test void cacheServesByMaNV_andKeepsOldOnError() {
    AtomicReference<List<HrEmployee>> data = new AtomicReference<>(List.of(
        new HrEmployee("HP0001","Nguyễn Văn Hào","","Ban Giám đốc","Công ty HTMP","Giám đốc","Bình thường")));
    HrDirectoryClient stub = () -> { var d = data.get(); if (d == null) throw new RuntimeException("down"); return d; };
    HrDirectoryCache cache = new HrDirectoryCache(stub);
    cache.reload();
    assertThat(cache.findByMaNV("HP0001")).isPresent();
    data.set(null); cache.reload();                       // reload fails
    assertThat(cache.findByMaNV("HP0001")).isPresent();   // old snapshot kept
}
```

- [ ] **Step 2: Run → fail.** Run: `mvn -q -pl application/api -am test -Dtest=HrDirectoryCacheTest -Dsurefire.failIfNoSpecifiedTests=false`. Expected FAIL.

- [ ] **Step 3: Implement `HrDirectoryCache`** — `volatile Map<String,HrEmployee> byMaNV`; `@PostConstruct reload()`; `@Scheduled(fixedDelayString="${app.hr.reload-interval:30m}") reload()`; reload calls `client.fetchEmployees()`, builds new map, swaps reference; on exception → log error, keep old map (don't clear). `findByMaNV`/`all` read the volatile snapshot.

- [ ] **Step 4: Implement `HrApiClient`** — Spring `RestClient` GET `${app.hr.url:http://10.0.9.254:3000/api/hralldata}` → `List<HrEmployee>` (Jackson maps `MaNV`,`HoVaTen`,`Email`,`BoPhan`,`PhongBan`,`ChucDanh`,`TrangThai` via `@JsonProperty`). Public API, no auth header.

- [ ] **Step 5: Enable scheduling** — ensure `@EnableScheduling` is active (already used by `RoutePermissionPolicyImpl`; confirm a `@Configuration @EnableScheduling` exists, else add to a config in api).

- [ ] **Step 6: Run test → pass.** Expected PASS.

- [ ] **Step 7: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): HR directory client + in-memory cache (startup + 30m reload)"
```

### Task B5: `SsoBootstrapService` + `/api/v1/auth/session` + provisioning

**Files:**
- Create: `application/api/.../security/adapter/UserProvisioningServiceImpl.java` (+ port `security/core/.../port/UserProvisioningService.java`)
- Create: `security/core/.../service/SsoBootstrapService.java`
- Create: `security/core/.../web/SsoBootstrapController.java` + `web/dto/SessionResponse.java`
- Modify: `config/SecurityModuleAutoConfiguration.java` (whitelist `/auth/session`; wire `SsoBootstrapService` bean)
- Test: `application/api/src/test/java/.../security/SsoBootstrapIntegrationTest.java`

**Interfaces:**
- Consumes: `PortalTokenReader`, `MoldProfileAccessGate`, `HrDirectoryCache`, `UserProvisioningService`, `EffectiveAuthorityResolver`, `JwtTokenService`.
- Produces: `record SessionResponse(String token, UserDto user, List<String> permissions)`; `UserProvisioningService.provision(String empCode, long uid, HrEmployee hr): void`.

- [ ] **Step 1: Write the failing integration test** (stubs wired via test profile):

```java
@Test void superadmin_existsInCodien_getsTokenAndFullAccess() throws Exception {
    // cookie: sub=HP9999, role=SUPERADMIN, uid=6925 ; stub gate: 6925 exists
    mockMvc.perform(get("/api/v1/auth/session").servletPath("/auth/session").cookie(portalCookie("HP9999",6925,"SUPERADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").exists())
        .andExpect(jsonPath("$.user.superadmin").value(true));
}
@Test void normal_withoutMoldProfile_denied() throws Exception {
    mockMvc.perform(get("/api/v1/auth/session").servletPath("/auth/session").cookie(portalCookie("HP0002",2,"USER")))
        .andExpect(status().isForbidden());
}
```

- [ ] **Step 2: Run → fail.** Run: `mvn -q -pl application/api -am test -Dtest=SsoBootstrapIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false`. Expected FAIL (404/no bean).

- [ ] **Step 3: Implement `SsoBootstrapService.bootstrap(HttpServletRequest)`**:

```java
PortalIdentity id = tokenReader.read(req).orElseThrow(() -> new AuthenticationCredentialsNotFoundException("No portal cookie"));
boolean superadmin = "SUPERADMIN".equalsIgnoreCase(id.role());
boolean allowed = superadmin ? gate.exists(id.uid()) : gate.hasMoldProfile(id.uid());   // fail-closed: gate throws -> 403
if (!allowed) throw new AccessDeniedException("No MOLD_PROFILE access");
HrEmployee hr = hrCache.findByMaNV(id.maNV()).orElse(null);
provisioning.provision(id.maNV(), id.uid(), hr);
Set<String> perms = superadmin ? Set.of("*") : resolver.resolve(id.maNV());
String token = jwt.issue(id.maNV(), hr != null ? hr.hoVaTen() : id.maNV(), superadmin);
return new SessionResponse(token, new UserDto(id.maNV(), hr!=null?hr.hoVaTen():null, id.role(), superadmin), List.copyOf(perms));
```
Wrap gate call so `GateUnavailableException` → `AccessDeniedException` (fail-closed).

- [ ] **Step 4: Implement `UserProvisioningServiceImpl.provision`** — upsert `users` by emp_code (insert if absent: emp_code, portal_uid, full_name/email from HR; else update portal_uid/full_name/email). Idempotent.

- [ ] **Step 5: Implement `SsoBootstrapController`** — `@GetMapping("${...}/auth/session")` calling the service; map `AuthenticationCredentialsNotFoundException`→401, `AccessDeniedException`→403 (the existing advice already maps these).

- [ ] **Step 6: Whitelist `/auth/session`** — add `"/auth/session"` to `DEFAULT_PUBLIC_PATHS` in `SecurityModuleAutoConfiguration` (replace the removed `/auth/login`).

- [ ] **Step 7: Run test → pass.** Expected PASS.

- [ ] **Step 8: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): SSO bootstrap /auth/session (gate + provision + issue local JWT)"
```

### Task B6: Remove password login

**Files:**
- Delete: `security/core/.../web/AuthController.java`, `web/dto/LoginRequest.java`, `web/dto/LoginResponse.java`
- Modify: `security/core/.../config/SecurityModuleAutoConfiguration.java` (remove `passwordEncoder` bean if now unused; keep if `BCrypt` referenced elsewhere — it is not after this), remove `/auth/login` from whitelist (done in B5)
- Modify/Delete: `application/api/.../security/SecurityUserServiceImpl.java` + the `SecurityUserService`/`SecurityUser` ports (now unused) — remove or repurpose
- Modify: any test referencing `/auth/login`

**Interfaces:**
- Removes: `POST /auth/login`, `SecurityUserService.loadByUsername`, `SecurityUser.passwordHash`.

- [ ] **Step 1: Delete** `AuthController`, `LoginRequest`, `LoginResponse`.
- [ ] **Step 2: Remove** `SecurityUserService` + `SecurityUser` ports and `SecurityUserServiceImpl` (no longer referenced once login is gone). Remove the `passwordEncoder` bean from `SecurityModuleAutoConfiguration`.
- [ ] **Step 3: Update tests** — replace any `/auth/login` login helper with a `/auth/session` bootstrap (portal cookie) helper; tests now obtain the local JWT from `/auth/session`.

- [ ] **Step 4: Run full api suite.**

Run: `mvn clean package -pl application/api -am`
Expected: BUILD SUCCESS, all tests pass.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "refactor(security): remove password login (replaced by portal SSO)"
```

---

## MILESTONE C — Frontend auth (no login screen)

### Task C1: FE auth store + bootstrap + Bearer + route guard

**Files:**
- Create: `mold-profile-fe/src/features/auth/composables/useAuthSession.ts` + `mold-profile-fe/src/app/stores/auth.ts` (Pinia)
- Modify: `mold-profile-fe/src/shared/api/httpClient.ts` (attach Bearer from auth store; on 401 re-bootstrap once)
- Modify: `mold-profile-fe/src/app/router/` guard (require session; no login route)

**Interfaces:**
- Consumes: `GET /api/v1/auth/session → { token, user, permissions[] }`.
- Produces: `useAuthStore()` with `token`, `user`, `permissions`, `bootstrap()`, `hasPermission(code)`.

- [ ] **Step 1: Pinia `auth` store** — state `{ token, user, permissions }`; action `bootstrap()` calls `GET /auth/session` (cookie sent automatically, `withCredentials: true`), stores token/user/permissions; getter `hasPermission(code) = user.superadmin || permissions.includes(code)`.
- [ ] **Step 2: `httpClient.ts`** — request interceptor adds `Authorization: Bearer ${authStore.token}` when present (keep existing `X-Request-Id`); response interceptor: on 401, call `bootstrap()` once and retry the original request; if still 401 → show "Không có quyền truy cập".
- [ ] **Step 3: Router guard** — `beforeEach`: if no `authStore.token`, `await authStore.bootstrap()`; on failure route to an "access denied" view. No `/login` route.
- [ ] **Step 4: Build FE.**

Run (from `mold-profile-fe/`): `npm run build`
Expected: build success, type-check passes.

- [ ] **Step 5: Commit**

```bash
git add mold-profile-fe/src/
git commit -m "feat(fe): portal-SSO auth store + bootstrap + bearer interceptor (no login screen)"
```

---

## Self-Review (completed by author)

**Spec coverage:** §3 bootstrap → B5; §4 RBAC/SUPERADMIN bypass → A3(step7)+B5; §5 identity empCode + schema → A1–A4; §6 ports+cache+multi-datasource → B1–B4; §6 codien query → B2; §7 remove password-login + uid→empCode → A3,A4,B6; FE → C1. Out-of-scope (§3.7 UI, domain, email, route_permissions for domain) intentionally excluded.

**Placeholders:** none — each task has concrete files, code, and run/expected commands. Open infra values (codien creds, HR URL) are env vars with documented keys and stub fallbacks, not code placeholders.

**Type consistency:** identity is `String empCode` across `JwtPrincipal`/`LoginInfo`/`SecurityUser`/`EffectiveAuthorityResolver`/mappers/audit; gate uses `long uid` (codien only); `PortalIdentity(maNV, uid, role)`; `JwtTokenService.issue(String,String,boolean)`; resolver `resolve(String)`. Consistent across tasks.

## Open items for the implementer (carry from spec §9)
1. Real codien connection (`CODIEN_URL/USER/PASSWORD`) + confirm `MOLD_PROFILE` is the exact `permissions.code`. Until then run with `app.codien.enabled=false` (StubAccessGate).
2. Confirm HR API returns a flat array; if paginated, adapt `HrApiClient`.
3. Confirm cookie name `access_token` + deploy mold-profile FE/BE on the SAME domain as the portal.
