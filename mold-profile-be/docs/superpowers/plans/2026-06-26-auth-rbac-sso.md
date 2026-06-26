# Auth SSO (cookie portal) + Nền tảng RBAC cục bộ — Kế hoạch triển khai

> **Dành cho agent tự động:** SUB-SKILL BẮT BUỘC: Dùng superpowers:subagent-driven-development (khuyến nghị) hoặc superpowers:executing-plans để triển khai plan này theo từng task. Các bước dùng cú pháp checkbox (`- [ ]`) để theo dõi.

**Mục tiêu:** Thay password-login bằng cookie-SSO từ portal, kiểm soát truy cập qua DB phân quyền codien (MySQL), và giữ RBAC cục bộ hiện có cho 24 quyền chi tiết — với danh tính người dùng đổi từ `uid` số sang chuỗi `empCode` (MaNV).

**Kiến trúc:** Backend đọc cookie `access_token` của portal tại một endpoint bootstrap duy nhất (`GET /api/v1/auth/session`), decode nó MÀ KHÔNG verify chữ ký, kiểm tra (gate) người dùng với codien (SUPERADMIN → tồn tại; còn lại → `MOLD_PROFILE`), provision một dòng `users` cục bộ keyed theo `emp_code`, rồi tự cấp JWT đã ký của chính nó dùng (Bearer) cho mọi call về sau. Phân quyền chi tiết vẫn ở RBAC Postgres cục bộ (roles ∪ grants − denies), enforced bởi các filter sẵn có. Hai hệ thống ngoài (codien MySQL, HR REST API) được giấu sau các port với stub điều khiển bằng config cho test.

**Tech Stack:** Java 21, Spring Boot 3.3.5, MyBatis 3.0.3, jjwt 0.12.6, PostgreSQL 16 (chính), MySQL (codien, phụ, chỉ-đọc), Caffeine cache, H2 (test, chế độ PostgreSQL). Frontend: Vue 3 + Pinia + Axios.

## Ràng buộc tổng thể (Global Constraints)

- Build bằng **JDK 21**; chạy mọi `mvn` từ `mold-profile-be/` (PowerShell: `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`).
- Verify theo từng phase: `mvn clean package -pl application/api -am` (api 37+ test trên H2). Toàn bộ: `mvn clean install -pl '!mybatis-generator,!mybatis-schema-migration'`.
- Package gốc Java `vn.htmp.moldprofile`; context path `/api/v1/`; soft delete `del_flag` (0=active).
- MyBatis: `resultMap` tường minh, XML đặt cùng package với mapper interface, `mapUnderscoreToCamelCase=true`, `jdbcTypeForNull=NULL`.
- Module nghiệp vụ KHÔNG ĐƯỢC phụ thuộc `security`; `application/api` sở hữu các security adapter và khai `security-core` trực tiếp.
- KHÔNG secret trong code/commit — creds codien + HR URL qua env (gitignored). JWT secret = `app.security.jwt.secret`.
- Danh tính là **`empCode` (String, = MaNV)** ở mọi nơi trong security-core/RBAC/audit; `uid` số CHỈ dùng để query codien.
- Cookie JWT được **decode, không verify chữ ký** (không có public key của portal). Cổng kiểm soát thực sự là codien + RBAC. **Fail-closed**: codien lỗi/timeout → deny.

---

## Kế hoạch & tiến độ (Epic · Task · Estimate · 1 tuần)

> **Giả định lập lịch:** thực thi bằng **Claude Code** (agent chạy plan chi tiết) + người giám sát/review → `Est` tính theo **giờ làm việc có giám sát**, không phải ngày-công thủ công. Trọn nền tảng (plan này + plan FE shell) gói trong **1 tuần: T2 29/06 → T6 03/07/2026** (~5h hữu ích/ngày). Điều kiện: (a) chốt sớm quyết định scope CRUD `User`/`UserPermission` ở Task 1.2 (giữ/bỏ/đổi); (b) codien/HR vẫn dùng stub (kết nối thật để sau — xem "Hạng mục còn mở"). Cột `(cũ)` map về ID task chi tiết bên dưới; `Ngày` = thứ tự ngày trong tuần (D1=29/06 … D5=03/07).

