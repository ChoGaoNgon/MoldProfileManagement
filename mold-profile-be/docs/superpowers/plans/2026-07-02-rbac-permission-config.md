# RBAC — Màn "Cấu hình quyền" (§3.7) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Màn `/permissions` cho admin gán quyền theo nhân viên: hợp nhất gate về `permission.manage`, bật method security thật, catalog quyền theo category, danh bạ NV từ HR, ma trận tri-state + bulk-toggle grant/deny, nhóm NV chọn nhanh.

**Architecture:** BE Spring Boot 3 multi-module (business decoupled security qua port `HrDirectoryPort`; cache `effectiveAuthorities` chuyển sang Spring Cache + evict chủ động). FE Vue 3 SPA feature-sliced `src/features/permissions/`. Spec đầy đủ: `mold-profile-be/docs/superpowers/specs/2026-07-02-rbac-permission-config-design.md`.

**Tech Stack:** Java 21 · Spring Boot 3.3.5 · MyBatis · PostgreSQL 16 (test H2 MODE=PostgreSQL) · Spring Security 6 + JWT · Vue 3 + Nuxt UI v3 + TanStack Query.

## Global Constraints

- Build BE (Windows): `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'` rồi chạy mvn **với cwd = `mold-profile-be/`**. Full build: `mvn clean install -pl -mybatis-generator,-mybatis-schema-migration`. Test api: `mvn test -pl application/api`.
- FE: cwd = `mold-profile-fe/`; typecheck: `npm run typecheck`; test: `npm test`.
- `route_permissions.path_pattern` = **servletPath, KHÔNG có `/api/v1`**. MockMvc test PHẢI set `.servletPath(path)`.
- Mọi endpoint mới (không public) PHẢI có row `route_permissions` (prod fail-fast qua `RoutePermissionCoverageVerifier`) + seed tương ứng trong test `data.sql`.
- Feature CRUD pattern 10 mục (`mold-profile-be/CLAUDE.md`): service ở business-implementation; controller SpEL `endpoint.yml` + `@PreAuthorize`; validate REQUEST→DXO qua `bindingResultWithValidate`; KHÔNG `@RequestParam` rời rạc; soft delete `EDeleteFlag`; enum `E*` cho DB-code; `ServiceException(HttpStatus, msg)`; KHÔNG JdbcTemplate trong service.
- `business-implementation` KHÔNG phụ thuộc module `security` (dùng port ở business-interface, adapter ở application/api).
- Generated code (`*.generator.*`) KHÔNG sửa tay — NGOẠI LỆ có chủ ý ở Task 3 (map `category`, đã sanctioned trong DATABASE.md).
- Conventional commits, tiếng Việt cho artifact hướng người dùng. KHÔNG commit thẳng `main`.
- Migration format: header `-- // <tên>`, DDL forward, `-- //@UNDO`, DDL đảo. Seed idempotent `WHERE NOT EXISTS`.
- Response style controller mới: `ResponseEntity` + static factory `RESPONSE.of(...)` (KHÔNG bọc `Envelope`).

## Bối cảnh code hiện tại (facts đã rà — đừng tin trí nhớ, đây là hiện trạng)

- `EPermissionCode` (framework/enums) hiện: `USER_READ, USER_WRITE, RBAC_MANAGE("RBAC_MANAGE"), MOLD_*`.
- **KHÔNG có `@EnableMethodSecurity` ở đâu** → mọi `@PreAuthorize` hiện là chữ chết. `JwtAuthenticationFilter` set authorities RỖNG (cố ý). Gate thật duy nhất = `DynamicAuthorizationFilter` (security/core/web).
- `permissions.category` có trong DB + test schema.sql nhưng CHƯA map vào `Permission.java`/`PermissionMapper.xml`.
- DB có 2 row trùng nghĩa: `RBAC_MANAGE` (gán ADMIN + gate 8 route admin) và `permission.manage` (mồ côi, seed `20260626000000`).
- `users` PK = `emp_code` VARCHAR(50); `portal_uid` **NULLABLE** → provision-on-assign KHÔNG cần uid sentinel, để null.
- Test lấy token qua `JwtTokenService.issue(empCode, username, superadmin)` — KHÔNG có HTTP login. Test seed: HP0001 (ADMIN: USER_READ,USER_WRITE,RBAC_MANAGE), HP0002 (USER: USER_READ), HPMM01 (MASTER_MGR: master.manage)...
- `StubHrDirectoryClient` (test/dev khi `app.hr.enabled=false`) trả **danh sách RỖNG** — test danh bạ phải tự cung cấp bean `HrDirectoryClient`.
- `EffectiveAuthorityResolverImpl` (application/api/.../security/adapter) dùng Caffeine thủ công TTL 30s; port có `resolve/invalidate/invalidateAll`.
- Controller admin hiện có: `RoutePermissionController`, `UserPermissionController` (cả 2 KHÔNG có `@PreAuthorize`). `MasterDataController` là pattern mới nhất (CÓ `@PreAuthorize`).
- **`BatchApplication` scan `vn.htmp.moldprofile` toàn bộ** → mọi `@Service` business được khởi tạo cả trong batch context (có `BatchContextLoadsTest`). Bean business inject dependency mà CHỈ application/api cung cấp (port adapter, CacheManager) PHẢI dùng `ObjectProvider<T>` lazy, nếu không batch fail start.
- `endpoint.yml` đã có `endpoint.admin.route_permission.*` + `endpoint.admin.user_permission.*`.

## File Structure (tổng quan file tạo/sửa)

```
BE:
  mybatis-schema-migration/.../scripts/
    20260702000000_permission_manage_rename.sql        (Task 1 - tạo)
    20260702100000_rbac_permission_config_routes.sql   (Task 5 - tạo)
    20260702200000_permission_groups.sql               (Task 11 - tạo)
  framework/.../enums/EPermissionCode.java             (Task 1 - sửa)
  framework/.../i18n/MessageKeys.java                  (Task 1 - sửa)
  framework/.../constants/CacheNames.java              (Task 4 - tạo)
  framework/.../constants/HrStatus.java                (Task 6 - tạo)
  security/core/.../config/SecurityModuleAutoConfiguration.java (Task 2 - sửa)
  security/core/.../web/DynamicAuthorizationFilter.java (Task 2 - sửa)
  security/core/.../port/EffectiveAuthorityResolver.java (Task 2 - sửa)
  application/api/.../security/adapter/EffectiveAuthorityResolverImpl.java (Task 2,4 - sửa)
  application/api/.../security/adapter/HrDirectoryPortAdapter.java (Task 6 - tạo)
  application/api/.../config/CacheConfig.java          (Task 4 - tạo)
  application/api/.../controller/admin/PermissionCatalogController.java (Task 5 - tạo)
  application/api/.../controller/admin/EmployeeDirectoryController.java (Task 6 - tạo)
  application/api/.../controller/admin/PermissionMatrixController.java (Task 8,9 - tạo)
  application/api/.../controller/admin/PermissionGroupController.java (Task 12 - tạo)
  entity/.../generator/Permission.java                 (Task 3 - sửa tay có chủ ý)
  entity/.../generator/{PermissionGroup,PermissionGroupMember}*.java (Task 11 - generate)
  entity/.../projection/EmpPermissionRow.java          (Task 8 - tạo)
  persistence/.../dao/generator/PermissionMapper.xml   (Task 3 - sửa tay có chủ ý)
  persistence/.../dao/custom/CustomUserPermissionMapper.{java,xml} (Task 8 - sửa)
  business/business-interface/.../port/{HrDirectoryPort,HrEmployeeInfo}.java (Task 6 - tạo)
  business/business-interface/.../service/admin/{PermissionCatalogService,EmployeeDirectoryService,PermissionMatrixService,PermissionGroupService}.java (Task 5,6,8,12 - tạo)
  business/business-implementation/.../service/impl/admin/*Impl.java + PermissionToggleProcessor.java
  dto/.../admin/{permission,employee,permission_group}/... (request/dxo/response)
  application/api/src/main/resources/endpoint.yml      (Task 5 - sửa)
  application/api/src/test/resources/{schema.sql,data.sql} (Task 1,3,5,11 - sửa)
  application/api/src/test/java/.../  (integration tests mỗi task)
FE (mold-profile-fe/src/):
  features/permissions/api/permissionAdminApi.ts       (Task 7 - tạo)
  features/permissions/model/{useEmployeeDirectory,usePermissionMatrix,usePermissionGroups}.ts (Task 7,10,13)
  features/permissions/ui/{EmployeeDirectoryTree,PermissionMatrix,QuickGroupsSection}.vue (Task 7,10,13)
  pages/PermissionsPage.vue                            (Task 7,10,13 - sửa)
```

---

### Task 1: Migration hợp nhất `RBAC_MANAGE` → `permission.manage` + đổi code/enum/test

**Files:**
- Create: `mold-profile-be/mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260702000000_permission_manage_rename.sql`
- Modify: `mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/enums/EPermissionCode.java`
- Modify: `mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/i18n/MessageKeys.java`
- Modify: `mold-profile-be/business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/admin/UserPermissionServiceImpl.java`
- Modify: `mold-profile-be/application/api/src/test/resources/data.sql` (dòng 4)
- Modify tests: `application/api/src/test/java/vn/htmp/moldprofile/api/controller/admin/UserPermissionControllerIntegrationTest.java`, `.../security/UserPermissionGrantDenyE2EIntegrationTest.java`, `.../security/EffectivePermissionsIntegrationTest.java`, `.../security/adapter/RoutePermissionPolicyImplIntegrationTest.java`, `.../controller/admin/RoutePermissionControllerIntegrationTest.java` (comment)

**Interfaces:**
- Produces: enum constant `EPermissionCode.PERMISSION_MANAGE` với `.getCode()` = `"permission.manage"` (Task 9 dùng cho self-lock). DB/test-seed chỉ còn 1 permission code `permission.manage` (id 3 trong data.sql), name `Cấu hình quyền người dùng`.

- [ ] **Step 1: Sửa test trước (TDD — đổi kỳ vọng sang `permission.manage`)**

Trong 4 file test, thay TOÀN BỘ chuỗi literal `RBAC_MANAGE` → `permission.manage` (giữ nguyên tên method test nếu chứa RBAC_MANAGE thì đổi thành `PermissionManage`, vd `selfDeny_RBAC_MANAGE_returns400` → `selfDeny_permissionManage_returns400`). Cụ thể:
- `UserPermissionControllerIntegrationTest`: JSON body `{"permissionCode":"permission.manage","effect":"DENY"}`; comment "admin HP0001 holds permission.manage".
- `UserPermissionGrantDenyE2EIntegrationTest`: 2 câu SQL `WHERE permission_code='permission.manage'`; comment.
- `EffectivePermissionsIntegrationTest`: 4 assertion `containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "permission.manage")` (và biến thể).
- `RoutePermissionPolicyImplIntegrationTest`: 2 chỗ `assertThat(perm).contains("permission.manage")`.
- `RoutePermissionControllerIntegrationTest`: chỉ comment.

- [ ] **Step 2: Chạy test để xác nhận fail**

```powershell
# cwd = mold-profile-be
mvn test -pl application/api "-Dtest=UserPermissionControllerIntegrationTest,EffectivePermissionsIntegrationTest,RoutePermissionPolicyImplIntegrationTest,UserPermissionGrantDenyE2EIntegrationTest"
```
Expected: FAIL (data.sql vẫn seed `RBAC_MANAGE`).

- [ ] **Step 3: Viết migration**

File `20260702000000_permission_manage_rename.sql`:

```sql
-- // permission_manage_rename
-- Hợp nhất 2 key trùng nghĩa: RBAC_MANAGE (đang gate 8 route admin + gán ADMIN)
-- và permission.manage (seed 20260626000000, mồ côi). Rẻ vì route_permissions/
-- role_permissions/user_permissions tham chiếu permission_id: chỉ cần xóa row mồ côi
-- rồi UPDATE code của row RBAC_MANAGE — mọi gán quyền cũ tự đi theo id.

-- 1. Dọn row permission.manage mồ côi (phòng hờ có tham chiếu thủ công thì gỡ luôn —
--    row này chưa từng được seed vào role/route nào).
DELETE FROM role_permissions  WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM user_permissions  WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM route_permissions WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM permissions WHERE permission_code='permission.manage';

-- 2. Rename RBAC_MANAGE → permission.manage (route/role/grant cũ giữ nguyên qua permission_id).
UPDATE permissions
   SET permission_code = 'permission.manage',
       permission_name = 'Cấu hình quyền người dùng',
       category        = 'Hệ thống'
 WHERE permission_code = 'RBAC_MANAGE';

-- //@UNDO
UPDATE permissions
   SET permission_code = 'RBAC_MANAGE',
       permission_name = 'Manage RBAC route/user permissions',
       category        = NULL
 WHERE permission_code = 'permission.manage';

INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT 'permission.manage', 'Cấu hình quyền người dùng', 'Hệ thống', 'system', 'system'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permission_code = 'permission.manage');
```

- [ ] **Step 4: Đổi enum + message key + service**

`EPermissionCode.java` — thay dòng `RBAC_MANAGE("RBAC_MANAGE"),` bằng:

```java
    PERMISSION_MANAGE("permission.manage"),
```

`MessageKeys.java` — đổi tên constant (giữ nguyên value):

```java
    public static final String ERROR_SELF_LOCK_PERMISSION_MANAGE = "error.permission.self_lock";
```

`UserPermissionServiceImpl.java` — self-lock guard đổi thành:

```java
        // Self-lock guard: cannot DENY permission.manage on yourself
        if (dxo.getEmpCode().equals(currentEmpCode)
                && EPermissionCode.PERMISSION_MANAGE.getCode().equals(dxo.getPermissionCode())
                && EUserPermissionEffect.DENY.getCode().equals(dxo.getEffect())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Cannot DENY permission.manage on yourself");
        }
```

Grep toàn repo BE xác nhận không còn tham chiếu Java nào tới `RBAC_MANAGE` ngoài migration cũ `20260618000001` (giữ nguyên — lịch sử) và docs.

- [ ] **Step 5: Đổi test seed `data.sql` dòng 4**

```sql
       (3, 'permission.manage', 'Cấu hình quyền người dùng', 'system', 'system');
```

- [ ] **Step 6: Chạy lại test — pass**