| Epic | Task | (cũ) | Mô tả ngắn | Est (giờ) | Ngày | Date |
|---|---|---|---|---|---|---|
| **E1 — Refactor danh tính → empCode** | 1.1 | A1 | Migration users/RBAC → emp_code + `permissions.category` + seed 24 quyền | 1.0 | D1 | T2 29/06 |
| | 1.2 | A2 | Entity/mapper/criteria `User` → emp_code · **BỎ** `/admin/users` CRUD · đổi `/admin/user-permissions` sang emp_code (blast radius) | 3.0 | D1 | T2 29/06 |
| | 1.3 | A3 | security-core đổi kiểu danh tính (empCode + cờ superadmin) | 1.5 | D1 | T2 29/06 |
| | 1.4 | A4 | adapter api + `AuditInterceptor` theo empCode | 1.0 | D2 | T3 30/06 |
| | 1.5 | A5 | cập nhật test + seed data, api suite xanh | 2.0 | D2 | T3 30/06 |
| **E2 — codien + ports + SSO bootstrap** | 2.1 | B1 | datasource codien MySQL phụ (chỉ-đọc, conditional) | 1.0 | D2 | T3 30/06 |
| | 2.2 | B2 | `MoldProfileAccessGate` port + stub + codien adapter | 1.5 | D3 | T4 01/07 |
| | 2.3 | B3 | `PortalTokenReader` (decode cookie, không verify) | 0.75 | D3 | T4 01/07 |
| | 2.4 | B4 | `HrDirectoryClient` + cache (startup + reload 30m) | 1.0 | D3 | T4 01/07 |
| | 2.5 | B5 | `SsoBootstrapService` + `/auth/session` + provisioning | 2.0 | D3 | T4 01/07 |
| | 2.6 | B6 | gỡ password login | 0.5 | D4 | T5 02/07 |
| **E3 — FE auth (không màn hình login)** | 3.1 | C1 | auth store + bootstrap + bearer interceptor + route guard | 1.5 | D5 | T6 03/07 |

**Tổng plan này: ~16.75 giờ.** Mốc trong tuần: Milestone A (E1) xong **D2 30/06**, Milestone B (E2) xong **D4 02/07**, FE auth (E3) xong **D5 03/07**. Nền tảng đầy đủ (gồm FE shell) xong **T6 03/07** → còn ~5 tuần trong 1.5 tháng cho màn hình nghiệp vụ.

---

## Cấu trúc file (File Structure)

**Migration (Postgres)** — `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/`
- Tạo `20260626000000_sso_identity_refactor.sql` — sửa `users` (emp_code PK, portal_uid, bỏ password/google_sub), trỏ lại FK của RBAC + cột audit sang VARCHAR emp_code, thêm `permissions.category`, seed 24 keys.

**entity** — `entity/src/main/java/vn/htmp/moldprofile/entity/generator/User.java` (sửa tay: PK String empCode).

**persistence** — `persistence/.../dao/custom/`
- Sửa `CustomUserAuthMapper.java` + `.xml`, `CustomUserPermissionMapper.java` + `.xml` (Long → String empCode).

**security-core** — `security/core/src/main/java/vn/htmp/moldprofile/security/`
- Sửa kiểu danh tính (String empCode + cờ superadmin): `jwt/JwtPrincipal.java`, `jwt/JwtTokenService.java`, `web/JwtAuthenticationFilter.java`, `web/DynamicAuthorizationFilter.java`, `port/SecurityUser.java`, `port/EffectiveAuthorityResolver.java`.
- Port mới: `port/PortalTokenReader.java` (+ value `PortalIdentity`), `port/MoldProfileAccessGate.java`, `port/HrDirectoryClient.java` (+ value `HrEmployee`).
- Mới: `web/SsoBootstrapController.java`, `service/SsoBootstrapService.java`, `web/dto/SessionResponse.java`, `config/HrDirectoryCache.java`.
- Sửa config: `config/SecurityModuleAutoConfiguration.java` (whitelist `/auth/session`, wire bean mới), `config/SecurityModuleProperties.java` (props hr + codien).
- Xóa: `web/AuthController.java`, `web/dto/LoginRequest.java`, `web/dto/LoginResponse.java`.

**framework** — `framework/.../security/model/LoginInfo.java` (uid Long → empCode String).

**application/api** — `application/api/src/main/java/vn/htmp/moldprofile/api/`
- Sửa: `security/SecurityUserServiceImpl.java` (→ provisioning service hoặc bỏ), `security/adapter/EffectiveAuthorityResolverImpl.java` (key long → String), `config/mybatis/intercept/AuditInterceptor.java` (Long → String), `MoldProfileApplication.java` (bật scheduling nếu cần).
- Adapter mới: `security/adapter/CodienAccessGateAdapter.java`, `security/adapter/PortalCookieTokenReader.java`, `security/adapter/HrApiClient.java`, `security/adapter/UserProvisioningServiceImpl.java`.
- Config mới: `config/CodienDataSourceConfig.java` (datasource MySQL phụ + SqlSessionFactory).
- `application/api/pom.xml`: thêm dependency MySQL driver.

**frontend** — `mold-profile-fe/src/`
- Sửa `shared/api/httpClient.ts` (Bearer từ auth store), `features/auth/` (bootstrap store), router guard.

---

## MILESTONE A — Refactor danh tính (Long `uid` → String `empCode`) + schema

> Kết quả: RBAC cục bộ chạy keyed theo `empCode`; mọi api test xanh. Password-login vẫn còn (gỡ ở Milestone B). Milestone này là refactor thuần + đổi schema; hành vi enforcement của RBAC không đổi ngoài kiểu key.

### Task A1: Migration — sửa schema `users` + RBAC sang `emp_code`

**Files:**
- Create: `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260626000000_sso_identity_refactor.sql`

**Interfaces:**
- Produces: `users(emp_code VARCHAR PK, portal_uid BIGINT, full_name, email, active, audit VARCHAR, del_flag)`; `user_roles(emp_code, role_id)`; `user_permissions(emp_code, permission_id, effect, audit VARCHAR)`; `permissions(... , category VARCHAR)`; seed 24 permission code.

- [ ] **Bước 1: Viết migration (up + undo)**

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

- [ ] **Bước 2: Mirror schema vào test resources** — cập nhật `application/api/src/test/resources/schema.sql` để `users`, `user_roles`, `user_permissions`, `permissions.category` khớp shape mới (H2 chế độ PostgreSQL). Cập nhật seed `data.sql` (xem Task A5).

- [ ] **Bước 3: Commit**

```bash
git add mybatis-schema-migration/.../20260626000000_sso_identity_refactor.sql application/api/src/test/resources/schema.sql
git commit -m "feat(db): repoint user identity to emp_code + permission category + seed 24 keys"
```

### Task A2 (1.2): Entity `User` + mapper + chốt scope CRUD User/UserPermission

> **QUYẾT ĐỊNH SCOPE (chốt 26/06):**
> 1. **BỎ** surface admin `/admin/users` CRUD — users tự provision qua SSO (Milestone B), username/password đã drop.
> 2. **GIỮ + đổi sang `emp_code`** entity/mapper/criteria **generated** của `User` (vì `UserPermissionServiceImpl`, `SecurityUserServiceImpl`, provisioning vẫn cần lookup user).
> 3. **ĐỔI KHOÁ sang `emp_code`** cho feature `/admin/user-permissions` (surface quản lý quyền §3.7 — bắt buộc giữ).

**Files:**
- Modify (→ emp_code): `entity/.../generator/User.java`; generated `persistence/.../dao/generator/UserMapper.java` + `.xml`; `entity/.../generator/UserCriteria.java`.
- Modify: `persistence/.../dao/custom/CustomUserAuthMapper.java` + `CustomUserAuthMapper.xml`, `CustomUserPermissionMapper.java` + `CustomUserPermissionMapper.xml` (Long → String empCode).
- **Delete** (bỏ User CRUD): `application/api/.../controller/admin/UserController.java`; `business/.../service/admin/UserService.java` + `impl/.../admin/UserServiceImpl.java`; `dto/.../admin/user/{request,dxo,response}/*` (UserCreateRequest, UserListRequest, UserDxo, UserListDxo, UserResponse, UserListResponse); test `UserCrudIntegrationTest`, `UserValidationIntegrationTest`; gỡ entry `endpoint.admin.user.*`.
- **Re-key emp_code** (giữ feature): `business/.../service/impl/admin/UserPermissionServiceImpl.java` (`viewUserPermissions(String empCode)`, `findActiveUser` theo emp_code, self-lock so `LoginInfo.getEmpCode()`); `application/api/.../controller/admin/UserPermissionController.java` (path param emp_code); `dto/.../admin/user_permission/*` (userId → empCode); generated `UserPermission` + `UserPermissionMapper`(`.xml`) + `UserPermissionCriteria` (cột `user_permissions.emp_code`); test `UserPermissionControllerIntegrationTest`, `UserPermissionGrantDenyE2EIntegrationTest`, `EffectivePermissionsIntegrationTest`.

**Interfaces:**
- Produces: `User{ String empCode; Long portalUid; String fullName; String email; String createdBy; String updatedBy; ... }`; `CustomUserAuthMapper.findByEmpCode(String)`, `findRoleCodes(String empCode)`; `CustomUserPermissionMapper.findEffectivePermissions(String empCode)`, `findRoleCodes/findInheritedPermissions/findGrantsByUserId/findDeniesByUserId(String empCode)`.

> LƯU Ý: `User`/`UserMapper` bình thường do mybatis sinh, nhưng đổi kiểu PK là một edit nền tảng một-lần; sửa tay entity `User` đã sinh và các custom mapper. Cập nhật table mapping `users` trong `mybatis-generator/.../generatorConfig.xml` về sau nếu regenerate.

- [ ] **Bước 1: Viết lại field entity `User`** cho khớp bảng `users` mới:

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

- [ ] **Bước 2: Đổi kiểu tham số interface custom mapper** `Long userId` → `String empCode` trong `CustomUserAuthMapper` (`findRoleCodes`, `findPermissionCodes`; đổi tên `findByUsername`→`findByEmpCode(String empCode)` trả về một row có `empCode`, `fullName`) và `CustomUserPermissionMapper` (cả năm method nhận `String empCode`).

- [ ] **Bước 3: Cập nhật mapper XML** — đổi SQL/`resultMap` để dùng cột `emp_code` và param `#{empCode}` (vd `WHERE u.emp_code = #{empCode}`, join role/permission qua `user_roles.emp_code` / `user_permissions.emp_code`). Giữ `resultMap` tường minh.

- [ ] **Bước 4: Compile persistence + entity**