```powershell
mvn test -pl application/api
```
Expected: BUILD SUCCESS toàn bộ (chạy full để bắt regression).

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(rbac): hợp nhất RBAC_MANAGE -> permission.manage (migration rename + enum + test)"
```

---

### Task 2: Bật method security thật (`@EnableMethodSecurity` + populate authorities)

**Files:**
- Modify: `mold-profile-be/security/core/src/main/java/vn/htmp/moldprofile/security/port/EffectiveAuthorityResolver.java`
- Modify: `mold-profile-be/security/core/src/main/java/vn/htmp/moldprofile/security/web/DynamicAuthorizationFilter.java`
- Modify: `mold-profile-be/security/core/src/main/java/vn/htmp/moldprofile/security/config/SecurityModuleAutoConfiguration.java`
- Modify: `mold-profile-be/security/core/src/main/java/vn/htmp/moldprofile/security/web/JwtAuthenticationFilter.java` (chỉ comment)
- Modify: `mold-profile-be/persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomUserPermissionMapper.{java,xml}`
- Modify: `mold-profile-be/application/api/src/main/java/vn/htmp/moldprofile/api/security/adapter/EffectiveAuthorityResolverImpl.java`
- Test: `mold-profile-be/application/api/src/test/java/vn/htmp/moldprofile/api/security/MethodSecurityIntegrationTest.java` (tạo)

**Interfaces:**
- Consumes: `RoutePermissionPolicy.refresh()`, `JwtTokenService.issue(empCode, username, superadmin)`.
- Produces: port `EffectiveAuthorityResolver` thêm method `Set<String> allPermissionCodes()`. Sau filter, `SecurityContextHolder` Authentication mang effective permission codes làm `GrantedAuthority` → `@PreAuthorize("hasAuthority('x'))` hoạt động thật. SUPERADMIN mang toàn bộ permission codes.

- [ ] **Step 1: Viết failing test**

File `MethodSecurityIntegrationTest.java`:

```java
package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.RoutePermissionPolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Chứng minh @PreAuthorize được enforce THẬT (method security), độc lập với
 * DynamicAuthorizationFilter: route_permissions bị cấu hình sai (mở cho quyền yếu hơn)
 * thì annotation vẫn là sàn cứng chặn 403.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MethodSecurityIntegrationTest {

    private static final String PATH = "/master-data/documentCategory";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private RoutePermissionPolicy policy;

    @AfterEach
    void restoreRoute() {
        // Trả route master-data GET về đúng quyền master.manage (id 14 trong data.sql).
        jdbc.update("UPDATE route_permissions SET permission_id = 14 "
                + "WHERE http_method='GET' AND path_pattern='/master-data/{categoryCode}'");
        policy.refresh();
    }

    @Test
    void routeMisconfigured_annotationStillDenies403() throws Exception {
        // Mở route cho USER_READ (id 1) — HP0002 (role USER) sẽ QUA filter...
        jdbc.update("UPDATE route_permissions SET permission_id = 1 "
                + "WHERE http_method='GET' AND path_pattern='/master-data/{categoryCode}'");
        policy.refresh();
        String token = tokenService.issue("HP0002", "Normal Test", false);
        // ...nhưng @PreAuthorize("hasAuthority('master.manage')") phải chặn 403.
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void normalUserWithPermission_passesAnnotation200() throws Exception {
        String token = tokenService.issue("HPMM01", "Master Mgr", false);
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void superadmin_bypassesBothLayers200() throws Exception {
        String token = tokenService.issue("HP0001", "Admin Test", true);
        mockMvc.perform(get(PATH).servletPath(PATH)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
```

- [ ] **Step 2: Chạy test xác nhận fail đúng cách**

```powershell
mvn test -pl application/api "-Dtest=MethodSecurityIntegrationTest"
```
Expected: `routeMisconfigured_annotationStillDenies403` FAIL (hiện trả 200 vì @PreAuthorize chưa được enforce). 2 test còn lại có thể pass/fail tùy — chưa quan trọng.

- [ ] **Step 3: Thêm query + port `allPermissionCodes()`**

`CustomUserPermissionMapper.java` thêm:

```java
    /** Toàn bộ permission_code active — cấp cho SUPERADMIN làm authorities. */
    List<String> findAllActivePermissionCodes();
```

`CustomUserPermissionMapper.xml` thêm:

```xml
    <select id="findAllActivePermissionCodes" resultType="java.lang.String">
        SELECT p.permission_code FROM permissions p WHERE p.del_flag = 0
    </select>
```

`EffectiveAuthorityResolver.java` (port, security/core) thêm:

```java
    /**
     * Toàn bộ permission codes active trong hệ thống — dùng cấp authorities cho
     * SUPERADMIN (bypass RBAC cục bộ nhưng vẫn phải qua @PreAuthorize).
     */
    Set<String> allPermissionCodes();
```

`EffectiveAuthorityResolverImpl.java` (application/api) thêm — dùng chung Caffeine cache với key dành riêng (`"*"` không phải empCode hợp lệ):

```java
    private static final String ALL_CODES_KEY = "*";

    @Override
    public Set<String> allPermissionCodes() {
        return cache.get(ALL_CODES_KEY, k -> Set.copyOf(mapper.findAllActivePermissionCodes()));
    }
```

- [ ] **Step 4: `DynamicAuthorizationFilter` populate authorities**

Thêm import: `org.springframework.security.authentication.UsernamePasswordAuthenticationToken`, `org.springframework.security.core.authority.SimpleGrantedAuthority`, `java.util.stream.Collectors`.

Thay block superadmin (dòng ~76-80) bằng:

```java
        // SUPERADMIN (portal role) bypasses route lookup; still needs authorities so
        // @PreAuthorize passes -> grant every active permission code.
        boolean superadmin = (auth.getPrincipal() instanceof JwtPrincipal sp) && sp.isSuperadmin();
        if (superadmin) {
            applyAuthorities(auth, resolver.allPermissionCodes());
            chain.doFilter(req, res);
            return;
        }
```

Thay đoạn cuối sau check `effective.contains(...)` (dòng ~106-114) bằng:

```java
        Set<String> effective = resolver.resolve(empCode);
        if (!effective.contains(required.get())) {
            log.debug("User {} missing permission {} for {} {}", empCode, required.get(), method, lookupPath);
            accessDeniedHandler.handle(req, res,
                    new AccessDeniedException("Missing permission: " + required.get()));
            return;
        }

        // Nạp effective codes làm GrantedAuthority để method security (@PreAuthorize)
        // hoạt động như lớp sàn cứng thứ 2 (defense in depth với route_permissions).
        applyAuthorities(auth, effective);
        chain.doFilter(req, res);
    }

    private void applyAuthorities(Authentication auth, Set<String> codes) {
        var granted = codes.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());
        var enriched = new UsernamePasswordAuthenticationToken(
                auth.getPrincipal(), auth.getCredentials(), granted);
        SecurityContextHolder.getContext().setAuthentication(enriched);
    }
```

- [ ] **Step 5: Bật `@EnableMethodSecurity` + sửa comment**

`SecurityModuleAutoConfiguration.java` — thêm annotation lớp + import `org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity`:

```java
@EnableMethodSecurity
```

`JwtAuthenticationFilter.java` — sửa comment (không đổi logic):

```java
                // Authorities intentionally empty here; DynamicAuthorizationFilter resolves
                // effective authorities per-request and re-sets the Authentication so
                // method security (@PreAuthorize) sees real GrantedAuthorities.
```

- [ ] **Step 6: Chạy FULL test suite api**

```powershell
mvn test -pl application/api
```
Expected: BUILD SUCCESS. Nếu có test 403 bất ngờ → nghĩa là controller có `@PreAuthorize` lệch với quyền route/user seed — sửa data.sql hoặc annotation cho khớp (báo lại phát hiện trong summary).

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(security): bật method security thật - @EnableMethodSecurity + filter nạp effective authorities, superadmin nhận toàn bộ codes"
```

---

### Task 3: Map `permissions.category` vào entity/mapper (sửa tay có chủ ý)

**Files:**
- Modify: `mold-profile-be/entity/src/main/java/vn/htmp/moldprofile/entity/generator/Permission.java`
- Modify: `mold-profile-be/persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/generator/PermissionMapper.xml`
- Modify: `mold-profile-be/application/api/src/test/resources/data.sql` (3 câu INSERT permissions)
- Test: `mold-profile-be/application/api/src/test/java/vn/htmp/moldprofile/api/persistence/PermissionCategoryMappingIntegrationTest.java` (tạo)

**Interfaces:**
- Produces: `Permission.getCategory()` (String, nullable) + `Permission.Column.category`; `PermissionMapper.selectByExample` trả về category. Task 5 (catalog) phụ thuộc.

> Đây là ngoại lệ "sửa tay generated" có chủ ý (DATABASE.md đã sanction). Chỉ map ĐỌC (BaseResultMap + Base_Column_List + entity field + Column enum) — KHÔNG thêm category vào các câu insert/update generated vì API không bao giờ ghi bảng `permissions`. Lần regenerate sau (nếu có) sẽ tự sinh đủ: nhớ xóa `PermissionMapper.xml` trước khi generate (rule CLAUDE.md).

- [ ] **Step 1: Viết failing test**

File `PermissionCategoryMappingIntegrationTest.java`:

```java
package vn.htmp.moldprofile.api.persistence;

import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class PermissionCategoryMappingIntegrationTest {

    @Autowired private PermissionMapper permissionMapper;

    @Test
    void selectReturnsCategory() {
        Permission p = permissionMapper.selectByPrimaryKey(3L); // permission.manage
        assertThat(p.getCategory()).isEqualTo("Hệ thống");
        Permission mold = permissionMapper.selectByPrimaryKey(4L); // mold.view
        assertThat(mold.getCategory()).isEqualTo("Quản lý khuôn");
    }
}
```

- [ ] **Step 2: Chạy xác nhận fail compile** (`getCategory()` chưa tồn tại)

```powershell
mvn test -pl application/api "-Dtest=PermissionCategoryMappingIntegrationTest"
```
Expected: COMPILATION ERROR `cannot find symbol getCategory`.

- [ ] **Step 3: Sửa entity + XML**

`Permission.java`: thêm field sau `permissionName`:

```java
    private String category;
```

Và trong enum `Column`, thêm sau dòng `permissionName(...)`:

```java
        category("category", "category", "VARCHAR", false),
```

`PermissionMapper.xml`: trong `BaseResultMap` thêm sau result `permission_name`:

```xml
    <result column="category" jdbcType="VARCHAR" property="category" />
```

Trong `Base_Column_List` thêm `category` sau `permission_name`:

```xml
    permission_id, permission_code, permission_name, category, created_by, created_at, updated_by, 
    updated_at, del_flag
```

- [ ] **Step 4: Cập nhật `data.sql` — thêm cột category cho 5 câu INSERT permissions**

```sql
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (1, 'USER_READ', 'Read users', 'Hệ thống', 'system', 'system'),
       (2, 'USER_WRITE', 'Write users', 'Hệ thống', 'system', 'system'),
       (3, 'permission.manage', 'Cấu hình quyền người dùng', 'Hệ thống', 'system', 'system');
```

Tương tự cho các INSERT còn lại: `mold.*` → `'Quản lý khuôn'`; `document.*` (id 8-11) → `'Tài liệu'`; `mold.document.*` (id 12-13) → `'Tài liệu theo khuôn'`; `master.manage` (id 14) → `'Hệ thống'`.

- [ ] **Step 5: Chạy test pass + full suite**

```powershell
mvn test -pl application/api
```
Expected: BUILD SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(rbac): map permissions.category vao entity/mapper (doc-only) + seed category test"
```

---

### Task 4: Chuyển cache `effectiveAuthorities` sang Spring Cache

**Files:**
- Create: `mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/constants/CacheNames.java`
- Create: `mold-profile-be/application/api/src/main/java/vn/htmp/moldprofile/api/config/CacheConfig.java`
- Modify: `mold-profile-be/application/api/pom.xml` (thêm `spring-boot-starter-cache`)
- Modify: `mold-profile-be/application/api/src/main/java/vn/htmp/moldprofile/api/security/adapter/EffectiveAuthorityResolverImpl.java`
- Test: `mold-profile-be/application/api/src/test/java/vn/htmp/moldprofile/api/security/EffectiveAuthorityCacheIntegrationTest.java` (tạo)

**Interfaces:**
- Consumes: properties sẵn có `app.security.effective-authority.cache-ttl|cache-max-size`.
- Produces: cache Spring tên `CacheNames.EFFECTIVE_AUTHORITIES` = `"effectiveAuthorities"`, key = empCode, value = `Set<String>`. Task 9 evict qua `CacheManager.getCache(CacheNames.EFFECTIVE_AUTHORITIES).evict(empCode)`. Port `EffectiveAuthorityResolver` giữ nguyên signature (impl đổi ruột).

- [ ] **Step 1: Viết failing test**

File `EffectiveAuthorityCacheIntegrationTest.java`:

```java
package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.framework.constants.CacheNames;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EffectiveAuthorityCacheIntegrationTest {

    @Autowired private EffectiveAuthorityResolver resolver;
    @Autowired private CacheManager cacheManager;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

    @Test
    void resolveCachesUnderSpringCache_andEvictTakesEffectImmediately() {
        resolver.invalidateAll();
        assertThat(resolver.resolve("HP0002")).doesNotContain("mold.view");
        // Cache Spring phải có entry
        assertThat(cacheManager.getCache(CacheNames.EFFECTIVE_AUTHORITIES).get("HP0002")).isNotNull();

        // Grant thẳng DB — resolve vẫn trả bản cache (chưa evict)
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) "
                + "VALUES ('HP0002', 4, 'GRANT', 'test', 'test')");
        assertThat(resolver.resolve("HP0002")).doesNotContain("mold.view");

        // Evict → thấy ngay, không chờ TTL
        resolver.invalidate("HP0002");
        assertThat(resolver.resolve("HP0002")).contains("mold.view");
    }
}
```

- [ ] **Step 2: Chạy xác nhận fail compile** (`CacheNames` chưa tồn tại)

```powershell
mvn test -pl application/api "-Dtest=EffectiveAuthorityCacheIntegrationTest"
```

- [ ] **Step 3: Thêm dep + constant + CacheConfig**

`application/api/pom.xml` thêm dependency:

```xml
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-cache</artifactId>
        </dependency>
```

`framework/.../constants/CacheNames.java`:

```java
package vn.htmp.moldprofile.framework.constants;

/** Tên cache Spring dùng chung giữa các module (business evict, api @Cacheable). */
public final class CacheNames {
    public static final String EFFECTIVE_AUTHORITIES = "effectiveAuthorities";
    private CacheNames() {}
}
```

`application/api/.../config/CacheConfig.java`:

```java
package vn.htmp.moldprofile.api.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import vn.htmp.moldprofile.framework.constants.CacheNames;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Spring Cache (Caffeine) cho effectiveAuthorities: TTL là lưới an toàn,
 * evict chủ động khi đổi quyền để hiệu lực tức thì. Caffeine cục bộ từng
 * instance — deploy 1 instance (Compose) đúng; multi-instance cần Redis (ngoài scope).
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            @Value("${app.security.effective-authority.cache-ttl:30s}") Duration ttl,
            @Value("${app.security.effective-authority.cache-max-size:10000}") long maxSize) {
        CaffeineCacheManager manager = new CaffeineCacheManager(CacheNames.EFFECTIVE_AUTHORITIES);
        manager.setCaffeine(Caffeine.newBuilder().expireAfterWrite(ttl).maximumSize(maxSize));
        return manager;
    }
}
```

- [ ] **Step 4: Refactor `EffectiveAuthorityResolverImpl` — bỏ Caffeine thủ công**

Thay TOÀN BỘ nội dung class bằng:

```java
package vn.htmp.moldprofile.api.security.adapter;

import vn.htmp.moldprofile.framework.constants.CacheNames;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import lombok.AllArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Effective = (role_perms ∪ direct_grants) − direct_denies, cache qua Spring Cache
 * (CacheConfig): TTL an toàn + evict chủ động từ business khi đổi quyền.
 * Key "*" (không phải empCode hợp lệ) chứa toàn bộ codes cho SUPERADMIN.
 */
@Component
@AllArgsConstructor
public class EffectiveAuthorityResolverImpl implements EffectiveAuthorityResolver {

    private static final String ALL_CODES_KEY = "*";

    private final CustomUserPermissionMapper mapper;

    @Override
    @Cacheable(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "#empCode")
    public Set<String> resolve(String empCode) {
        return Set.copyOf(mapper.findEffectivePermissions(empCode));
    }

    @Override
    @Cacheable(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "'" + ALL_CODES_KEY + "'")
    public Set<String> allPermissionCodes() {
        return Set.copyOf(mapper.findAllActivePermissionCodes());
    }

    @Override
    @CacheEvict(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, key = "#empCode")
    public void invalidate(String empCode) {
        // Spring Cache evict qua annotation.
    }

    @Override
    @CacheEvict(cacheNames = CacheNames.EFFECTIVE_AUTHORITIES, allEntries = true)
    public void invalidateAll() {
        // Spring Cache evict qua annotation.
    }
}
```

> ⚠️ Lưu ý proxy: `DynamicAuthorizationFilter` gọi resolver qua bean được inject → annotation hoạt động. KHÔNG gọi `resolve()` từ method khác trong cùng class.

- [ ] **Step 5: Chạy test pass + full suite** (`mvn test -pl application/api`) — các test cũ dùng `resolver.invalidateAll()` phải vẫn xanh.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "refactor(security): effectiveAuthorities sang Spring Cache (Caffeine manager + evict chu dong)"
```

---

### Task 5: Migration routes mới + `GET /admin/permissions` (catalog theo category)

**Files:**
- Create: `mold-profile-be/mybatis-schema-migration/.../scripts/20260702100000_rbac_permission_config_routes.sql`
- Modify: `mold-profile-be/application/api/src/main/resources/endpoint.yml`
- Create: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/admin/permission/response/PermissionCatalogResponse.java`
- Create: `mold-profile-be/business/business-interface/src/main/java/vn/htmp/moldprofile/business/service/admin/PermissionCatalogService.java`
- Create: `mold-profile-be/business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/admin/PermissionCatalogServiceImpl.java`
- Create: `mold-profile-be/application/api/src/main/java/vn/htmp/moldprofile/api/controller/admin/PermissionCatalogController.java`
- Modify: `mold-profile-be/application/api/src/test/resources/data.sql` (thêm route rows)
- Test: `.../api/controller/admin/PermissionCatalogControllerIntegrationTest.java` (tạo)

**Interfaces:**
- Consumes: `Permission` entity có `category` (Task 3), permission id 3 = `permission.manage` (Task 1).
- Produces: `GET /admin/permissions` → `{ "data": [{ "category": "...", "permissions": [{ "code": "...", "name": "..." }] }] }`, sort category ASC rồi permissionId ASC; category null → `"Khác"`. Service: `List<PermissionCatalogService.CategoryGroup> catalog()`. FE Task 10 tiêu thụ.

- [ ] **Step 1: Migration seed toàn bộ route mới của feature (1 file cho cả 4 slice)**

File `20260702100000_rbac_permission_config_routes.sql`:

```sql
-- // rbac_permission_config_routes
-- Seed route_permissions cho toàn bộ endpoint mới của màn Cấu hình quyền §3.7
-- (servletPath, KHÔNG /api/v1) — tất cả gate permission.manage.
-- Kèm backfill category cho 2 code legacy để catalog không có nhóm null.

UPDATE permissions SET category = 'Hệ thống'
 WHERE permission_code IN ('USER_READ', 'USER_WRITE') AND category IS NULL;

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/admin/permissions',              'permission.manage'),
    ('POST',   '/admin/permissions/state',        'permission.manage'),
    ('POST',   '/admin/permissions/bulk-toggle',  'permission.manage'),
    ('GET',    '/admin/employees',                'permission.manage'),
    ('GET',    '/admin/permission-groups',        'permission.manage'),
    ('POST',   '/admin/permission-groups',        'permission.manage'),
    ('DELETE', '/admin/permission-groups/{groupId}', 'permission.manage')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp
                   WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern IN (
    '/admin/permissions', '/admin/permissions/state', '/admin/permissions/bulk-toggle',
    '/admin/employees', '/admin/permission-groups', '/admin/permission-groups/{groupId}');
```

- [ ] **Step 2: `endpoint.yml` — thêm dưới `admin:` (cùng cấp `route_permission`/`user_permission`)**

```yaml
    permission:
      catalog:     /admin/permissions
      state:       /admin/permissions/state
      bulk_toggle: /admin/permissions/bulk-toggle
    employee:
      directory: /admin/employees
    permission_group:
      list:   /admin/permission-groups
      create: /admin/permission-groups
      delete: /admin/permission-groups/{groupId}
```

- [ ] **Step 3: `data.sql` — thêm route rows test (cuối file)**

```sql
-- route_permissions cho màn Cấu hình quyền §3.7 (permission.manage = id 3)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/admin/permissions',                 3, 'system', 'system'),
    ('POST',   '/admin/permissions/state',           3, 'system', 'system'),
    ('POST',   '/admin/permissions/bulk-toggle',     3, 'system', 'system'),
    ('GET',    '/admin/employees',                   3, 'system', 'system'),
    ('GET',    '/admin/permission-groups',           3, 'system', 'system'),
    ('POST',   '/admin/permission-groups',           3, 'system', 'system'),
    ('DELETE', '/admin/permission-groups/{groupId}', 3, 'system', 'system');
```

- [ ] **Step 4: Viết failing test**

File `PermissionCatalogControllerIntegrationTest.java`:

```java
package vn.htmp.moldprofile.api.controller.admin;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermissionCatalogControllerIntegrationTest {

    private static final String PATH = "/admin/permissions";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;

    @Test
    void adminGetsCatalogGroupedByCategory() throws Exception {
        String token = tokenService.issue("HP0001", "Admin Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.category=='Hệ thống')].permissions[*].code",
                        org.hamcrest.Matchers.hasItem("permission.manage")))
                .andExpect(jsonPath("$.data[?(@.category=='Quản lý khuôn')].permissions[*].code",
                        org.hamcrest.Matchers.hasItem("mold.view")));
    }

    @Test
    void normalUserGets403() throws Exception {
        String token = tokenService.issue("HP0002", "Normal Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
```

Run: `mvn test -pl application/api "-Dtest=PermissionCatalogControllerIntegrationTest"` → Expected: FAIL (404/compile).

- [ ] **Step 5: Service interface + impl**

`PermissionCatalogService.java` (business-interface):

```java
package vn.htmp.moldprofile.business.service.admin;

import java.util.List;

public interface PermissionCatalogService {

    List<CategoryGroup> catalog();

    final class CategoryGroup {
        public final String category;
        public final List<Item> permissions;
        public CategoryGroup(String category, List<Item> permissions) {
            this.category = category;
            this.permissions = permissions;
        }
    }

    final class Item {
        public final String code;
        public final String name;
        public Item(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
```

`PermissionCatalogServiceImpl.java` (business-implementation, package `service.impl.admin`):

```java
package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.service.admin.PermissionCatalogService;
import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.entity.generator.PermissionCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
public class PermissionCatalogServiceImpl implements PermissionCatalogService {

    private static final String UNCATEGORIZED = "Khác";

    private final PermissionMapper permissionMapper;

    @Override
    public List<CategoryGroup> catalog() {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        c.setOrderByClause(Permission.Column.category.asc() + ", " + Permission.Column.permissionId.asc());
        List<Permission> all = permissionMapper.selectByExample(c);

        Map<String, List<Item>> grouped = new LinkedHashMap<>();
        for (Permission p : all) {
            String cat = p.getCategory() == null ? UNCATEGORIZED : p.getCategory();
            grouped.computeIfAbsent(cat, k -> new ArrayList<>())
                    .add(new Item(p.getPermissionCode(), p.getPermissionName()));
        }
        return grouped.entrySet().stream()
                .map(e -> new CategoryGroup(e.getKey(), List.copyOf(e.getValue())))
                .toList();
    }
}
```

- [ ] **Step 6: Response DTO + Controller**

`PermissionCatalogResponse.java` (dto/admin/permission/response):

```java
package vn.htmp.moldprofile.dto.admin.permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import vn.htmp.moldprofile.business.service.admin.PermissionCatalogService.CategoryGroup;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class PermissionCatalogResponse extends RESPONSE {

    @JsonProperty("data")
    private List<CategoryData> data;

    public static PermissionCatalogResponse of(List<CategoryGroup> groups) {
        PermissionCatalogResponse res = new PermissionCatalogResponse();
        res.data = groups.stream().map(g -> {
            CategoryData c = new CategoryData();
            c.category = g.category;
            c.permissions = g.permissions.stream().map(i -> {
                PermissionData p = new PermissionData();
                p.code = i.code;
                p.name = i.name;
                return p;
            }).toList();
            return c;
        }).toList();
        return res;
    }

    @Data
    public static class CategoryData {
        private String category;
        private List<PermissionData> permissions;
    }

    @Data
    public static class PermissionData {
        private String code;
        private String name;
    }
}
```

> ⚠️ Nếu module `dto` KHÔNG phụ thuộc `business-interface` (kiểm tra `dto/pom.xml` trước): factory `of(...)` không import được `CategoryGroup` — khi đó chuyển tham số factory thành list DTO thô và map ở controller. Đối chiếu cách `UserPermissionViewResponse.of(...)` đang nhận từng field rời — làm tương tự nếu cần.

`PermissionCatalogController.java`:

```java
package vn.htmp.moldprofile.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.PermissionCatalogService;
import vn.htmp.moldprofile.dto.admin.permission.response.PermissionCatalogResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "PermissionCatalogController", description = "Catalog quyền group theo category (§3.7)")
@RestController
@AllArgsConstructor
public class PermissionCatalogController extends AbstractBaseController {

    private final PermissionCatalogService service;

    @Operation(summary = "Danh sách quyền active group theo category")
    @PreAuthorize("hasAuthority('permission.manage')")
    @GetMapping(value = "${endpoint.admin.permission.catalog}")
    public ResponseEntity<PermissionCatalogResponse> catalog() {
        return ResponseEntity.ok(PermissionCatalogResponse.of(service.catalog()));
    }
}
```

- [ ] **Step 7: Chạy test pass + full suite** (`mvn test -pl application/api`).

- [ ] **Step 8: Commit**

```bash
git add -A && git commit -m "feat(rbac): GET /admin/permissions catalog theo category + migration seed routes 3.7"
```

---

### Task 6: Port `HrDirectoryPort` + `GET /admin/employees` (danh bạ NV)

**Files:**
- Create: `mold-profile-be/business/business-interface/src/main/java/vn/htmp/moldprofile/business/port/HrEmployeeInfo.java`
- Create: `mold-profile-be/business/business-interface/src/main/java/vn/htmp/moldprofile/business/port/HrDirectoryPort.java`
- Create: `mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/constants/HrStatus.java`
- Create: `mold-profile-be/application/api/src/main/java/vn/htmp/moldprofile/api/security/adapter/HrDirectoryPortAdapter.java`
- Create: `mold-profile-be/business/business-interface/.../service/admin/EmployeeDirectoryService.java`
- Create: `mold-profile-be/business/business-implementation/.../service/impl/admin/EmployeeDirectoryServiceImpl.java`
- Create: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/admin/employee/response/EmployeeDirectoryResponse.java`
- Create: `mold-profile-be/application/api/.../controller/admin/EmployeeDirectoryController.java`
- Create test helper: `mold-profile-be/application/api/src/test/java/vn/htmp/moldprofile/api/testsupport/TestHrDirectoryConfig.java`
- Test: `.../api/controller/admin/EmployeeDirectoryControllerIntegrationTest.java` (tạo)

**Interfaces:**
- Consumes: `HrDirectoryCache.all()/findByMaNV()` (security/core), `HrEmployee` record (maNV, hoVaTen, email, boPhan, phongBan, chucDanh, trangThai).
- Produces:
  - `HrEmployeeInfo(String maNV, String hoVaTen, String email, String boPhan, String phongBan, String chucDanh, String trangThai)` — record ở business-interface (business KHÔNG import security).
  - `HrDirectoryPort { List<HrEmployeeInfo> findAll(); Optional<HrEmployeeInfo> findByMaNV(String maNV); }` — Task 9 dùng cho provision-on-assign.
  - `GET /admin/employees` → `{ "data": [{ "phongBan": "...", "boPhans": [{ "boPhan": "...", "employees": [{ "maNV", "hoVaTen", "chucDanh" }] }] }] }` — đã lọc NV nghỉ, sort phongBan/boPhan/hoVaTen ASC, nhóm null → `"Khác"`.
  - `HrStatus.RESIGNED = "Đã nghỉ việc"` (framework/constants).
  - `TestHrDirectoryConfig` — bean `HrDirectoryClient` @Primary với 4 NV mẫu (Task 9 tái dùng).

- [ ] **Step 1: Port + constant + adapter**

`HrEmployeeInfo.java`:

```java
package vn.htmp.moldprofile.business.port;

/** Bản chiếu HR employee cho business layer (decoupled với security/core HrEmployee). */
public record HrEmployeeInfo(
        String maNV, String hoVaTen, String email,
        String boPhan, String phongBan, String chucDanh, String trangThai) {}
```

`HrDirectoryPort.java`:

```java
package vn.htmp.moldprofile.business.port;

import java.util.List;
import java.util.Optional;

/** Port đọc danh bạ HR — adapter ở application/api bọc HrDirectoryCache (security/core). */
public interface HrDirectoryPort {
    List<HrEmployeeInfo> findAll();
    Optional<HrEmployeeInfo> findByMaNV(String maNV);
}
```

`HrStatus.java`:

```java
package vn.htmp.moldprofile.framework.constants;

/** Giá trị TrangThai từ HR API (hiện chỉ có 2: "Bình thường" / "Đã nghỉ việc"). */
public final class HrStatus {
    public static final String RESIGNED = "Đã nghỉ việc";
    private HrStatus() {}
}
```

`HrDirectoryPortAdapter.java` (application/api, package `api.security.adapter`):

```java
package vn.htmp.moldprofile.api.security.adapter;

import vn.htmp.moldprofile.business.port.HrDirectoryPort;
import vn.htmp.moldprofile.business.port.HrEmployeeInfo;
import vn.htmp.moldprofile.security.config.HrDirectoryCache;
import vn.htmp.moldprofile.security.port.HrEmployee;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@AllArgsConstructor
public class HrDirectoryPortAdapter implements HrDirectoryPort {

    private final HrDirectoryCache hrDirectoryCache;

    @Override
    public List<HrEmployeeInfo> findAll() {
        return hrDirectoryCache.all().stream().map(HrDirectoryPortAdapter::toInfo).toList();
    }

    @Override
    public Optional<HrEmployeeInfo> findByMaNV(String maNV) {
        return hrDirectoryCache.findByMaNV(maNV).map(HrDirectoryPortAdapter::toInfo);
    }

    private static HrEmployeeInfo toInfo(HrEmployee e) {
        return new HrEmployeeInfo(e.maNV(), e.hoVaTen(), e.email(),
                e.boPhan(), e.phongBan(), e.chucDanh(), e.trangThai());
    }
}
```

> Kiểm tra package thật của `HrDirectoryCache`/`HrEmployee` bằng grep trước khi import (báo cáo rà nói `security/core/config` và `security/core/port`).

- [ ] **Step 2: Test helper stub HR**

`TestHrDirectoryConfig.java`:

```java
package vn.htmp.moldprofile.api.testsupport;

import vn.htmp.moldprofile.security.port.HrDirectoryClient;
import vn.htmp.moldprofile.security.port.HrEmployee;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.List;

/** Stub HR có dữ liệu (StubHrDirectoryClient mặc định trả rỗng). Import vào test cần danh bạ. */
@TestConfiguration
public class TestHrDirectoryConfig {

    @Bean
    @Primary
    public HrDirectoryClient testHrDirectoryClient() {
        return () -> List.of(
                new HrEmployee("HP0001", "Admin Test", "admin@htmp.vn", "IT SW", "IT", "Trưởng nhóm", "Bình thường"),
                new HrEmployee("HP0002", "Normal Test", "normal@htmp.vn", "IT SW", "IT", "Nhân viên", "Bình thường"),
                new HrEmployee("HR9001", "Chưa Provision", "new@htmp.vn", "Ép nhựa", "Sản xuất", "Nhân viên", "Bình thường"),
                new HrEmployee("HR9002", "Đã Nghỉ", "off@htmp.vn", "Ép nhựa", "Sản xuất", "Nhân viên", "Đã nghỉ việc"));
    }
}
```

- [ ] **Step 3: Viết failing test**

`EmployeeDirectoryControllerIntegrationTest.java`:

```java
package vn.htmp.moldprofile.api.controller.admin;

import vn.htmp.moldprofile.api.testsupport.TestHrDirectoryConfig;
import vn.htmp.moldprofile.security.config.HrDirectoryCache;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestHrDirectoryConfig.class)
class EmployeeDirectoryControllerIntegrationTest {

    private static final String PATH = "/admin/employees";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private HrDirectoryCache hrDirectoryCache;

    @BeforeEach
    void reloadHr() {
        hrDirectoryCache.reload(); // nạp stub data (deterministic dù context được cache)
    }

    @Test
    void adminGetsTreeGroupedByPhongBanBoPhan_resignedExcluded() throws Exception {
        String token = tokenService.issue("HP0001", "Admin Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.phongBan=='IT')].boPhans[0].employees.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.phongBan=='Sản xuất')].boPhans[0].employees[*].maNV",
                        org.hamcrest.Matchers.hasItem("HR9001")))
                // NV đã nghỉ không xuất hiện
                .andExpect(jsonPath("$.data[*].boPhans[*].employees[?(@.maNV=='HR9002')]").doesNotExist());
    }

    @Test
    void normalUserGets403() throws Exception {
        String token = tokenService.issue("HP0002", "Normal Test", false);
        mockMvc.perform(get(PATH).servletPath(PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
```

Run xác nhận fail: `mvn test -pl application/api "-Dtest=EmployeeDirectoryControllerIntegrationTest"`.

- [ ] **Step 4: Service + DTO + Controller**

`EmployeeDirectoryService.java` (business-interface):

```java
package vn.htmp.moldprofile.business.service.admin;

import java.util.List;

public interface EmployeeDirectoryService {

    List<PhongBanGroup> directory();

    record PhongBanGroup(String phongBan, List<BoPhanGroup> boPhans) {}
    record BoPhanGroup(String boPhan, List<EmployeeItem> employees) {}
    record EmployeeItem(String maNV, String hoVaTen, String chucDanh) {}
}
```

`EmployeeDirectoryServiceImpl.java`:

```java
package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.port.HrDirectoryPort;
import vn.htmp.moldprofile.business.port.HrEmployeeInfo;
import vn.htmp.moldprofile.business.service.admin.EmployeeDirectoryService;
import vn.htmp.moldprofile.framework.constants.HrStatus;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@AllArgsConstructor
public class EmployeeDirectoryServiceImpl implements EmployeeDirectoryService {

    private static final String UNGROUPED = "Khác";

    // ObjectProvider vì adapter HrDirectoryPort chỉ tồn tại ở application/api —
    // batch context (scan chung package) không có bean này, inject thẳng làm batch fail start.
    private final ObjectProvider<HrDirectoryPort> hrDirectoryPort;

    @Override
    public List<PhongBanGroup> directory() {
        // Blacklist "Đã nghỉ việc" (thay vì whitelist) để status HR mới sau này vẫn hiện.
        List<HrEmployeeInfo> active = hrDirectoryPort.getObject().findAll().stream()
                .filter(e -> !HrStatus.RESIGNED.equals(e.trangThai()))
                .toList();

        Map<String, Map<String, List<HrEmployeeInfo>>> tree = new TreeMap<>();
        for (HrEmployeeInfo e : active) {
            String pb = e.phongBan() == null || e.phongBan().isBlank() ? UNGROUPED : e.phongBan();
            String bp = e.boPhan() == null || e.boPhan().isBlank() ? UNGROUPED : e.boPhan();
            tree.computeIfAbsent(pb, k -> new TreeMap<>())
                .computeIfAbsent(bp, k -> new java.util.ArrayList<>())
                .add(e);
        }
        return tree.entrySet().stream()
                .map(pb -> new PhongBanGroup(pb.getKey(), pb.getValue().entrySet().stream()
                        .map(bp -> new BoPhanGroup(bp.getKey(), bp.getValue().stream()
                                .sorted(Comparator.comparing(HrEmployeeInfo::hoVaTen,
                                        Comparator.nullsLast(Comparator.naturalOrder())))
                                .map(e -> new EmployeeItem(e.maNV(), e.hoVaTen(), e.chucDanh()))
                                .toList()))
                        .toList()))
                .toList();
    }
}
```

`EmployeeDirectoryResponse.java` (dto/admin/employee/response) — cùng pattern `PermissionCatalogResponse`: `@JsonProperty("data") List<PhongBanData>` với nested `PhongBanData{ String phongBan; List<BoPhanData> boPhans; }`, `BoPhanData{ String boPhan; List<EmployeeData> employees; }`, `EmployeeData{ String maNV; String hoVaTen; String chucDanh; }`; factory `of(List<PhongBanGroup>)` map từng record sang data class (nếu dto không phụ thuộc business-interface thì controller tự map — xem note Task 5 Step 6).

`EmployeeDirectoryController.java`:

```java
package vn.htmp.moldprofile.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.EmployeeDirectoryService;
import vn.htmp.moldprofile.dto.admin.employee.response.EmployeeDirectoryResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "EmployeeDirectoryController", description = "Danh bạ NV từ HR cho màn Cấu hình quyền (§3.7)")
@RestController
@AllArgsConstructor
public class EmployeeDirectoryController extends AbstractBaseController {

    private final EmployeeDirectoryService service;

    @Operation(summary = "Cây danh bạ PhongBan → BoPhan → NV (đã lọc NV nghỉ việc)")
    @PreAuthorize("hasAuthority('permission.manage')")
    @GetMapping(value = "${endpoint.admin.employee.directory}")
    public ResponseEntity<EmployeeDirectoryResponse> directory() {
        return ResponseEntity.ok(EmployeeDirectoryResponse.of(service.directory()));
    }
}
```

- [ ] **Step 5: Chạy test pass + full suite + batch context**

```powershell
mvn test -pl application/api
mvn test -pl application/batch
```
Expected: cả 2 BUILD SUCCESS (batch load được context dù không có `HrDirectoryPort` bean — nhờ `ObjectProvider`).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(rbac): GET /admin/employees - danh ba HR PhongBan->BoPhan->NV, loc NV nghi viec (port HrDirectoryPort)"
```

---

### Task 7: FE — feature `permissions`: API module + panel trái danh bạ

**Files:**
- Create: `mold-profile-fe/src/features/permissions/api/permissionAdminApi.ts`
- Create: `mold-profile-fe/src/features/permissions/model/useEmployeeDirectory.ts`
- Create: `mold-profile-fe/src/features/permissions/ui/EmployeeDirectoryTree.vue`
- Modify: `mold-profile-fe/src/pages/PermissionsPage.vue`

**Interfaces:**
- Consumes: BE `GET /admin/employees` (Task 6), `useAuthSession().hasPermission('permission.manage')`, `httpClient`, `createLogger`.
- Produces: types `EmployeeItem{maNV,hoVaTen,chucDanh}`, `BoPhanGroup{boPhan,employees}`, `PhongBanGroup{phongBan,boPhans}`; component `EmployeeDirectoryTree` props `directory: PhongBanGroup[]`, `modelValue: string[]` (empCodes đã chọn), emit `update:modelValue`. Task 10/13 gắn thêm panel phải + nhóm nhanh vào page này.

- [ ] **Step 1: API module** — `permissionAdminApi.ts`:

```ts
import { httpClient } from '@/shared/api/httpClient'

export interface EmployeeItem {
  maNV: string
  hoVaTen: string
  chucDanh: string | null
}
export interface BoPhanGroup {
  boPhan: string
  employees: EmployeeItem[]
}
export interface PhongBanGroup {
  phongBan: string
  boPhans: BoPhanGroup[]
}
interface EmployeeDirectoryResponse { data: PhongBanGroup[] }

export async function fetchEmployeeDirectory(): Promise<PhongBanGroup[]> {
  const res = await httpClient.get<EmployeeDirectoryResponse>('/admin/employees')
  return res.data.data
}

export interface PermissionItem { code: string; name: string }
export interface PermissionCategory { category: string; permissions: PermissionItem[] }
interface PermissionCatalogResponse { data: PermissionCategory[] }

export async function fetchPermissionCatalog(): Promise<PermissionCategory[]> {
  const res = await httpClient.get<PermissionCatalogResponse>('/admin/permissions')
  return res.data.data
}
```

(Types/hàm state, bulk-toggle, groups thêm ở Task 10/13 — cùng file.)

- [ ] **Step 2: Composable** — `useEmployeeDirectory.ts`:

```ts
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchEmployeeDirectory } from '../api/permissionAdminApi'

export function useEmployeeDirectory() {
  const query = useQuery({
    queryKey: ['admin-employee-directory'] as const,
    queryFn: fetchEmployeeDirectory,
    staleTime: 5 * 60_000, // danh bạ HR đổi chậm (BE cache 30')
  })
  const directory = computed(() => query.data.value ?? [])
  return { directory, isLoading: query.isLoading, isError: query.isError }
}
```

- [ ] **Step 3: Component cây** — `EmployeeDirectoryTree.vue`:

```vue
<script setup lang="ts">
import { computed, ref } from 'vue'
import type { PhongBanGroup } from '../api/permissionAdminApi'

const props = defineProps<{
  directory: PhongBanGroup[]
  modelValue: string[]
}>()
const emit = defineEmits<{ 'update:modelValue': [value: string[]] }>()

const search = ref('')
const openPhongBan = ref<Set<string>>(new Set())

const selected = computed(() => new Set(props.modelValue))

// Lọc cây theo tên/mã NV; phòng ban rỗng sau lọc thì ẩn.
const filtered = computed<PhongBanGroup[]>(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return props.directory
  return props.directory
    .map((pb) => ({
      ...pb,
      boPhans: pb.boPhans
        .map((bp) => ({
          ...bp,
          employees: bp.employees.filter(
            (e) => e.hoVaTen.toLowerCase().includes(q) || e.maNV.toLowerCase().includes(q),
          ),
        }))
        .filter((bp) => bp.employees.length > 0),
    }))
    .filter((pb) => pb.boPhans.length > 0)
})

function toggle(maNV: string) {
  const next = new Set(selected.value)
  if (next.has(maNV)) next.delete(maNV)
  else next.add(maNV)
  emit('update:modelValue', [...next])
}

function toggleGroup(maNVs: string[]) {
  const next = new Set(selected.value)
  const allSelected = maNVs.every((m) => next.has(m))
  maNVs.forEach((m) => (allSelected ? next.delete(m) : next.add(m)))
  emit('update:modelValue', [...next])
}

function togglePhongBan(pb: PhongBanGroup) {
  toggleGroup(pb.boPhans.flatMap((bp) => bp.employees.map((e) => e.maNV)))
}

function toggleOpen(phongBan: string) {
  const next = new Set(openPhongBan.value)
  if (next.has(phongBan)) next.delete(phongBan)
  else next.add(phongBan)
  openPhongBan.value = next
}
</script>

<template>
  <div class="flex h-full flex-col gap-2">
    <UInput v-model="search" placeholder="Tìm theo tên / mã NV" icon="i-lucide-search"
            aria-label="Tìm nhân viên" />
    <div class="flex-1 overflow-y-auto rounded-lg border border-line">
      <div v-for="pb in filtered" :key="pb.phongBan" class="border-b border-line last:border-b-0">
        <div class="flex items-center gap-2 bg-surface px-3 py-2">
          <UButton :icon="openPhongBan.has(pb.phongBan) || search ? 'i-lucide-chevron-down' : 'i-lucide-chevron-right'"
                   variant="ghost" size="xs" :aria-label="`Mở ${pb.phongBan}`"
                   @click="toggleOpen(pb.phongBan)" />
          <button class="flex-1 text-left text-sm font-semibold text-ink"
                  @click="togglePhongBan(pb)">{{ pb.phongBan }}</button>
        </div>
        <template v-if="openPhongBan.has(pb.phongBan) || search">
          <div v-for="bp in pb.boPhans" :key="bp.boPhan" class="pl-6">
            <button class="w-full px-3 py-1 text-left text-xs font-medium text-muted"
                    @click="toggleGroup(bp.employees.map((e) => e.maNV))">{{ bp.boPhan }}</button>
            <label v-for="e in bp.employees" :key="e.maNV"
                   class="flex cursor-pointer items-center gap-2 px-3 py-1 text-sm hover:bg-surface">
              <input type="checkbox" :checked="selected.has(e.maNV)" class="accent-primary"
                     :aria-label="`Chọn ${e.hoVaTen}`" @change="toggle(e.maNV)" />
              <span class="text-ink">{{ e.hoVaTen }}</span>
              <span class="text-xs text-muted">{{ e.maNV }}</span>
            </label>
          </div>
        </template>
      </div>
      <p v-if="filtered.length === 0" class="p-4 text-center text-sm text-muted">Không có nhân viên phù hợp</p>
    </div>
    <p class="text-sm font-medium text-ink">{{ modelValue.length }} NV đã chọn</p>
  </div>
</template>
```

- [ ] **Step 4: `PermissionsPage.vue` — layout 2 panel + gate quyền** (thay toàn bộ placeholder):

```vue
<script setup lang="ts">
import { ref } from 'vue'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import { useEmployeeDirectory } from '@/features/permissions/model/useEmployeeDirectory'
import EmployeeDirectoryTree from '@/features/permissions/ui/EmployeeDirectoryTree.vue'

const { hasPermission } = useAuthSession()
const canManage = hasPermission('permission.manage')

const { directory, isLoading, isError } = useEmployeeDirectory()
const selectedEmpCodes = ref<string[]>([])
</script>

<template>
  <section v-if="!canManage" class="rounded-xl border border-line bg-white p-10 text-center">
    <UIcon name="i-lucide-lock" class="mx-auto h-8 w-8 text-muted" />
    <h2 class="mt-2 text-lg font-bold text-ink">Không đủ quyền truy cập</h2>
    <p class="mt-1 text-sm text-muted">Cần quyền <code>permission.manage</code>.</p>
  </section>

  <div v-else class="flex gap-4" style="height: calc(100vh - 140px)">
    <aside class="flex w-80 shrink-0 flex-col rounded-xl border border-line bg-white p-3">
      <UAlert v-if="isError" color="error" title="Không tải được danh bạ nhân viên" class="mb-2" />
      <p v-if="isLoading" class="text-sm text-muted">Đang tải danh bạ…</p>
      <EmployeeDirectoryTree v-else v-model="selectedEmpCodes" :directory="directory" class="flex-1" />
    </aside>
    <main class="flex-1 rounded-xl border border-line bg-white p-4">
      <p v-if="selectedEmpCodes.length === 0" class="text-sm text-muted">
        Chọn ít nhất 1 nhân viên để cấu hình quyền.
      </p>
      <!-- Task 10: PermissionMatrix gắn vào đây -->
    </main>
  </div>
</template>
```

- [ ] **Step 5: Typecheck + verify tay**

```powershell
# cwd = mold-profile-fe
npm run typecheck
```
Expected: 0 lỗi. Verify tay (nếu chạy được BE + FE dev): login admin → `/permissions` thấy cây danh bạ, search, chọn NV đếm đúng.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(fe): man Cau hinh quyen - panel trai danh ba NV (cay PhongBan/BoPhan, search, multi-select)"
```

---

### Task 8: `POST /admin/permissions/state` (trạng thái quyền tập NV)

**Files:**
- Create: `mold-profile-be/entity/src/main/java/vn/htmp/moldprofile/entity/projection/EmpPermissionRow.java`
- Modify: `mold-profile-be/persistence/.../dao/custom/CustomUserPermissionMapper.{java,xml}`
- Create: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/admin/permission/request/PermissionStateRequest.java`
- Create: `mold-profile-be/dto/.../admin/permission/dxo/PermissionStateDxo.java`
- Create: `mold-profile-be/dto/.../admin/permission/response/PermissionStateResponse.java`
- Create: `mold-profile-be/business/business-interface/.../service/admin/PermissionMatrixService.java`
- Create: `mold-profile-be/business/business-implementation/.../service/impl/admin/PermissionMatrixServiceImpl.java`
- Create: `mold-profile-be/application/api/.../controller/admin/PermissionMatrixController.java`
- Test: `.../api/controller/admin/PermissionMatrixControllerIntegrationTest.java` (tạo — Task 9 mở rộng thêm)

**Interfaces:**
- Consumes: `CustomUserPermissionMapper` hiện có; `EPermissionCode`; route đã seed Task 5.
- Produces:
  - Projection `EmpPermissionRow{String empCode; String permissionCode; String effect}` (effect null cho inherited).
  - Mapper: `List<EmpPermissionRow> findInheritedByEmpCodes(@Param("empCodes") List<String> empCodes)`, `List<EmpPermissionRow> findDirectByEmpCodes(@Param("empCodes") List<String> empCodes)`.
  - `POST /admin/permissions/state` body `{ "empCodes": ["HP0001"] }` → `{ "data": [{ "empCode", "effective": [], "inheritedFromRole": [], "directGrants": [], "directDenies": [] }] }` (toàn code string). NV chưa provision → 4 list rỗng.
  - Service: `List<PermissionMatrixService.EmpState> stateFor(PermissionStateDxo dxo)`; interface có `record EmpState(String empCode, List<String> effective, List<String> inheritedFromRole, List<String> directGrants, List<String> directDenies)`. Task 9 thêm `bulkToggle` vào CÙNG service + controller.

- [ ] **Step 1: Viết failing test**

`PermissionMatrixControllerIntegrationTest.java` (phần state):

```java
package vn.htmp.moldprofile.api.controller.admin;

import vn.htmp.moldprofile.security.jwt.JwtTokenService;
import vn.htmp.moldprofile.security.port.EffectiveAuthorityResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PermissionMatrixControllerIntegrationTest {

    private static final String STATE = "/admin/permissions/state";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private EffectiveAuthorityResolver resolver;

    private String adminToken() { return tokenService.issue("HP0001", "Admin Test", false); }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        jdbc.update("DELETE FROM users WHERE emp_code LIKE 'HR9%'");
        resolver.invalidateAll();
    }

    @Test
    void stateForMultipleEmps_breakdownCorrect() throws Exception {
        // HP0002 có 1 GRANT mold.view (id 4) + role USER (USER_READ)
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) "
                + "VALUES ('HP0002', 4, 'GRANT', 'test', 'test')");
        mockMvc.perform(post(STATE).servletPath(STATE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\",\"HR9001\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.empCode=='HP0002')].inheritedFromRole[*]",
                        org.hamcrest.Matchers.hasItem("USER_READ")))
                .andExpect(jsonPath("$.data[?(@.empCode=='HP0002')].directGrants[*]",
                        org.hamcrest.Matchers.hasItem("mold.view")))
                .andExpect(jsonPath("$.data[?(@.empCode=='HP0002')].effective[*]",
                        org.hamcrest.Matchers.hasItems("USER_READ", "mold.view")))
                // NV chưa provision → list rỗng
                .andExpect(jsonPath("$.data[?(@.empCode=='HR9001')].effective[0]").doesNotExist());
    }

    @Test
    void emptyEmpCodes_returns400() throws Exception {
        mockMvc.perform(post(STATE).servletPath(STATE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void normalUser_403() throws Exception {
        String token = tokenService.issue("HP0002", "Normal Test", false);
        mockMvc.perform(post(STATE).servletPath(STATE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\"]}"))
                .andExpect(status().isForbidden());
    }
}
```

Run xác nhận fail.

- [ ] **Step 2: Projection + mapper queries**

`EmpPermissionRow.java` (entity/projection):

```java
package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Row join (emp_code, permission_code[, effect]) cho state theo tập NV. effect null = inherited. */
@Data
public class EmpPermissionRow {
    private String empCode;
    private String permissionCode;
    private String effect;
}
```

`CustomUserPermissionMapper.java` thêm:

```java
    List<EmpPermissionRow> findInheritedByEmpCodes(@Param("empCodes") List<String> empCodes);

    List<EmpPermissionRow> findDirectByEmpCodes(@Param("empCodes") List<String> empCodes);
```

(import `org.apache.ibatis.annotations.Param`, `vn.htmp.moldprofile.entity.projection.EmpPermissionRow`.)

`CustomUserPermissionMapper.xml` thêm:

```xml
    <resultMap id="empPermissionRow" type="vn.htmp.moldprofile.entity.projection.EmpPermissionRow">
        <result column="emp_code"        jdbcType="VARCHAR" property="empCode"/>
        <result column="permission_code" jdbcType="VARCHAR" property="permissionCode"/>
        <result column="effect"          jdbcType="VARCHAR" property="effect"/>
    </resultMap>

    <select id="findInheritedByEmpCodes" resultMap="empPermissionRow">
        SELECT DISTINCT ur.emp_code, p.permission_code, NULL AS effect
          FROM user_roles ur
          JOIN role_permissions rp ON rp.role_id = ur.role_id
          JOIN roles r ON r.role_id = ur.role_id AND r.del_flag = 0
          JOIN permissions p ON p.permission_id = rp.permission_id AND p.del_flag = 0
         WHERE ur.emp_code IN
        <foreach collection="empCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
    </select>

    <select id="findDirectByEmpCodes" resultMap="empPermissionRow">
        SELECT up.emp_code, p.permission_code, up.effect
          FROM user_permissions up
          JOIN permissions p ON p.permission_id = up.permission_id AND p.del_flag = 0
         WHERE up.del_flag = 0 AND up.emp_code IN
        <foreach collection="empCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
    </select>
```

- [ ] **Step 3: DTO request/dxo/response**

`PermissionStateRequest.java`:

```java
package vn.htmp.moldprofile.dto.admin.permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import vn.htmp.moldprofile.dto.admin.permission.dxo.PermissionStateDxo;
import vn.htmp.moldprofile.dto.common.REQUEST;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class PermissionStateRequest extends REQUEST {

    @Schema(description = "Tập mã NV đang chọn", example = "[\"HP0001\",\"HP0002\"]")
    @NotEmpty
    @Size(max = 500)
    private List<String> empCodes;

    @Override
    public PermissionStateDxo toDxo() {
        PermissionStateDxo dxo = new PermissionStateDxo();
        dxo.setEmpCodes(empCodes);
        return dxo;
    }
}
```

> Kiểm tra chữ ký `REQUEST.toDxo()` thật (mở `dto/common/REQUEST.java`) — nếu là generic/khác thì theo đúng pattern của `UserPermissionAddRequest`.

`PermissionStateDxo.java`:

```java
package vn.htmp.moldprofile.dto.admin.permission.dxo;

import vn.htmp.moldprofile.dto.common.DXO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class PermissionStateDxo extends DXO {
    private List<String> empCodes;
}
```

(Nếu `DXO` có abstract `toPrm()` → override trả `null` như `UserPermissionAddDxo`.)

`PermissionStateResponse.java` — pattern như Task 5: `@JsonProperty("data") List<EmpStateData>`; nested `EmpStateData{ String empCode; List<String> effective; List<String> inheritedFromRole; List<String> directGrants; List<String> directDenies; }`; factory `of(List<EmpState>)`.

- [ ] **Step 4: Service**

`PermissionMatrixService.java` (business-interface):

```java
package vn.htmp.moldprofile.business.service.admin;

import vn.htmp.moldprofile.dto.admin.permission.dxo.PermissionStateDxo;

import java.util.List;

public interface PermissionMatrixService {

    List<EmpState> stateFor(PermissionStateDxo dxo);

    record EmpState(String empCode, List<String> effective, List<String> inheritedFromRole,
                    List<String> directGrants, List<String> directDenies) {}
}
```

`PermissionMatrixServiceImpl.java`:

```java
package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.service.admin.PermissionMatrixService;
import vn.htmp.moldprofile.dto.admin.permission.dxo.PermissionStateDxo;
import vn.htmp.moldprofile.entity.projection.EmpPermissionRow;
import vn.htmp.moldprofile.framework.enums.EUserPermissionEffect;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@AllArgsConstructor
public class PermissionMatrixServiceImpl implements PermissionMatrixService {

    private final CustomUserPermissionMapper customUserPermissionMapper;

    @Override
    public List<EmpState> stateFor(PermissionStateDxo dxo) {
        List<String> empCodes = dxo.getEmpCodes();
        // 2 query batch (IN) thay vì N+1 per-emp
        Map<String, Set<String>> inherited = new HashMap<>();
        for (EmpPermissionRow r : customUserPermissionMapper.findInheritedByEmpCodes(empCodes)) {
            inherited.computeIfAbsent(r.getEmpCode(), k -> new HashSet<>()).add(r.getPermissionCode());
        }
        Map<String, Set<String>> grants = new HashMap<>();
        Map<String, Set<String>> denies = new HashMap<>();
        for (EmpPermissionRow r : customUserPermissionMapper.findDirectByEmpCodes(empCodes)) {
            Map<String, Set<String>> target =
                    EUserPermissionEffect.GRANT.getCode().equals(r.getEffect()) ? grants : denies;
            target.computeIfAbsent(r.getEmpCode(), k -> new HashSet<>()).add(r.getPermissionCode());
        }
        List<EmpState> result = new ArrayList<>();
        for (String emp : empCodes) {
            Set<String> inh = inherited.getOrDefault(emp, Set.of());
            Set<String> g = grants.getOrDefault(emp, Set.of());
            Set<String> d = denies.getOrDefault(emp, Set.of());
            Set<String> effective = new HashSet<>(inh);
            effective.addAll(g);
            effective.removeAll(d);
            result.add(new EmpState(emp,
                    effective.stream().sorted().toList(),
                    inh.stream().sorted().toList(),
                    g.stream().sorted().toList(),
                    d.stream().sorted().toList()));
        }
        return result;
    }
}
```

> Quy tắc cứng (CLAUDE.md #8): KHÔNG literal `"GRANT"`/`"DENY"` trong Java — luôn `EUserPermissionEffect.*.getCode()`. Literal trong SQL của mapper XML và data.sql thì chấp nhận (convention sẵn có).

- [ ] **Step 5: Controller**

`PermissionMatrixController.java`:

```java
package vn.htmp.moldprofile.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.PermissionMatrixService;
import vn.htmp.moldprofile.dto.admin.permission.request.PermissionStateRequest;
import vn.htmp.moldprofile.dto.admin.permission.response.PermissionStateResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

@Tag(name = "PermissionMatrixController", description = "Ma trận quyền §3.7: state theo tập NV + bulk toggle")
@RestController
@AllArgsConstructor
public class PermissionMatrixController extends AbstractBaseController {

    private final PermissionMatrixService service;

    @Operation(summary = "Trạng thái quyền (breakdown) cho tập NV đang chọn")
    @PreAuthorize("hasAuthority('permission.manage')")
    @PostMapping(value = "${endpoint.admin.permission.state}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<PermissionStateResponse> state(
            @Valid @RequestBody PermissionStateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        List<PermissionMatrixService.EmpState> states =
                (List<PermissionMatrixService.EmpState>) bindingResultWithValidate(
                        bindingResult, request, service::stateFor);
        return ResponseEntity.ok(PermissionStateResponse.of(states));
    }
}
```

- [ ] **Step 6: Chạy test pass + full suite** (`mvn test -pl application/api`).

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(rbac): POST /admin/permissions/state - breakdown quyen theo tap NV (2 query batch)"
```

---

### Task 9: `POST /admin/permissions/bulk-toggle` (reconcile + provision + self-lock + evict)

**Files:**
- Modify: `mold-profile-be/business/business-implementation/pom.xml` (thêm `org.springframework:spring-context`)
- Create: `mold-profile-be/dto/.../admin/permission/request/PermissionBulkToggleRequest.java` + `dxo/PermissionBulkToggleDxo.java` + `response/PermissionBulkToggleResponse.java`
- Create: `mold-profile-be/business/business-implementation/.../service/impl/admin/PermissionToggleProcessor.java`
- Modify: `PermissionMatrixService.java` + `PermissionMatrixServiceImpl.java` (thêm `bulkToggle`)
- Modify: `PermissionMatrixController.java` (thêm handler)
- Modify test: `PermissionMatrixControllerIntegrationTest.java` (thêm case, `@Import(TestHrDirectoryConfig.class)`)

**Interfaces:**
- Consumes: `HrDirectoryPort` (Task 6), `CacheNames.EFFECTIVE_AUTHORITIES` + `CacheManager` (Task 4), `EPermissionCode.PERMISSION_MANAGE` (Task 1), `UserMapper`/`UserPermissionMapper`/`PermissionMapper` generated, `LoginInfo.fromContext().getEmpCode()`.
- Produces: `POST /admin/permissions/bulk-toggle` body `{ "empCodes": [], "permissionCode": "...", "desired": true|false }` → `{ "data": { "applied": ["HP0002"], "skipped": [{ "empCode": "...", "reason": "..." }] } }`. Service: `BulkToggleResult bulkToggle(PermissionBulkToggleDxo dxo)` với `record BulkToggleResult(List<String> applied, List<SkippedEmp> skipped)`, `record SkippedEmp(String empCode, String reason)`. Lỗi: 400 permissionCode lạ; 409 self-lock.

- [ ] **Step 1: Viết failing test — thêm vào `PermissionMatrixControllerIntegrationTest`**

Thêm `@Import(TestHrDirectoryConfig.class)` lên class + `@Autowired HrDirectoryCache hrDirectoryCache` + `@BeforeEach hrDirectoryCache.reload()` (như Task 6), constant `private static final String TOGGLE = "/admin/permissions/bulk-toggle";` và các test:

```java
    @Test
    void desiredTrue_addsGrant_andProvisionsMissingUser() throws Exception {
        // HR9001 có trong HR nhưng CHƯA có users row
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\",\"HR9001\"],\"permissionCode\":\"mold.view\",\"desired\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applied.length()").value(2))
                .andExpect(jsonPath("$.data.skipped.length()").value(0));
        // provision-on-assign tạo users row (portal_uid null cho tới khi login thật)
        Integer users = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE emp_code='HR9001' AND del_flag=0", Integer.class);
        org.assertj.core.api.Assertions.assertThat(users).isEqualTo(1);
        // evict chủ động → effective thấy ngay không chờ TTL
        org.assertj.core.api.Assertions.assertThat(resolver.resolve("HP0002")).contains("mold.view");
    }

    @Test
    void desiredTrue_onRoleDeny_removesDenyRow() throws Exception {
        // HP0002 role USER có USER_READ; DENY nó rồi bật lại → row DENY bị soft-delete, không thêm GRANT
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) "
                + "VALUES ('HP0002', 1, 'DENY', 'test', 'test')");
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\"],\"permissionCode\":\"USER_READ\",\"desired\":true}"))
                .andExpect(status().isOk());
        Integer active = jdbc.queryForObject(
                "SELECT COUNT(*) FROM user_permissions WHERE emp_code='HP0002' AND del_flag=0", Integer.class);
        org.assertj.core.api.Assertions.assertThat(active).isZero();
    }

    @Test
    void desiredFalse_onRolePermission_addsDeny_onDirectGrant_removesGrant() throws Exception {
        // Tắt quyền role → thêm DENY
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\"],\"permissionCode\":\"USER_READ\",\"desired\":false}"))
                .andExpect(status().isOk());
        String effect = jdbc.queryForObject(
                "SELECT effect FROM user_permissions WHERE emp_code='HP0002' AND del_flag=0", String.class);
        org.assertj.core.api.Assertions.assertThat(effect)
                .isEqualTo(vn.htmp.moldprofile.framework.enums.EUserPermissionEffect.DENY.getCode());
        // Tắt quyền đang GRANT trực tiếp → gỡ GRANT
        jdbc.update("INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) "
                + "VALUES ('HP0002', 4, 'GRANT', 'test', 'test')");
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\"],\"permissionCode\":\"mold.view\",\"desired\":false}"))
                .andExpect(status().isOk());
        Integer moldGrants = jdbc.queryForObject(
                "SELECT COUNT(*) FROM user_permissions WHERE emp_code='HP0002' AND permission_id=4 AND del_flag=0",
                Integer.class);
        org.assertj.core.api.Assertions.assertThat(moldGrants).isZero();
    }

    @Test
    void selfLock_disablePermissionManageOnSelf_409() throws Exception {
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0001\"],\"permissionCode\":\"permission.manage\",\"desired\":false}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownPermissionCode_400_empNotInHr_skipped() throws Exception {
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"HP0002\"],\"permissionCode\":\"khong.ton.tai\",\"desired\":true}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(TOGGLE).servletPath(TOGGLE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empCodes\":[\"NOHR99\"],\"permissionCode\":\"mold.view\",\"desired\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skipped[0].empCode").value("NOHR99"));
    }