Chạy: `mvn -q -pl entity,persistence -am test-compile`
Kỳ vọng: BUILD SUCCESS.

- [ ] **Bước 5: Commit**

```bash
git add entity/ persistence/
git commit -m "refactor(persistence): key user RBAC lookups by emp_code (String)"
```

### Task A3: Kiểu danh tính security-core → `String empCode` (+ cờ superadmin)

**Files:**
- Modify: `security/core/.../jwt/JwtPrincipal.java`, `jwt/JwtTokenService.java`, `web/JwtAuthenticationFilter.java`, `web/DynamicAuthorizationFilter.java`, `port/SecurityUser.java`, `port/EffectiveAuthorityResolver.java`
- Modify: `framework/.../security/model/LoginInfo.java`

**Interfaces:**
- Produces: `JwtPrincipal{ String empCode; String username; boolean superadmin }`; `LoginInfo{ String empCode; String username; boolean superadmin }` + `getEmpCode()`; `JwtTokenService.issue(String empCode, String username, boolean superadmin)` và `parse(String)→JwtPrincipal`; `EffectiveAuthorityResolver.resolve(String empCode)` / `invalidate(String empCode)` / `invalidateAll()`.
- Consumes: không có gì mới.

- [ ] **Bước 1: `JwtPrincipal`** — field `String empCode, String username, boolean superadmin` (giữ `@Value`). Các nơi gọi `getUid()` sẽ cập nhật bên dưới.

- [ ] **Bước 2: `LoginInfo`** (framework) — field `String empCode, String username, boolean superadmin`; đổi cách dùng getter `getUid()`→`getEmpCode()`. Giữ ThreadLocal `set/fromContext/clear`.

- [ ] **Bước 3: Port `SecurityUser`** — field `Long uid` → `String empCode` (tạm giữ username/passwordHash/enabled/roles/permissions; passwordHash gỡ ở Milestone B).

- [ ] **Bước 4: Port `EffectiveAuthorityResolver`** — đổi cả ba method: `Set<String> resolve(String empCode)`, `void invalidate(String empCode)`, `void invalidateAll()`.

- [ ] **Bước 5: `JwtTokenService`** — claims:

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
Cập nhật `renewIfNeeded` thành `issue(p.getEmpCode(), p.getUsername(), p.isSuperadmin())`.

- [ ] **Bước 6: `JwtAuthenticationFilter`** — dòng 43 thành `LoginInfo.set(new LoginInfo(principal.getEmpCode(), principal.getUsername(), principal.isSuperadmin()))`.

- [ ] **Bước 7: `DynamicAuthorizationFilter`** — thay phần trích uid số:

```java
String empCode = (auth.getPrincipal() instanceof JwtPrincipal p) ? p.getEmpCode() : null;
boolean superadmin = (auth.getPrincipal() instanceof JwtPrincipal p) && p.isSuperadmin();
if (superadmin) { chain.doFilter(req, res); return; }   // SUPERADMIN bypass
if (empCode == null) { accessDeniedHandler.handle(req, res, new AccessDeniedException("Unexpected principal")); return; }
// ... route lookup unchanged ...
Set<String> effective = resolver.resolve(empCode);
```
(Đặt nhánh superadmin bypass ngay sau check `publicPathsMatcher`, trước khi lookup route.)

- [ ] **Bước 8: Compile security-core + framework**

Chạy: `mvn -q -pl framework,security/core -am test-compile`
Kỳ vọng: BUILD SUCCESS (lưu ý: `JwtTokenServiceTest` cập nhật ở A5).

- [ ] **Bước 9: Commit**

```bash
git add security/core/ framework/
git commit -m "refactor(security): user identity Long uid -> String empCode + superadmin flag"
```

### Task A4: Các adapter application/api → `String empCode`

**Files:**
- Modify: `application/api/.../security/adapter/EffectiveAuthorityResolverImpl.java`
- Modify: `application/api/.../security/SecurityUserServiceImpl.java`
- Modify: `application/api/.../config/mybatis/intercept/AuditInterceptor.java`

**Interfaces:**
- Consumes: `EffectiveAuthorityResolver.resolve(String)`, `CustomUserPermissionMapper.findEffectivePermissions(String)`, `LoginInfo.getEmpCode()`.

- [ ] **Bước 1: `EffectiveAuthorityResolverImpl`** — `Cache<String, Set<String>>`; `resolve(String empCode)` / `invalidate(String empCode)`; `cache.get(empCode, k -> Set.copyOf(mapper.findEffectivePermissions(k)))`.

- [ ] **Bước 2: `SecurityUserServiceImpl`** — `loadByUsername` giờ theo đường emp_code: gọi `userAuthMapper.findByEmpCode(...)` map sang `.empCode(row.empCode)`. (Bean này sẽ bị provisioning thay thế ở Milestone B; ở đây chỉ cần giữ compile.)

- [ ] **Bước 3: `AuditInterceptor`** — `getUid(LoginInfo)` → `getEmpCode(LoginInfo)` trả về `String` (fallback `"system"` thay cho `0L`):