```

Run xác nhận fail.

- [ ] **Step 2: DTO**

`PermissionBulkToggleRequest.java`:

```java
package vn.htmp.moldprofile.dto.admin.permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.htmp.moldprofile.dto.admin.permission.dxo.PermissionBulkToggleDxo;
import vn.htmp.moldprofile.dto.common.REQUEST;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class PermissionBulkToggleRequest extends REQUEST {

    @NotEmpty
    @Size(max = 500)
    private List<String> empCodes;

    @Schema(example = "mold.view")
    @NotEmpty
    private String permissionCode;

    @Schema(description = "true = bật (grant/gỡ deny), false = tắt (gỡ grant/thêm deny)")
    @NotNull
    private Boolean desired;

    @Override
    public PermissionBulkToggleDxo toDxo() {
        PermissionBulkToggleDxo dxo = new PermissionBulkToggleDxo();
        dxo.setEmpCodes(empCodes);
        dxo.setPermissionCode(permissionCode);
        dxo.setDesired(desired);
        return dxo;
    }
}
```

`PermissionBulkToggleDxo.java` — `extends DXO`, `@Data`, 3 field tương ứng (`List<String> empCodes; String permissionCode; Boolean desired;`).

`PermissionBulkToggleResponse.java` — `@JsonProperty("data") ResultData data`; nested `ResultData{ List<String> applied; List<SkippedData> skipped; }`, `SkippedData{ String empCode; String reason; }`; factory `of(BulkToggleResult)`.

- [ ] **Step 3: pom business-implementation — thêm dependency**

```xml
        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-context</artifactId>
        </dependency>
```
(version quản lý bởi Spring Boot BOM ở root. Cần cho `org.springframework.cache.CacheManager`.)

- [ ] **Step 4: `PermissionToggleProcessor` — reconcile 1 NV trong 1 transaction (bean tách để proxy @Transactional hoạt động)**

```java
package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.port.HrEmployeeInfo;
import vn.htmp.moldprofile.entity.generator.User;
import vn.htmp.moldprofile.entity.generator.UserCriteria;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.entity.generator.UserPermissionCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EUserPermissionEffect;
import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import vn.htmp.moldprofile.persistence.dao.generator.UserMapper;
import vn.htmp.moldprofile.persistence.dao.generator.UserPermissionMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reconcile GRANT/DENY cho 1 NV so với baseline role của chính họ.
 * Tách bean riêng khỏi PermissionMatrixServiceImpl để @Transactional per-NV
 * đi qua proxy (tránh self-invocation) — 1 NV lỗi không phá batch.
 */
@Slf4j
@Service
@AllArgsConstructor
public class PermissionToggleProcessor {

    private final UserMapper userMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final CustomUserPermissionMapper customUserPermissionMapper;

    @Transactional
    public void apply(String empCode, Long permissionId, String permissionCode,
                      boolean desired, HrEmployeeInfo hr) {
        provisionIfMissing(empCode, hr);
        boolean inherited = customUserPermissionMapper.findInheritedPermissions(empCode)
                .contains(permissionCode);
        UserPermission direct = findActiveDirect(empCode, permissionId);

        if (desired) {
            if (direct != null && EUserPermissionEffect.DENY.getCode().equals(direct.getEffect())) {
                softDelete(direct);                       // gỡ DENY → quyền role sống lại
            } else if (!inherited && direct == null) {
                insert(empCode, permissionId, EUserPermissionEffect.GRANT.getCode());
            }                                             // đã effective (role hoặc GRANT) → no-op
        } else {
            if (direct != null && EUserPermissionEffect.GRANT.getCode().equals(direct.getEffect())) {
                softDelete(direct);                       // gỡ GRANT trực tiếp
            } else if (inherited && direct == null) {
                insert(empCode, permissionId, EUserPermissionEffect.DENY.getCode()); // override role
            }                                             // vốn không có quyền → no-op
        }
        log.info("PermissionToggle empCode={} permission={} desired={}", empCode, permissionCode, desired);
    }