```java
private String getEmpCode(LoginInfo li) {
    return li != null && li.getEmpCode() != null ? li.getEmpCode() : "system";
}
```
Cập nhật hai chỗ gọi (createdBy/updatedBy). `setAuditingFields` bằng reflection giờ gán một `String` vào `createdBy`/`updatedBy` (field entity là `String` theo A2).

- [ ] **Bước 4: Commit**

```bash
git add application/api/
git commit -m "refactor(api): security adapters + audit interceptor keyed by empCode"
```

### Task A5: Cập nhật test + seed data; toàn bộ api suite xanh

**Files:**
- Modify: `application/api/src/test/resources/data.sql`, `schema.sql`
- Modify: `security/core/src/test/java/.../jwt/JwtTokenServiceTest.java`
- Modify: các api integration test tham chiếu user id số (vd `SecurityIntegrationTest`, `UserPermissionGrantDenyE2EIntegrationTest`, `EffectivePermissionsIntegrationTest`, `UserCrudIntegrationTest`).

- [ ] **Bước 1: Seed `data.sql`** với users + roles + grants keyed theo emp_code. Ví dụ:

```sql
INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HP0001', 1, 'Admin Test', 'admin@htmp.vn', 1, 'system', 'system'),
       ('HP0002', 2, 'Normal Test', 'normal@htmp.vn', 1, 'system', 'system');
-- roles/role_permissions seed (ADMIN role with USER_READ/USER_WRITE) keyed via user_roles(emp_code, role_id)
INSERT INTO user_roles (emp_code, role_id) SELECT 'HP0001', role_id FROM roles WHERE role_code='ADMIN';
```

- [ ] **Bước 2: Sửa `JwtTokenServiceTest`** dùng `issue("HP0001","admin",false)` + assert `parse(...).getEmpCode()=="HP0001"` và `isSuperadmin()==false`.

- [ ] **Bước 3: Cập nhật api integration test** — thay các giả định id-số bằng emp_code; nơi test mint token hoặc invalidate theo id số thì dùng empCode (vd `authorityResolver.invalidate("HP0002")`).

- [ ] **Bước 4: Chạy toàn bộ api suite**

Chạy: `mvn clean package -pl application/api -am`
Kỳ vọng: `Tests run: N, Failures: 0, Errors: 0` + BUILD SUCCESS.

- [ ] **Bước 5: Commit**

```bash
git add application/api/ security/core/
git commit -m "test: adapt RBAC + jwt tests to empCode identity"
```

---

## MILESTONE B — datasource codien, 3 port, SSO bootstrap, gỡ password login

> Kết quả: cookie-SSO chạy end-to-end với stub; password login đã gỡ. Test dùng port stub (không cần codien/HR thật).

### Task B1: Datasource codien MySQL phụ (chỉ-đọc)

**Files:**
- Modify: `application/api/pom.xml` (thêm dependency runtime `com.mysql:mysql-connector-j`)
- Create: `application/api/.../config/CodienDataSourceConfig.java`
- Modify: `application/api/src/main/resources/application.yml` (thêm `app.codien.*` + một block datasource `codien`)

**Interfaces:**
- Produces: một `SqlSessionFactory` `@Qualifier("codienSqlSessionFactory")` + một mapper scan `codien` giới hạn ở `vn.htmp.moldprofile.persistence.dao.codien` (package mới), để mapper codien không đụng với factory chính.

- [ ] **Bước 1:** Thêm MySQL driver vào dependencies của `application/api/pom.xml`:

```xml
<dependency><groupId>com.mysql</groupId><artifactId>mysql-connector-j</artifactId><scope>runtime</scope></dependency>
```

- [ ] **Bước 2:** Thêm config codien vào `application.yml` (điều khiển bằng env, chỉ-đọc):

```yaml
app:
  codien:
    enabled: ${CODIEN_ENABLED:false}        # stub when false
    jdbc-url: ${CODIEN_URL:}
    username: ${CODIEN_USER:}
    password: ${CODIEN_PASSWORD:}
```

- [ ] **Bước 3:** Tạo `CodienDataSourceConfig` — `@ConditionalOnProperty(prefix="app.codien", name="enabled", havingValue="true")`; build một `HikariDataSource` (chỉ-đọc) + một `SqlSessionFactoryBean` riêng scan `classpath*:.../dao/codien/*.xml`, đăng ký dưới `codienSqlSessionFactory`. KHÔNG gắn `AuditInterceptor`.

- [ ] **Bước 4: Commit**

```bash
git add application/api/pom.xml application/api/src/main/java/.../config/CodienDataSourceConfig.java application/api/src/main/resources/application.yml
git commit -m "feat(api): secondary read-only codien MySQL datasource (conditional)"
```

### Task B2: Port `MoldProfileAccessGate` + adapter codien + stub