    /** Provision-on-assign: NV có trong HR nhưng chưa có users row → tạo (portal_uid null tới khi login SSO). */
    private void provisionIfMissing(String empCode, HrEmployeeInfo hr) {
        UserCriteria c = new UserCriteria();
        c.createCriteria().andEmpCodeEqualTo(empCode)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (userMapper.selectOneByExample(c) != null) return;
        User user = new User();
        user.setEmpCode(empCode);
        user.setFullName(hr.hoVaTen());
        user.setEmail(hr.email());
        user.setActive((short) 1);
        user.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        userMapper.insertSelective(user);
        log.info("ProvisionOnAssign empCode={}", empCode);
    }

    private UserPermission findActiveDirect(String empCode, Long permissionId) {
        UserPermissionCriteria c = new UserPermissionCriteria();
        c.createCriteria().andEmpCodeEqualTo(empCode).andPermissionIdEqualTo(permissionId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        return userPermissionMapper.selectOneByExample(c);
    }

    private void softDelete(UserPermission row) {
        row.setDelFlag(EDeleteFlag.DELETED.getCode());
        userPermissionMapper.updateByPrimaryKey(row);
    }

    private void insert(String empCode, Long permissionId, String effect) {
        UserPermission entity = new UserPermission();
        entity.setEmpCode(empCode);
        entity.setPermissionId(permissionId);
        entity.setEffect(effect);
        entity.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        userPermissionMapper.insertSelective(entity);
    }
}
```

- [ ] **Step 5: Mở rộng `PermissionMatrixService` + impl**

Interface thêm:

```java
    BulkToggleResult bulkToggle(vn.htmp.moldprofile.dto.admin.permission.dxo.PermissionBulkToggleDxo dxo);

    record BulkToggleResult(List<String> applied, List<SkippedEmp> skipped) {}
    record SkippedEmp(String empCode, String reason) {}
```

Impl thêm dependency `PermissionMapper permissionMapper`, `ObjectProvider<HrDirectoryPort> hrDirectoryPort`, `PermissionToggleProcessor toggleProcessor`, `ObjectProvider<CacheManager> cacheManagerProvider` và method:

> ⚠️ Dùng `ObjectProvider<>` cho cả `HrDirectoryPort` lẫn `CacheManager` (KHÔNG inject thẳng): `application/batch` component-scan bean business nhưng không có adapter api / starter-cache → inject thẳng làm batch context fail khi start. Batch không phục vụ request nên lazy là đúng.

```java
    @Override
    public BulkToggleResult bulkToggle(PermissionBulkToggleDxo dxo) {
        // Self-lock: không cho tắt permission.manage của chính admin đang thao tác (spec §3.7 → 409)
        String currentEmpCode = LoginInfo.fromContext().getEmpCode();
        if (Boolean.FALSE.equals(dxo.getDesired())
                && EPermissionCode.PERMISSION_MANAGE.getCode().equals(dxo.getPermissionCode())
                && dxo.getEmpCodes().contains(currentEmpCode)) {
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Cannot disable permission.manage on yourself");
        }
        Permission permission = resolvePermission(dxo.getPermissionCode()); // 400 nếu không tồn tại
        List<String> applied = new ArrayList<>();
        List<SkippedEmp> skipped = new ArrayList<>();
        HrDirectoryPort hrPort = hrDirectoryPort.getObject();
        CacheManager cacheManager = cacheManagerProvider.getIfAvailable();
        for (String empCode : dxo.getEmpCodes()) {
            Optional<HrEmployeeInfo> hr = hrPort.findByMaNV(empCode);
            if (hr.isEmpty()) {
                skipped.add(new SkippedEmp(empCode, "Không có trong danh bạ HR"));
                continue;
            }
            try {
                toggleProcessor.apply(empCode, permission.getPermissionId(),
                        permission.getPermissionCode(), dxo.getDesired(), hr.get());
                applied.add(empCode);
                // Evict để quyền hiệu lực tức thì, không chờ TTL
                Cache cache = cacheManager != null
                        ? cacheManager.getCache(CacheNames.EFFECTIVE_AUTHORITIES) : null;
                if (cache != null) cache.evict(empCode);
            } catch (RuntimeException ex) {
                log.warn("BulkToggleSkip empCode={} permission={} error={}",
                        empCode, dxo.getPermissionCode(), ex.getMessage());
                skipped.add(new SkippedEmp(empCode, ex.getMessage()));
            }
        }
        return new BulkToggleResult(applied, skipped);
    }

    private Permission resolvePermission(String code) {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria().andPermissionCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Permission p = permissionMapper.selectOneByExample(c);
        if (p == null) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Unknown permission_code: " + code);
        }
        return p;
    }
```

(Import đủ: `LoginInfo`, `EPermissionCode`, `ServiceException`, `HttpStatus`, `Cache`, `CacheManager`, `CacheNames`, `Permission`, `PermissionCriteria`, `EDeleteFlag`, `Optional`, `ObjectProvider`, `HrDirectoryPort`, `HrEmployeeInfo`, `@Slf4j`.)

- [ ] **Step 6: Controller thêm handler**

```java
    @Operation(summary = "Bật/tắt 1 quyền cho tập NV (reconcile grant/deny từng NV, provision-on-assign)")
    @PreAuthorize("hasAuthority('permission.manage')")
    @PostMapping(value = "${endpoint.admin.permission.bulk_toggle}")
    public ResponseEntity<PermissionBulkToggleResponse> bulkToggle(
            @Valid @RequestBody PermissionBulkToggleRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        PermissionMatrixService.BulkToggleResult result =
                (PermissionMatrixService.BulkToggleResult) bindingResultWithValidate(
                        bindingResult, request, service::bulkToggle);
        return ResponseEntity.ok(PermissionBulkToggleResponse.of(result));
    }
```

- [ ] **Step 7: Chạy test pass + full suite + batch context**

```powershell
mvn test -pl application/api
mvn test -pl application/batch
```
Expected: cả 2 BUILD SUCCESS.

- [ ] **Step 8: Commit**

```bash
git add -A && git commit -m "feat(rbac): POST /admin/permissions/bulk-toggle - reconcile grant/deny + provision-on-assign + self-lock 409 + cache evict"
```

---

### Task 10: FE — ma trận quyền tri-state (panel phải)

**Files:**
- Modify: `mold-profile-fe/src/features/permissions/api/permissionAdminApi.ts` (thêm state/bulk-toggle)
- Create: `mold-profile-fe/src/features/permissions/model/usePermissionMatrix.ts`
- Create: `mold-profile-fe/src/features/permissions/ui/PermissionMatrix.vue`
- Modify: `mold-profile-fe/src/pages/PermissionsPage.vue`

**Interfaces:**
- Consumes: BE catalog + state + bulk-toggle; `EmployeeDirectoryTree` v-model từ Task 7.
- Produces: `PermissionMatrix` props `empCodes: string[]`. Trạng thái mỗi ô: `'checked' | 'unchecked' | 'indeterminate'`; quyền role-inherited cho TẤT CẢ NV chọn → tick + disabled.

- [ ] **Step 1: API module thêm**

```ts
export interface EmpPermissionState {
  empCode: string
  effective: string[]
  inheritedFromRole: string[]
  directGrants: string[]
  directDenies: string[]
}
interface PermissionStateResponse { data: EmpPermissionState[] }

export async function fetchPermissionState(empCodes: string[]): Promise<EmpPermissionState[]> {
  const res = await httpClient.post<PermissionStateResponse>('/admin/permissions/state', { empCodes })
  return res.data.data
}

export interface BulkToggleResult {
  applied: string[]
  skipped: { empCode: string; reason: string }[]
}
interface BulkToggleResponse { data: BulkToggleResult }

export async function bulkTogglePermission(
  empCodes: string[], permissionCode: string, desired: boolean,
): Promise<BulkToggleResult> {
  const res = await httpClient.post<BulkToggleResponse>('/admin/permissions/bulk-toggle', {
    empCodes, permissionCode, desired,
  })
  return res.data.data
}
```

- [ ] **Step 2: Composable `usePermissionMatrix.ts`**

```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useMutation, useQuery, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import {
  bulkTogglePermission, fetchPermissionCatalog, fetchPermissionState,
} from '../api/permissionAdminApi'

const log = createLogger('permissions')

export type CellState = 'checked' | 'unchecked' | 'indeterminate'

export function usePermissionMatrix(empCodes: MaybeRefOrGetter<string[]>) {
  const codesRef = computed(() => toValue(empCodes))
  const qc = useQueryClient()

  const catalogQuery = useQuery({
    queryKey: ['admin-permission-catalog'] as const,
    queryFn: fetchPermissionCatalog,
    staleTime: 5 * 60_000,
  })

  const stateQuery = useQuery({
    queryKey: ['admin-permission-state', codesRef] as const,
    queryFn: () => fetchPermissionState(codesRef.value),
    enabled: computed(() => codesRef.value.length > 0),
  })

  /** Tổng hợp tri-state + khóa (role-inherited cho mọi NV chọn) theo permission code. */
  const cellOf = (code: string): { state: CellState; locked: boolean } => {
    const states = stateQuery.data.value ?? []
    if (states.length === 0) return { state: 'unchecked', locked: false }
    const haveCount = states.filter((s) => s.effective.includes(code)).length
    const locked = states.every((s) => s.inheritedFromRole.includes(code) && !s.directDenies.includes(code))
    const state: CellState =
      haveCount === states.length ? 'checked' : haveCount === 0 ? 'unchecked' : 'indeterminate'
    return { state, locked }
  }

  const toggleMutation = useMutation({
    mutationFn: ({ code, desired }: { code: string; desired: boolean }) =>
      bulkTogglePermission(codesRef.value, code, desired),
    onSuccess: (result) => {
      if (result.skipped.length > 0) log.warn('bulk-toggle skipped', result.skipped)
      qc.invalidateQueries({ queryKey: ['admin-permission-state'] })
    },
    onError: (err) => log.warn('bulk-toggle failed', err),
  })

  return {
    catalog: computed(() => catalogQuery.data.value ?? []),
    isLoadingCatalog: catalogQuery.isLoading,
    isLoadingState: stateQuery.isLoading,
    isError: computed(() => catalogQuery.isError.value || stateQuery.isError.value),
    cellOf,
    toggle: toggleMutation.mutateAsync,
    isToggling: toggleMutation.isPending,
    lastResult: toggleMutation.data,
  }
}
```

- [ ] **Step 3: `PermissionMatrix.vue`**

```vue
<script setup lang="ts">
import { computed } from 'vue'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { usePermissionMatrix } from '../model/usePermissionMatrix'

const props = defineProps<{ empCodes: string[] }>()

const { catalog, isLoadingCatalog, isLoadingState, isError, cellOf, toggle, isToggling, lastResult } =
  usePermissionMatrix(() => props.empCodes)

const errorMsg = computed(() => (isError.value ? 'Không tải được dữ liệu quyền' : ''))

async function onToggle(code: string) {
  const { state, locked } = cellOf(code)
  if (locked || isToggling.value) return
  // checked → tắt; unchecked/indeterminate → bật cho tất cả
  const desired = state !== 'checked'
  try {
    await toggle({ code, desired })
  } catch (err) {
    alertMessage.value = getApiErrorMessage(err, 'Áp quyền thất bại')
  }
}

import { ref } from 'vue'
const alertMessage = ref('')
</script>

<template>
  <div class="flex flex-col gap-4">
    <UAlert v-if="errorMsg" color="error" :title="errorMsg" />
    <UAlert v-if="alertMessage" color="error" :title="alertMessage" closable @close="alertMessage = ''" />
    <UAlert v-if="lastResult && lastResult.skipped.length > 0" color="warning"
            :title="`Bỏ qua ${lastResult.skipped.length} NV`"
            :description="lastResult.skipped.map((s) => `${s.empCode}: ${s.reason}`).join('; ')" />
    <p v-if="isLoadingCatalog || isLoadingState" class="text-sm text-muted">Đang tải…</p>

    <section v-for="group in catalog" :key="group.category">
      <h3 class="mb-2 border-b border-line pb-1 text-sm font-bold text-ink">{{ group.category }}</h3>
      <div class="grid grid-cols-1 gap-1 md:grid-cols-2 xl:grid-cols-3">
        <label v-for="perm in group.permissions" :key="perm.code"
               class="flex items-center gap-2 rounded px-2 py-1 text-sm"
               :class="cellOf(perm.code).locked ? 'cursor-not-allowed opacity-60' : 'cursor-pointer hover:bg-surface'">
          <UCheckbox
            :model-value="cellOf(perm.code).state === 'indeterminate' ? 'indeterminate' : cellOf(perm.code).state === 'checked'"
            :disabled="cellOf(perm.code).locked || isToggling"
            :aria-label="perm.name"
            @update:model-value="onToggle(perm.code)" />
          <span class="text-ink">{{ perm.name }}</span>
          <UIcon v-if="cellOf(perm.code).locked" name="i-lucide-lock" class="h-3 w-3 text-muted"
                 title="Quyền từ role — chỉ xem" />
        </label>
      </div>
    </section>
  </div>
</template>
```

> `UCheckbox` (Nuxt UI v3) nhận `model-value` = `boolean | 'indeterminate'`. Nếu typecheck báo khác → kiểm tra props thật trong `node_modules/@nuxt/ui/dist/runtime/components/Checkbox.vue` và chỉnh (fallback: input checkbox native + `ref.indeterminate`).

- [ ] **Step 4: Gắn vào `PermissionsPage.vue`** — thay comment `<!-- Task 10 -->`:

```vue
      <PermissionMatrix v-if="selectedEmpCodes.length > 0" :emp-codes="selectedEmpCodes" />
```

(+ import `PermissionMatrix from '@/features/permissions/ui/PermissionMatrix.vue'`; bọc `<main>` thêm `overflow-y-auto`.)

- [ ] **Step 5: Typecheck + verify tay** (`npm run typecheck` → 0 lỗi; chạy dev: tick/untick quyền cho 2 NV, thấy tri-state + khóa role + skipped alert).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(fe): ma tran quyen tri-state theo category + apply bulk-toggle"
```

---

### Task 11: Migration `permission_groups` + generate entity/mapper

**Files:**
- Create: `mold-profile-be/mybatis-schema-migration/.../scripts/20260702200000_permission_groups.sql`
- Modify: `mold-profile-be/mybatis-generator/src/main/resources/generatorConfig.xml`
- Generate: `entity/.../generator/{PermissionGroup,PermissionGroupCriteria,PermissionGroupMember,PermissionGroupMemberCriteria}.java` + `persistence/.../dao/generator/{PermissionGroupMapper,PermissionGroupMemberMapper}.{java,xml}`
- Modify: `mold-profile-be/application/api/src/test/resources/schema.sql` (thêm 2 bảng)

**Interfaces:**
- Produces: bảng + entity/mapper generated cho `permission_groups(id, name, audit, del_flag)` và `permission_group_members(id, group_id, emp_code, audit, del_flag)`. Task 12 tiêu thụ.

- [ ] **Step 1: Migration**

`20260702200000_permission_groups.sql`:

```sql
-- // permission_groups
-- Nhóm quyền nhanh §3.7: lưu TẬP NHÂN VIÊN để chọn lại nhanh (không phải bó quyền).
-- emp_code là tham chiếu HR, KHÔNG FK -> users (thành viên có thể chưa provision).

CREATE TABLE IF NOT EXISTS permission_groups (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS permission_groups_name_uk
    ON permission_groups (name) WHERE del_flag = 0;

CREATE TABLE IF NOT EXISTS permission_group_members (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    group_id   BIGINT NOT NULL REFERENCES permission_groups(id),
    emp_code   VARCHAR(50) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS permission_group_members_uk
    ON permission_group_members (group_id, emp_code) WHERE del_flag = 0;
CREATE INDEX IF NOT EXISTS permission_group_members_group_idx
    ON permission_group_members (group_id) WHERE del_flag = 0;

-- //@UNDO
DROP TABLE IF EXISTS permission_group_members;
DROP TABLE IF EXISTS permission_groups;
```

- [ ] **Step 2: Test `schema.sql` — thêm 2 bảng (cuối phần RBAC, unique thường thay partial như convention H2)**

```sql
CREATE TABLE permission_groups (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE permission_group_members (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    group_id   BIGINT NOT NULL,
    emp_code   VARCHAR(50) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
```

Nhớ thêm `DROP TABLE IF EXISTS permission_group_members; DROP TABLE IF EXISTS permission_groups;` vào ĐẦU schema.sql (trước các DROP hiện có).

- [ ] **Step 3: Apply DDL vào dev DB + generate**

```powershell
# 1. Start postgres dev (nếu chưa chạy)
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
# 2. Apply DDL phần forward của migration (docker exec psql)
docker exec -i <postgres_container> psql -U postgres -d mold_profile -c "<dán DDL 2 bảng + index ở Step 1>"
```

Sửa `generatorConfig.xml` — thêm trước `</context>`:

```xml
        <table tableName="permission_groups" domainObjectName="PermissionGroup" mapperName="PermissionGroupMapper">
            <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
        </table>
        <table tableName="permission_group_members" domainObjectName="PermissionGroupMember" mapperName="PermissionGroupMemberMapper">
            <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
        </table>
```

**⚠️ QUAN TRỌNG:** trước khi chạy generator, **comment tạm TẤT CẢ `<table>` khác** (users, permissions, molds…) — generator chạy lại toàn bộ sẽ ghi đè/append trùng XML các mapper cũ (và entry `users` đang stale `user_id`). Chạy xong thì bỏ comment lại:

```powershell
# cwd = mold-profile-be/mybatis-generator
mvn mybatis-generator:generate
```

Verify: 4 file entity + 2 mapper java + 2 mapper xml mới xuất hiện; mỗi XML đúng 1 `BaseResultMap`; `git diff` KHÔNG đụng file generated cũ; generatorConfig.xml được restore (giữ 2 entry mới).

- [ ] **Step 4: Build compile xác nhận**