**Files:**
- Create: `security/core/.../port/MoldProfileAccessGate.java`
- Create: `application/api/.../security/adapter/CodienAccessGateAdapter.java` (+ mapper codien `persistence/.../dao/codien/CodienPermissionMapper.java` + `.xml`)
- Create stub: `application/api/.../security/adapter/StubAccessGate.java`
- Test: `application/api/src/test/java/.../security/CodienAccessGateTest.java` (dựa trên stub)

**Interfaces:**
- Produces: `interface MoldProfileAccessGate { boolean exists(long uid); boolean hasMoldProfile(long uid); }`.

- [ ] **Bước 1: Viết test fail trước** (hành vi stub gate mà bootstrap phụ thuộc):

```java
@Test void stubGate_existsAndMoldProfile() {
    StubAccessGate gate = new StubAccessGate(Set.of(6925L), Set.of(6925L));
    assertThat(gate.exists(6925L)).isTrue();
    assertThat(gate.exists(999L)).isFalse();
    assertThat(gate.hasMoldProfile(6925L)).isTrue();
}
```

- [ ] **Bước 2: Chạy → fail** (`StubAccessGate` chưa định nghĩa). Chạy: `mvn -q -pl application/api -am test -Dtest=CodienAccessGateTest -Dsurefire.failIfNoSpecifiedTests=false`. Kỳ vọng: compile/FAIL.

- [ ] **Bước 3: Định nghĩa port**:

```java
public interface MoldProfileAccessGate {
    boolean exists(long uid);          // SUPERADMIN: portal user exists in codien
    boolean hasMoldProfile(long uid);  // normal: codien grants MOLD_PROFILE
}
```

- [ ] **Bước 4: Hiện thực `StubAccessGate`** (điều khiển bằng config; `@ConditionalOnProperty(prefix="app.codien", name="enabled", havingValue="false", matchIfMissing=true)`): constructor nhận hai `Set<Long>` (uid tồn tại, uid mold-profile) lấy từ `@Value("${app.codien.stub.existing-uids:}")` / `${app.codien.stub.moldprofile-uids:}`.

- [ ] **Bước 5: Hiện thực `CodienAccessGateAdapter`** (`@ConditionalOnProperty(... enabled=true)`): dùng mapper `CodienPermissionMapper` qua `codienSqlSessionFactory` với hai query:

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
`hasMoldProfile` trả về true nếu có count > 0. Bọc các call trong try/catch → khi gặp `Exception` thì ném lại thành `GateUnavailableException` (fail-closed do caller xử lý).

- [ ] **Bước 6: Chạy test → pass.** Chạy cùng lệnh. Kỳ vọng: PASS.

- [ ] **Bước 7: Commit**

```bash
git add security/core/ application/api/ persistence/
git commit -m "feat(security): MoldProfileAccessGate port + codien adapter + stub"
```

### Task B3: Port `PortalTokenReader` + decoder cookie + stub

**Files:**
- Create: `security/core/.../port/PortalTokenReader.java` (+ `port/PortalIdentity.java`)
- Create: `application/api/.../security/adapter/PortalCookieTokenReader.java`
- Test: `application/api/src/test/java/.../security/PortalCookieTokenReaderTest.java`

**Interfaces:**
- Produces: `record PortalIdentity(String maNV, long uid, String role)`; `interface PortalTokenReader { Optional<PortalIdentity> read(HttpServletRequest req); }`.

- [ ] **Bước 1: Viết test fail trước** — decode một cookie JWT mẫu kiểu parse-không-ký:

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

- [ ] **Bước 2: Chạy → fail.** Chạy: `mvn -q -pl application/api -am test -Dtest=PortalCookieTokenReaderTest -Dsurefire.failIfNoSpecifiedTests=false`. Kỳ vọng FAIL.

- [ ] **Bước 3: Hiện thực** — tìm cookie `access_token` (tên lấy từ `${app.portal.cookie-name:access_token}`), split theo `.`, base64url-decode đoạn giữa, parse JSON (Jackson) → `PortalIdentity(sub, uid, role)`. Thiếu cookie/sai định dạng → `Optional.empty()`. **Không verify chữ ký.**

- [ ] **Bước 4: Chạy → pass.** Kỳ vọng PASS.