```powershell
mvn clean install -pl entity,persistence "-DskipTests"
```
Expected: BUILD SUCCESS.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(rbac): bang permission_groups/members + generate entity/mapper"
```

---

### Task 12: CRUD nhóm quyền nhanh (BE)

**Files:**
- Create: `mold-profile-be/dto/.../admin/permission_group/request/PermissionGroupCreateRequest.java` + `dxo/PermissionGroupCreateDxo.java` + `response/{PermissionGroupListResponse,PermissionGroupResponse}.java`
- Create: `mold-profile-be/business/business-interface/.../service/admin/PermissionGroupService.java`
- Create: `mold-profile-be/business/business-implementation/.../service/impl/admin/PermissionGroupServiceImpl.java`
- Create: `mold-profile-be/application/api/.../controller/admin/PermissionGroupController.java`
- Test: `.../api/controller/admin/PermissionGroupControllerIntegrationTest.java`

**Interfaces:**
- Consumes: mapper generated Task 11; routes + endpoint.yml đã seed Task 5.
- Produces:
  - `GET /admin/permission-groups` → `{ "data": [{ "id", "name", "memberCount", "empCodes": [] }] }` (sort name ASC).
  - `POST /admin/permission-groups` body `{ "name": "...", "empCodes": ["..."] }` → 200 `{ "data": { id, name, memberCount, empCodes } }`; 409 trùng name active.
  - `DELETE /admin/permission-groups/{groupId}` → 204; 404 không tồn tại. Soft-delete group + members.
  - Service: `List<GroupView> list()`, `GroupView create(PermissionGroupCreateDxo)`, `void delete(Long groupId)` với `record GroupView(Long id, String name, List<String> empCodes)`.

- [ ] **Step 1: Viết failing test**

`PermissionGroupControllerIntegrationTest.java` — cùng khung MockMvc như các test trước (`adminToken()` = HP0001):

```java
    private static final String BASE = "/admin/permission-groups";

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM permission_group_members");
        jdbc.update("DELETE FROM permission_groups");
    }

    @Test
    void createListDelete_fullFlow() throws Exception {
        mockMvc.perform(post(BASE).servletPath(BASE)
                        .header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tổ QC\",\"empCodes\":[\"HP0001\",\"HP0002\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Tổ QC"))
                .andExpect(jsonPath("$.data.empCodes.length()").value(2));

        mockMvc.perform(get(BASE).servletPath(BASE)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].memberCount").value(2));

        Long id = jdbc.queryForObject("SELECT id FROM permission_groups WHERE del_flag=0 LIMIT 1", Long.class);
        String deletePath = BASE + "/" + id;
        mockMvc.perform(delete(deletePath).servletPath(deletePath)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(BASE).servletPath(BASE)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void duplicateName_409_blankName_400_normalUser_403_deleteMissing_404() throws Exception {
        String body = "{\"name\":\"Tổ QC\",\"empCodes\":[\"HP0001\"]}";
        mockMvc.perform(post(BASE).servletPath(BASE).header("Authorization", "Bearer " + adminToken())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mockMvc.perform(post(BASE).servletPath(BASE).header("Authorization", "Bearer " + adminToken())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        mockMvc.perform(post(BASE).servletPath(BASE).header("Authorization", "Bearer " + adminToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"empCodes\":[\"HP0001\"]}")).andExpect(status().isBadRequest());
        String userToken = tokenService.issue("HP0002", "Normal Test", false);
        mockMvc.perform(get(BASE).servletPath(BASE).header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(BASE + "/99999").servletPath(BASE + "/99999")
                .header("Authorization", "Bearer " + adminToken())).andExpect(status().isNotFound());
    }
```

Run xác nhận fail.

- [ ] **Step 2: DTO**

`PermissionGroupCreateRequest.java` — `extends REQUEST`, fields: `@RequiredNotBlank @Size(max=255) String name;` `@NotEmpty @Size(max=500) List<String> empCodes;` `toDxo()` copy sang `PermissionGroupCreateDxo` (extends DXO, 2 field cùng tên). (`@RequiredNotBlank` là custom validator framework/validation — grep xác nhận tên; nếu khác dùng `@NotBlank`.)

`PermissionGroupResponse.java` — `@JsonProperty("data") GroupData data`; `GroupData{ Long id; String name; Integer memberCount; List<String> empCodes; }`; factory `of(GroupView)` (memberCount = empCodes.size()).
`PermissionGroupListResponse.java` — `@JsonProperty("data") List<GroupData>` (tái dùng `PermissionGroupResponse.GroupData`); factory `of(List<GroupView>)`.

- [ ] **Step 3: Service**

`PermissionGroupService.java`:

```java
package vn.htmp.moldprofile.business.service.admin;

import vn.htmp.moldprofile.dto.admin.permission_group.dxo.PermissionGroupCreateDxo;

import java.util.List;

public interface PermissionGroupService {
    List<GroupView> list();
    GroupView create(PermissionGroupCreateDxo dxo);
    void delete(Long groupId);

    record GroupView(Long id, String name, List<String> empCodes) {}
}
```

`PermissionGroupServiceImpl.java` — `@Service @AllArgsConstructor extends AbstractBaseService`, inject `PermissionGroupMapper`, `PermissionGroupMemberMapper`:

```java
    @Override
    public List<GroupView> list() {
        PermissionGroupCriteria gc = new PermissionGroupCriteria();
        gc.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        gc.setOrderByClause(PermissionGroup.Column.name.asc());
        List<PermissionGroup> groups = permissionGroupMapper.selectByExample(gc);
        if (groups.isEmpty()) return List.of();
        // 1 query members cho toàn bộ group (tránh N+1)
        PermissionGroupMemberCriteria mc = new PermissionGroupMemberCriteria();
        mc.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode())
                .andGroupIdIn(groups.stream().map(PermissionGroup::getId).toList());
        Map<Long, List<String>> members = permissionGroupMemberMapper.selectByExample(mc).stream()
                .collect(Collectors.groupingBy(PermissionGroupMember::getGroupId,
                        Collectors.mapping(PermissionGroupMember::getEmpCode, Collectors.toList())));
        return groups.stream()
                .map(g -> new GroupView(g.getId(), g.getName(), members.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    @Override
    @Transactional
    public GroupView create(PermissionGroupCreateDxo dxo) {
        PermissionGroupCriteria c = new PermissionGroupCriteria();
        c.createCriteria().andNameEqualTo(dxo.getName())
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (permissionGroupMapper.countByExample(c) > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Group name already exists: " + dxo.getName());
        }
        PermissionGroup group = new PermissionGroup();
        group.setName(dxo.getName());
        group.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        permissionGroupMapper.insertSelective(group);
        List<String> distinct = dxo.getEmpCodes().stream().distinct().toList();
        for (String empCode : distinct) {
            PermissionGroupMember m = new PermissionGroupMember();
            m.setGroupId(group.getId());
            m.setEmpCode(empCode);
            m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            permissionGroupMemberMapper.insertSelective(m);
        }
        return new GroupView(group.getId(), group.getName(), distinct);
    }

    @Override
    @Transactional
    public void delete(Long groupId) {
        PermissionGroup group = permissionGroupMapper.selectByPrimaryKey(groupId);
        if (group == null || group.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Permission group not found: " + groupId);
        }
        group.setDelFlag(EDeleteFlag.DELETED.getCode());
        permissionGroupMapper.updateByPrimaryKey(group);
        // Soft-delete members qua updateByExampleSelective
        PermissionGroupMember patch = new PermissionGroupMember();
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        PermissionGroupMemberCriteria mc = new PermissionGroupMemberCriteria();
        mc.createCriteria().andGroupIdEqualTo(groupId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        permissionGroupMemberMapper.updateByExampleSelective(patch, mc);
    }
```

- [ ] **Step 4: Controller**

`PermissionGroupController.java` — 3 handler, đều `@PreAuthorize("hasAuthority('permission.manage')")`:
- `@GetMapping("${endpoint.admin.permission_group.list}")` → `ResponseEntity.ok(PermissionGroupListResponse.of(service.list()))`.
- `@PostMapping("${endpoint.admin.permission_group.create}")` với `@Valid @RequestBody PermissionGroupCreateRequest + BindingResult` → `bindingResultWithValidate(..., service::create)` cast `GroupView` → `ResponseEntity.status(HttpStatus.CREATED).body(PermissionGroupResponse.of(view))`.
- `@DeleteMapping("${endpoint.admin.permission_group.delete}")` với `@PathVariable("groupId") Long groupId` → `service.delete(groupId)` → `ResponseEntity.noContent().build()`.

- [ ] **Step 5: Chạy test pass + full suite** (`mvn test -pl application/api`).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(rbac): CRUD nhom quyen nhanh /admin/permission-groups (409 trung ten, soft-delete)"
```

---

### Task 13: FE — nhóm quyền nhanh (panel trái, section dưới danh bạ)

**Files:**
- Modify: `mold-profile-fe/src/features/permissions/api/permissionAdminApi.ts`
- Create: `mold-profile-fe/src/features/permissions/model/usePermissionGroups.ts`
- Create: `mold-profile-fe/src/features/permissions/ui/QuickGroupsSection.vue`
- Modify: `mold-profile-fe/src/pages/PermissionsPage.vue`

**Interfaces:**
- Consumes: BE Task 12; `ModalShell` (shared), selection state của page.
- Produces: `QuickGroupsSection` props `selectedEmpCodes: string[]`, emit `select` (payload `string[]` — empCodes của nhóm được click).

- [ ] **Step 1: API module thêm**

```ts
export interface PermissionGroup {
  id: number
  name: string
  memberCount: number
  empCodes: string[]
}
interface GroupListResponse { data: PermissionGroup[] }
interface GroupResponse { data: PermissionGroup }

export async function fetchPermissionGroups(): Promise<PermissionGroup[]> {
  const res = await httpClient.get<GroupListResponse>('/admin/permission-groups')
  return res.data.data
}
export async function createPermissionGroup(name: string, empCodes: string[]): Promise<PermissionGroup> {
  const res = await httpClient.post<GroupResponse>('/admin/permission-groups', { name, empCodes })
  return res.data.data
}
export async function deletePermissionGroup(id: number): Promise<void> {
  await httpClient.delete(`/admin/permission-groups/${id}`)
}
```

- [ ] **Step 2: Composable `usePermissionGroups.ts`** — theo khuôn `useMasterData`: `useQuery(['admin-permission-groups'])` + 2 mutation (`create`, `remove`) dùng `mutateAsync`, `onSuccess` invalidate `['admin-permission-groups']`, return `{ groups, isLoading, isError, create, remove, isMutating }`.

- [ ] **Step 3: `QuickGroupsSection.vue`**

```vue
<script setup lang="ts">
import { ref } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { usePermissionGroups } from '../model/usePermissionGroups'

const props = defineProps<{ selectedEmpCodes: string[] }>()
const emit = defineEmits<{ select: [empCodes: string[]] }>()

const { groups, isLoading, create, remove, isMutating } = usePermissionGroups()
const showCreate = ref(false)
const newName = ref('')
const errorMsg = ref('')
const confirmDeleteId = ref<number | null>(null)

async function onCreate() {
  errorMsg.value = ''
  if (!newName.value.trim()) { errorMsg.value = 'Tên nhóm bắt buộc'; return }
  try {
    await create({ name: newName.value.trim(), empCodes: props.selectedEmpCodes })
    showCreate.value = false
    newName.value = ''
  } catch (err) {
    errorMsg.value = getApiErrorMessage(err, 'Tạo nhóm thất bại')
  }
}

async function onDelete(id: number) {
  try { await remove(id) } catch (err) { errorMsg.value = getApiErrorMessage(err, 'Xóa nhóm thất bại') }
  confirmDeleteId.value = null
}
</script>

<template>
  <section class="mt-3 border-t border-line pt-3">
    <div class="mb-2 flex items-center justify-between">
      <h3 class="text-sm font-bold text-ink">Nhóm chọn nhanh</h3>
      <UButton size="xs" icon="i-lucide-plus" :disabled="selectedEmpCodes.length === 0"
               aria-label="Lưu nhóm từ NV đang chọn" @click="showCreate = true">Lưu nhóm</UButton>
    </div>
    <UAlert v-if="errorMsg" color="error" :title="errorMsg" class="mb-2" closable @close="errorMsg = ''" />
    <p v-if="isLoading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="groups.length === 0" class="text-sm text-muted">Chưa có nhóm nào.</p>
    <ul v-else class="flex flex-col gap-1">
      <li v-for="g in groups" :key="g.id" class="flex items-center gap-1">
        <button class="flex-1 rounded px-2 py-1 text-left text-sm text-ink hover:bg-surface"
                :aria-label="`Chọn nhóm ${g.name}`" @click="emit('select', g.empCodes)">
          {{ g.name }} <span class="text-xs text-muted">({{ g.memberCount }})</span>
        </button>
        <template v-if="confirmDeleteId === g.id">
          <UButton size="xs" color="error" :loading="isMutating" @click="onDelete(g.id)">Xóa?</UButton>
          <UButton size="xs" variant="ghost" @click="confirmDeleteId = null">Hủy</UButton>
        </template>
        <UButton v-else size="xs" variant="ghost" icon="i-lucide-trash-2"
                 :aria-label="`Xóa nhóm ${g.name}`" @click="confirmDeleteId = g.id" />
      </li>
    </ul>

    <ModalShell :open="showCreate" title="Lưu nhóm chọn nhanh" @close="showCreate = false">
      <p class="mb-2 text-sm text-muted">Lưu {{ selectedEmpCodes.length }} NV đang chọn thành nhóm.</p>
      <UInput v-model="newName" placeholder="Tên nhóm" aria-label="Tên nhóm" />
      <template #footer>
        <UButton variant="ghost" @click="showCreate = false">Hủy</UButton>
        <UButton :loading="isMutating" @click="onCreate">Lưu</UButton>
      </template>
    </ModalShell>
  </section>
</template>
```

> Đối chiếu props/emit thật của `ModalShell` (`open/title` + emit `close` + slot `#footer`) trước khi dùng — nếu khác thì chỉnh theo.

- [ ] **Step 4: Gắn vào `PermissionsPage.vue`** — trong `<aside>`, dưới `EmployeeDirectoryTree`:

```vue
      <QuickGroupsSection :selected-emp-codes="selectedEmpCodes"
                          @select="(codes) => (selectedEmpCodes = codes)" />
```

- [ ] **Step 5: Typecheck + verify tay** (`npm run typecheck` → 0 lỗi; tạo nhóm từ selection, click nhóm chọn lại đúng, xóa nhóm).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(fe): nhom chon nhanh - luu/chon lai/xoa tap NV"
```

---

### Task 14: Cập nhật tài liệu + trạng thái plan

**Files:**
- Modify: `mold-profile-be/docs/DATABASE.md`
- Modify: `mold-profile-be/CLAUDE.md`
- Modify: `mold-profile-fe/CLAUDE.md`
- Modify: `docs/ROADMAP.md`
- Modify: `mold-profile-be/docs/superpowers/plans/2026-07-02-rbac-permission-config.md` (dòng trạng thái)

- [ ] **Step 1: `DATABASE.md`**
  - Mục `permissions`: gỡ note drift "category CHƯA map" (đã map Task 3); ghi `RBAC_MANAGE` đã rename thành `permission.manage` (migration `20260702000000`), seed cũ chỉ còn lịch sử.
  - Thêm section 2 bảng mới `permission_groups` / `permission_group_members` (cột, index, ghi chú emp_code không FK users).
  - Bảng migration: thêm 3 dòng `20260702000000/100000/200000`.
- [ ] **Step 2: `mold-profile-be/CLAUDE.md`**
  - Mục Security: cập nhật — method security ĐÃ BẬT thật (`@EnableMethodSecurity` ở `SecurityModuleAutoConfiguration`; `DynamicAuthorizationFilter` nạp effective authorities vào Authentication; SUPERADMIN nhận toàn bộ codes); cache `effectiveAuthorities` chạy Spring Cache (`CacheConfig`, evict chủ động qua `CacheNames.EFFECTIVE_AUTHORITIES` — gỡ câu "đổi RBAC có hiệu lực trong cửa sổ TTL, KHÔNG tức thì" và note "nếu cần tức thì → ApplicationEvent").
  - Ghi nhận port pattern mới: `business/port/HrDirectoryPort` (+ adapter ở api) khi business cần dữ liệu từ module security.
  - Tổng quan: thêm màn Cấu hình quyền §3.7 vào danh sách feature đã xong.
- [ ] **Step 3: `mold-profile-fe/CLAUDE.md`** — thêm feature `permissions` vào danh sách feature (nếu file liệt kê), note `UCheckbox` tri-state lần đầu dùng.
- [ ] **Step 4: `docs/ROADMAP.md`** — đánh dấu mục §3.7 RBAC UI hoàn thành / cập nhật pipeline spec→plan.
- [ ] **Step 5: Plan này** — thêm đầu file dòng `> **Trạng thái thực thi:** hoàn thành YYYY-MM-DD`.
- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "docs: cap nhat DATABASE/CLAUDE/ROADMAP cho man Cau hinh quyen 3.7"
```

---

## Verification cuối (trước khi mở PR)

1. `mvn clean install -pl -mybatis-generator,-mybatis-schema-migration` → BUILD SUCCESS.
2. `npm run typecheck` + `npm test` (mold-profile-fe) → 0 lỗi.
3. Verify tay end-to-end (docker postgres + api + fe dev): login admin → `/permissions` → chọn NV → tick quyền → NV đó login thấy quyền ngay (evict); NV nghỉ việc không hiện; user thường vào `/permissions` bị chặn.
4. Checklist log: bulk-toggle + provision có `log.info`; không log dữ liệu nhạy cảm.

## Ghi chú thứ tự & phụ thuộc (cho to-issues)

| Slice | Tasks | Blocked by |
|---|---|---|
| 0. Prefactor nền | 1, 2, 3, 4, 5 | — (1→2→3→4→5 tuần tự) |
| 1. Danh bạ NV | 6, 7 | Slice 0 (route seed + gate) |
| 2. Ma trận + apply | 8, 9, 10 | Slice 0; 9 cần 6 (HrDirectoryPort) |
| 3. Nhóm quyền nhanh | 11, 12, 13 | Slice 0 (routes); độc lập slice 1-2 |
| Docs | 14 | Tất cả |