- [ ] **Bước 5: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): PortalTokenReader (decode cookie, no verify)"
```

### Task B4: Port `HrDirectoryClient` + adapter + `HrDirectoryCache`

**Files:**
- Create: `security/core/.../port/HrDirectoryClient.java` (+ `port/HrEmployee.java`)
- Create: `application/api/.../security/adapter/HrApiClient.java`
- Create: `security/core/.../config/HrDirectoryCache.java`
- Modify: `application/api/src/main/resources/application.yml` (`app.hr.url`, `app.hr.reload-interval`)
- Test: `application/api/src/test/java/.../security/HrDirectoryCacheTest.java` (stub client)

**Interfaces:**
- Produces: `record HrEmployee(String maNV, String hoVaTen, String email, String boPhan, String phongBan, String chucDanh, String trangThai)`; `interface HrDirectoryClient { List<HrEmployee> fetchEmployees(); }`; `HrDirectoryCache.findByMaNV(String): Optional<HrEmployee>` + `all(): List<HrEmployee>`.

- [ ] **Bước 1: Viết test fail trước** — cache nạp từ stub client, phục vụ theo MaNV, giữ snapshot cũ khi reload lỗi:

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

- [ ] **Bước 2: Chạy → fail.** Chạy: `mvn -q -pl application/api -am test -Dtest=HrDirectoryCacheTest -Dsurefire.failIfNoSpecifiedTests=false`. Kỳ vọng FAIL.

- [ ] **Bước 3: Hiện thực `HrDirectoryCache`** — `volatile Map<String,HrEmployee> byMaNV`; `@PostConstruct reload()`; `@Scheduled(fixedDelayString="${app.hr.reload-interval:30m}") reload()`; reload gọi `client.fetchEmployees()`, build map mới, swap reference; khi exception → log error, giữ map cũ (đừng clear). `findByMaNV`/`all` đọc snapshot volatile.

- [ ] **Bước 4: Hiện thực `HrApiClient`** — `RestClient` của Spring GET `${app.hr.url:http://10.0.9.254:3000/api/hralldata}` → `List<HrEmployee>` (Jackson map `MaNV`,`HoVaTen`,`Email`,`BoPhan`,`PhongBan`,`ChucDanh`,`TrangThai` qua `@JsonProperty`). API public, không header auth.

- [ ] **Bước 5: Bật scheduling** — đảm bảo `@EnableScheduling` đang active (đã dùng bởi `RoutePermissionPolicyImpl`; xác nhận có một `@Configuration @EnableScheduling`, nếu không thì thêm vào một config trong api).

- [ ] **Bước 6: Chạy test → pass.** Kỳ vọng PASS.

- [ ] **Bước 7: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): HR directory client + in-memory cache (startup + 30m reload)"
```

### Task B5: `SsoBootstrapService` + `/api/v1/auth/session` + provisioning

**Files:**
- Create: `application/api/.../security/adapter/UserProvisioningServiceImpl.java` (+ port `security/core/.../port/UserProvisioningService.java`)
- Create: `security/core/.../service/SsoBootstrapService.java`
- Create: `security/core/.../web/SsoBootstrapController.java` + `web/dto/SessionResponse.java`
- Modify: `config/SecurityModuleAutoConfiguration.java` (whitelist `/auth/session`; wire bean `SsoBootstrapService`)
- Test: `application/api/src/test/java/.../security/SsoBootstrapIntegrationTest.java`

**Interfaces:**
- Consumes: `PortalTokenReader`, `MoldProfileAccessGate`, `HrDirectoryCache`, `UserProvisioningService`, `EffectiveAuthorityResolver`, `JwtTokenService`.
- Produces: `record SessionResponse(String token, UserDto user, List<String> permissions)`; `UserProvisioningService.provision(String empCode, long uid, HrEmployee hr): void`.

- [ ] **Bước 1: Viết integration test fail trước** (stub wire qua test profile):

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

- [ ] **Bước 2: Chạy → fail.** Chạy: `mvn -q -pl application/api -am test -Dtest=SsoBootstrapIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false`. Kỳ vọng FAIL (404/không có bean).

- [ ] **Bước 3: Hiện thực `SsoBootstrapService.bootstrap(HttpServletRequest)`**:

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
Bọc call gate sao cho `GateUnavailableException` → `AccessDeniedException` (fail-closed).

- [ ] **Bước 4: Hiện thực `UserProvisioningServiceImpl.provision`** — upsert `users` theo emp_code (insert nếu chưa có: emp_code, portal_uid, full_name/email từ HR; nếu có thì update portal_uid/full_name/email). Idempotent.

- [ ] **Bước 5: Hiện thực `SsoBootstrapController`** — `@GetMapping("${...}/auth/session")` gọi service; map `AuthenticationCredentialsNotFoundException`→401, `AccessDeniedException`→403 (advice sẵn có đã map các cái này).

- [ ] **Bước 6: Whitelist `/auth/session`** — thêm `"/auth/session"` vào `DEFAULT_PUBLIC_PATHS` trong `SecurityModuleAutoConfiguration` (thay cho `/auth/login` đã gỡ).

- [ ] **Bước 7: Chạy test → pass.** Kỳ vọng PASS.

- [ ] **Bước 8: Commit**

```bash
git add security/core/ application/api/
git commit -m "feat(security): SSO bootstrap /auth/session (gate + provision + issue local JWT)"
```

### Task B6: Gỡ password login

**Files:**
- Delete: `security/core/.../web/AuthController.java`, `web/dto/LoginRequest.java`, `web/dto/LoginResponse.java`
- Modify: `security/core/.../config/SecurityModuleAutoConfiguration.java` (gỡ bean `passwordEncoder` nếu giờ không dùng; giữ nếu `BCrypt` còn tham chiếu ở chỗ khác — sau bước này thì không), gỡ `/auth/login` khỏi whitelist (đã làm ở B5)
- Modify/Delete: `application/api/.../security/SecurityUserServiceImpl.java` + các port `SecurityUserService`/`SecurityUser` (giờ không dùng) — gỡ hoặc tái mục đích
- Modify: bất kỳ test nào tham chiếu `/auth/login`

**Interfaces:**
- Removes: `POST /auth/login`, `SecurityUserService.loadByUsername`, `SecurityUser.passwordHash`.

- [ ] **Bước 1: Delete** `AuthController`, `LoginRequest`, `LoginResponse`.
- [ ] **Bước 2: Gỡ** các port `SecurityUserService` + `SecurityUser` và `SecurityUserServiceImpl` (không còn ai tham chiếu sau khi bỏ login). Gỡ bean `passwordEncoder` khỏi `SecurityModuleAutoConfiguration`.
- [ ] **Bước 3: Cập nhật test** — thay mọi helper login `/auth/login` bằng helper bootstrap `/auth/session` (cookie portal); test giờ lấy JWT cục bộ từ `/auth/session`.

- [ ] **Bước 4: Chạy toàn bộ api suite.**

Chạy: `mvn clean package -pl application/api -am`
Kỳ vọng: BUILD SUCCESS, mọi test pass.

- [ ] **Bước 5: Commit**

```bash
git add -A
git commit -m "refactor(security): remove password login (replaced by portal SSO)"
```

---

## MILESTONE C — Frontend auth (không có màn hình login)

### Task C1: FE auth store + bootstrap + Bearer + route guard

**Files:**
- Create: `mold-profile-fe/src/features/auth/composables/useAuthSession.ts` + `mold-profile-fe/src/app/stores/auth.ts` (Pinia)
- Modify: `mold-profile-fe/src/shared/api/httpClient.ts` (gắn Bearer từ auth store; khi 401 re-bootstrap một lần)
- Modify: guard `mold-profile-fe/src/app/router/` (yêu cầu session; không có route login)

**Interfaces:**
- Consumes: `GET /api/v1/auth/session → { token, user, permissions[] }`.
- Produces: `useAuthStore()` với `token`, `user`, `permissions`, `bootstrap()`, `hasPermission(code)`.

- [ ] **Bước 1: Pinia store `auth`** — state `{ token, user, permissions }`; action `bootstrap()` gọi `GET /auth/session` (cookie gửi tự động, `withCredentials: true`), lưu token/user/permissions; getter `hasPermission(code) = user.superadmin || permissions.includes(code)`.
- [ ] **Bước 2: `httpClient.ts`** — request interceptor thêm `Authorization: Bearer ${authStore.token}` khi có (giữ `X-Request-Id` sẵn có); response interceptor: khi 401, gọi `bootstrap()` một lần rồi retry request gốc; nếu vẫn 401 → hiện "Không có quyền truy cập".
- [ ] **Bước 3: Router guard** — `beforeEach`: nếu chưa có `authStore.token`, `await authStore.bootstrap()`; khi thất bại điều hướng tới view "access denied". Không có route `/login`.
- [ ] **Bước 4: Build FE.**

Chạy (từ `mold-profile-fe/`): `npm run build`
Kỳ vọng: build thành công, type-check pass.

- [ ] **Bước 5: Commit**

```bash
git add mold-profile-fe/src/
git commit -m "feat(fe): portal-SSO auth store + bootstrap + bearer interceptor (no login screen)"
```

---

## Tự review (do tác giả hoàn thành)

**Độ phủ spec:** §3 bootstrap → B5; §4 RBAC/SUPERADMIN bypass → A3(bước7)+B5; §5 danh tính empCode + schema → A1–A4; §6 ports+cache+multi-datasource → B1–B4; §6 query codien → B2; §7 gỡ password-login + uid→empCode → A3,A4,B6; FE → C1. Ngoài phạm vi (UI §3.7, domain, email, route_permissions cho domain) chủ động loại trừ.

**Placeholder:** không có — mỗi task có file cụ thể, code, và lệnh run/expected. Các giá trị hạ tầng mở (creds codien, HR URL) là env var với key được tài liệu hóa và fallback stub, không phải placeholder trong code.

**Nhất quán kiểu:** danh tính là `String empCode` xuyên suốt `JwtPrincipal`/`LoginInfo`/`SecurityUser`/`EffectiveAuthorityResolver`/mapper/audit; gate dùng `long uid` (chỉ codien); `PortalIdentity(maNV, uid, role)`; `JwtTokenService.issue(String,String,boolean)`; resolver `resolve(String)`. Nhất quán qua các task.

## Hạng mục còn mở cho người triển khai (mang theo từ spec §9)
1. Kết nối codien thật (`CODIEN_URL/USER/PASSWORD`) + xác nhận `MOLD_PROFILE` đúng là `permissions.code`. Trong lúc chưa có thì chạy với `app.codien.enabled=false` (StubAccessGate).
2. Xác nhận HR API trả về mảng phẳng; nếu phân trang thì chỉnh `HrApiClient`.
3. Xác nhận tên cookie `access_token` + deploy mold-profile FE/BE TRÊN CÙNG domain với portal.
