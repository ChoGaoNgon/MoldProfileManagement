# RBAC admin code — convention refactor + Feature CRUD rule Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor RBAC admin code (shipped in commits `6f8d349`, `c08a7ea`) to match the canonical `UserController` / `UserServiceImpl` / `dto/admin/user/` pattern, refactor `RoutePermissionPolicyImpl` adapter to use MyBatis mapper instead of JdbcTemplate, and codify the Feature CRUD pattern as a durable rule in `CLAUDE.md`.

**Architecture:** Service interfaces move from `application/api` to `business/business-interface`, impls to `business/business-implementation` extending `AbstractBaseService`. DTOs reorganize into per-entity sub-folders with `request/`, `dxo/`, `response/` split. Controllers extend `AbstractBaseController`, route from `endpoint.yml` via SpEL, and use `bindingResultWithValidate` for REQUEST → DXO flow. Custom MyBatis mappers replace all `JdbcTemplate` use. String literals (permission codes, effect, regex, HTTP method wildcard, message keys) all move to framework enums / constants. CLAUDE.md gains a "Feature CRUD pattern" sub-section that future feature work must follow.

**Tech Stack:** Spring Boot 3.3.5, Java 21, MyBatis 3.0.3, mybatis-generator (itfsw), Lombok, PageHelper, jakarta.validation, JUnit 5 + AssertJ + MockMvc.

**Reference spec:** `docs/superpowers/specs/2026-06-18-rbac-convention-refactor-design.md`

**Branch:** `feat/google-oauth` (in-place; current HEAD is the docs commit `45f16e3`).

---

## File Plan

**Create (framework constants/enums):**
- `framework/src/main/java/jp/co/htkk/framework/enums/EPermissionCode.java`
- `framework/src/main/java/jp/co/htkk/framework/enums/EUserPermissionEffect.java`
- `framework/src/main/java/jp/co/htkk/framework/constants/HttpMethods.java`
- `framework/src/main/java/jp/co/htkk/framework/validation/ValidationPatterns.java`
- `framework/src/main/java/jp/co/htkk/framework/i18n/MessageKeys.java`

**Modify (mybatis-generator):**
- `mybatis-generator/src/main/resources/generatorConfig.xml` (add `<table tableName="permissions">`)

**Generated (mybatis-generator output):**
- `entity/src/main/java/jp/co/htkk/entity/generator/Permission.java`
- `entity/src/main/java/jp/co/htkk/entity/generator/PermissionCriteria.java`
- `persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.java`
- `persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.xml`

**Create (persistence custom + projection):**
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/model/RoutePermissionWithCode.java`
- `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.java`
- `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.xml`

**Modify (extend existing custom mapper):**
- `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.java`
- `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.xml`

**Create (DTO reorganization — 11 new):**
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/request/RoutePermissionCreateRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/request/RoutePermissionUpdateRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/dxo/RoutePermissionCreateDxo.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/dxo/RoutePermissionUpdateDxo.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/response/RoutePermissionResponse.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/response/RoutePermissionListResponse.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/user_permission/request/UserPermissionAddRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/user_permission/dxo/UserPermissionAddDxo.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/user_permission/response/UserPermissionEntryResponse.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/user_permission/response/UserPermissionViewResponse.java`

**Delete (old DTOs after replacement lands):**
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/` (entire folder, 6 files)

**Create (business service interfaces + impls):**
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java`
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserPermissionService.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserPermissionServiceImpl.java`

**Delete (old service impls in wrong module):**
- `application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java`
- `application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java`

**Modify (controllers + endpoint.yml):**
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java` (rewrite)
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java` (rewrite)
- `application/api/src/main/resources/endpoint.yml` (extend)

**Modify (adapter — keep location, swap DB access):**
- `application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java`

**Modify (tests adapt to new wrapper / paths):**
- `application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java`
- `application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java`

**Modify (rule documentation):**
- `CLAUDE.md` (add sub-section in "Coding rules / quy ước")

---

## Task 1: Framework constants/enums + generate PermissionMapper

**Goal:** Stage the constants/enums layer + generate the missing `PermissionMapper` so subsequent tasks can compile. **Single commit.**

**Files:**
- Create: `framework/src/main/java/jp/co/htkk/framework/enums/EPermissionCode.java`
- Create: `framework/src/main/java/jp/co/htkk/framework/enums/EUserPermissionEffect.java`
- Create: `framework/src/main/java/jp/co/htkk/framework/constants/HttpMethods.java`
- Create: `framework/src/main/java/jp/co/htkk/framework/validation/ValidationPatterns.java`
- Create: `framework/src/main/java/jp/co/htkk/framework/i18n/MessageKeys.java`
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Generated: `entity/.../generator/Permission.java`, `PermissionCriteria.java`, `persistence/.../dao/generator/PermissionMapper.{java,xml}`

- [ ] **Step 1: Create `EPermissionCode`**

```java
package jp.co.htkk.framework.enums;

import lombok.Getter;

@Getter
public enum EPermissionCode {
    USER_READ("USER_READ"),
    USER_WRITE("USER_WRITE"),
    RBAC_MANAGE("RBAC_MANAGE");

    private final String code;

    EPermissionCode(String code) {
        this.code = code;
    }
}
```

- [ ] **Step 2: Create `EUserPermissionEffect`**

```java
package jp.co.htkk.framework.enums;

import lombok.Getter;

@Getter
public enum EUserPermissionEffect {
    GRANT("GRANT"),
    DENY("DENY");

    private final String code;

    EUserPermissionEffect(String code) {
        this.code = code;
    }

    public static EUserPermissionEffect ofCode(String code) {
        for (EUserPermissionEffect v : values()) {
            if (v.code.equals(code)) return v;
        }
        throw new IllegalArgumentException("Unknown effect: " + code);
    }
}
```

- [ ] **Step 3: Create `HttpMethods`**

```java
package jp.co.htkk.framework.constants;

public final class HttpMethods {

    /** Sentinel meaning "any HTTP method" in route_permissions.http_method column. */
    public static final String WILDCARD = "*";

    private HttpMethods() {}
}
```

- [ ] **Step 4: Create `ValidationPatterns`**

```java
package jp.co.htkk.framework.validation;

/**
 * Reusable regex strings for jakarta validation @Pattern annotations.
 * Must be public static final String (annotation compile-time constant).
 */
public final class ValidationPatterns {

    public static final String HTTP_METHOD = "GET|POST|PUT|DELETE|PATCH|OPTIONS|HEAD|\\*";

    public static final String ABSOLUTE_PATH = "^/.*";

    public static final String GRANT_OR_DENY = "GRANT|DENY";

    private ValidationPatterns() {}
}
```

- [ ] **Step 5: Create `MessageKeys`**

```java
package jp.co.htkk.framework.i18n;

/**
 * Durable catalog of i18n message keys. Actual translations live in
 * application/api/src/main/resources/messages_*.properties (TODO: extract).
 */
public final class MessageKeys {

    // RBAC errors
    public static final String ERROR_PERMISSION_UNKNOWN = "error.permission.unknown";
    public static final String ERROR_ROUTE_CONFLICT = "error.route.conflict";
    public static final String ERROR_ROUTE_PATTERN_INVALID = "error.route.pattern_invalid";
    public static final String ERROR_USER_NOT_FOUND = "error.user.not_found";
    public static final String ERROR_PERMISSION_ALREADY_PRESENT = "error.permission.already_present";
    public static final String ERROR_SELF_LOCK_RBAC_MANAGE = "error.permission.self_lock";

    private MessageKeys() {}
}
```

- [ ] **Step 6: Pre-delete the 4 existing generated mapper XMLs (avoid append pollution)**

Per CLAUDE.md / auto-memory: mybatis-generator appends to existing XMLs when re-run, polluting sibling files. Force-clean before regenerating.

```bash
rm -f persistence/src/main/java/jp/co/htkk/persistence/dao/generator/UserMapper.xml \
      persistence/src/main/java/jp/co/htkk/persistence/dao/generator/UserPermissionMapper.xml \
      persistence/src/main/java/jp/co/htkk/persistence/dao/generator/RoutePermissionMapper.xml \
      persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.xml
```

- [ ] **Step 7: Add `permissions` table to `generatorConfig.xml`**

Open `mybatis-generator/src/main/resources/generatorConfig.xml`. Find the existing `<table>` entries (alongside `users`, `route_permissions`, `user_permissions`). Add this entry adjacent to them:

```xml
<table tableName="permissions"
       domainObjectName="Permission"
       mapperName="PermissionMapper">
    <generatedKey column="permission_id" sqlStatement="JDBC" identity="true"/>
</table>
```

Match indentation of sibling entries.

- [ ] **Step 8: Run mybatis-generator (requires live Postgres)**

```bash
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
sleep 3
cd mybatis-generator
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn mybatis-generator:generate
cd ..
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 9: Verify no XML pollution**

```bash
grep -c '<resultMap id="BaseResultMap"' persistence/src/main/java/jp/co/htkk/persistence/dao/generator/UserMapper.xml
grep -c '<resultMap id="BaseResultMap"' persistence/src/main/java/jp/co/htkk/persistence/dao/generator/UserPermissionMapper.xml
grep -c '<resultMap id="BaseResultMap"' persistence/src/main/java/jp/co/htkk/persistence/dao/generator/RoutePermissionMapper.xml
grep -c '<resultMap id="BaseResultMap"' persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.xml
```

Each MUST equal 1. If any > 1, repeat Step 6 + Step 8.

- [ ] **Step 10: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -10
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 11: Run full test suite — must stay green**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -10
```

Expected: 44/44 green (no behaviour changed yet).

- [ ] **Step 12: Commit**

```bash
git status --short
git add framework/src/main/java/jp/co/htkk/framework/enums/EPermissionCode.java \
        framework/src/main/java/jp/co/htkk/framework/enums/EUserPermissionEffect.java \
        framework/src/main/java/jp/co/htkk/framework/constants/HttpMethods.java \
        framework/src/main/java/jp/co/htkk/framework/validation/ValidationPatterns.java \
        framework/src/main/java/jp/co/htkk/framework/i18n/MessageKeys.java \
        mybatis-generator/src/main/resources/generatorConfig.xml \
        entity/src/main/java/jp/co/htkk/entity/generator/Permission.java \
        entity/src/main/java/jp/co/htkk/entity/generator/PermissionCriteria.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/generator/PermissionMapper.xml

git commit -m "refactor(framework): add RBAC constants/enums + generate PermissionMapper

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task 2: Custom mappers + projection class

**Goal:** Add `CustomRoutePermissionMapper` for joined list/get; extend `CustomUserPermissionMapper` with 4 new queries for `UserPermissionView` aggregation; create `RoutePermissionWithCode` projection. **Single commit.**

**Files:**
- Create: `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/model/RoutePermissionWithCode.java`
- Create: `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.java`
- Create: `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.xml`
- Modify: `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.java`
- Modify: `persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.xml`

- [ ] **Step 1: Create `RoutePermissionWithCode` projection**

```java
package jp.co.htkk.business.service.admin.model;

import lombok.Data;

import java.util.Date;

/**
 * Join of route_permissions + permissions for service-layer use.
 * Lives in business-interface (service contract type), NOT dto (HTTP transport).
 */
@Data
public class RoutePermissionWithCode {
    private Long routeId;
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;
    private Long createdBy;
    private Date createdAt;
    private Long updatedBy;
    private Date updatedAt;
}
```

- [ ] **Step 2: Create `CustomRoutePermissionMapper` interface**

```java
package jp.co.htkk.persistence.dao.custom;

import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CustomRoutePermissionMapper {

    /**
     * List active route_permissions with permission_code joined.
     * Filters by method/pathLike when non-null/non-empty.
     */
    List<RoutePermissionWithCode> findAllWithPermissionCode(
            @Param("method") String method,
            @Param("pathLike") String pathLike);

    /** Get one active route_permission by id, joined with permission_code. Returns null if not found. */
    RoutePermissionWithCode findOneWithPermissionCode(@Param("routeId") Long routeId);
}
```

- [ ] **Step 3: Create `CustomRoutePermissionMapper.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="jp.co.htkk.persistence.dao.custom.CustomRoutePermissionMapper">

    <resultMap id="routePermissionWithCodeRow"
               type="jp.co.htkk.business.service.admin.model.RoutePermissionWithCode">
        <id     column="route_id"        jdbcType="BIGINT"    property="routeId"/>
        <result column="http_method"     jdbcType="VARCHAR"   property="httpMethod"/>
        <result column="path_pattern"    jdbcType="VARCHAR"   property="pathPattern"/>
        <result column="permission_code" jdbcType="VARCHAR"   property="permissionCode"/>
        <result column="created_by"      jdbcType="BIGINT"    property="createdBy"/>
        <result column="created_at"      jdbcType="TIMESTAMP" property="createdAt"/>
        <result column="updated_by"      jdbcType="BIGINT"    property="updatedBy"/>
        <result column="updated_at"      jdbcType="TIMESTAMP" property="updatedAt"/>
    </resultMap>

    <select id="findAllWithPermissionCode" resultMap="routePermissionWithCodeRow">
        SELECT rp.route_id, rp.http_method, rp.path_pattern, p.permission_code,
               rp.created_by, rp.created_at, rp.updated_by, rp.updated_at
          FROM route_permissions rp
          JOIN permissions p ON p.permission_id = rp.permission_id AND p.del_flag = 0
         WHERE rp.del_flag = 0
        <if test="method != null and method != ''">
          AND rp.http_method = #{method}
        </if>
        <if test="pathLike != null and pathLike != ''">
          AND rp.path_pattern LIKE CONCAT('%', #{pathLike}, '%')
        </if>
         ORDER BY rp.http_method, rp.path_pattern
    </select>

    <select id="findOneWithPermissionCode" resultMap="routePermissionWithCodeRow" parameterType="java.lang.Long">
        SELECT rp.route_id, rp.http_method, rp.path_pattern, p.permission_code,
               rp.created_by, rp.created_at, rp.updated_by, rp.updated_at
          FROM route_permissions rp
          JOIN permissions p ON p.permission_id = rp.permission_id
         WHERE rp.route_id = #{routeId} AND rp.del_flag = 0
    </select>
</mapper>
```

- [ ] **Step 4: Extend `CustomUserPermissionMapper.java`**

Replace the entire file with:

```java
package jp.co.htkk.persistence.dao.custom;

import lombok.Data;

import java.util.Date;
import java.util.List;

public interface CustomUserPermissionMapper {

    /**
     * Effective permission codes for a user:
     *   (role_perms ∪ direct_grants) − direct_denies
     * Only active rows considered (roles/permissions/user_permissions del_flag=0).
     */
    List<String> findEffectivePermissions(Long userId);

    /** Active role codes for this user. */
    List<String> findRoleCodes(Long userId);

    /** Permission codes inherited from roles only (no direct grants/denies). */
    List<String> findInheritedPermissions(Long userId);

    /** Direct GRANT rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findGrantsByUserId(Long userId);

    /** Direct DENY rows for this user, with joined permission_code. */
    List<UserPermissionEntryRow> findDeniesByUserId(Long userId);

    @Data
    class UserPermissionEntryRow {
        private Long userPermissionId;
        private String permissionCode;
        private Date createdAt;
        private Long createdBy;
    }
}
```

- [ ] **Step 5: Extend `CustomUserPermissionMapper.xml`**

Replace the entire file with:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper">

    <resultMap id="userPermissionEntryRow"
               type="jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper$UserPermissionEntryRow">
        <id     column="user_permission_id" jdbcType="BIGINT"    property="userPermissionId"/>
        <result column="permission_code"    jdbcType="VARCHAR"   property="permissionCode"/>
        <result column="created_at"         jdbcType="TIMESTAMP" property="createdAt"/>
        <result column="created_by"         jdbcType="BIGINT"    property="createdBy"/>
    </resultMap>

    <select id="findEffectivePermissions" resultType="java.lang.String" parameterType="java.lang.Long">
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

    <select id="findRoleCodes" resultType="java.lang.String" parameterType="java.lang.Long">
        SELECT r.role_code
          FROM user_roles ur
          JOIN roles r ON r.role_id = ur.role_id AND r.del_flag = 0
         WHERE ur.user_id = #{userId}
    </select>

    <select id="findInheritedPermissions" resultType="java.lang.String" parameterType="java.lang.Long">
        SELECT DISTINCT p.permission_code
          FROM user_roles ur
          JOIN role_permissions rp ON rp.role_id = ur.role_id
          JOIN permissions p ON p.permission_id = rp.permission_id AND p.del_flag = 0
         WHERE ur.user_id = #{userId}
    </select>

    <select id="findGrantsByUserId" resultMap="userPermissionEntryRow" parameterType="java.lang.Long">
        SELECT up.user_permission_id, p.permission_code, up.created_at, up.created_by
          FROM user_permissions up
          JOIN permissions p ON p.permission_id = up.permission_id
         WHERE up.user_id = #{userId}
           AND up.effect = 'GRANT'
           AND up.del_flag = 0
         ORDER BY up.created_at
    </select>

    <select id="findDeniesByUserId" resultMap="userPermissionEntryRow" parameterType="java.lang.Long">
        SELECT up.user_permission_id, p.permission_code, up.created_at, up.created_by
          FROM user_permissions up
          JOIN permissions p ON p.permission_id = up.permission_id
         WHERE up.user_id = #{userId}
           AND up.effect = 'DENY'
           AND up.del_flag = 0
         ORDER BY up.created_at
    </select>
</mapper>
```

- [ ] **Step 6: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -10
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 7: Run effective-permissions tests (existing — should stay green)**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest=EffectivePermissionsIntegrationTest 2>&1 | tail -15
```

Expected: 8/8 green. (Existing `findEffectivePermissions` semantics preserved exactly.)

- [ ] **Step 8: Run full test suite — must stay green**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -10
```

Expected: 44/44 green.

- [ ] **Step 9: Commit**

```bash
git add business/business-interface/src/main/java/jp/co/htkk/business/service/admin/model/RoutePermissionWithCode.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomRoutePermissionMapper.xml \
        persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.java \
        persistence/src/main/java/jp/co/htkk/persistence/dao/custom/CustomUserPermissionMapper.xml

git commit -m "feat(persistence): add CustomRoutePermissionMapper + extend CustomUserPermissionMapper

CustomRoutePermissionMapper: list/get with permission_code joined.
CustomUserPermissionMapper: 4 new queries for UserPermissionView aggregation
(roles, inherited perms, direct grants, direct denies).
RoutePermissionWithCode projection in business-interface model package.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task 3: DTO reorganization

**Goal:** Delete `dto/admin/rbac/` (6 files), create 11 new DTOs under `dto/admin/route_permission/{request,dxo,response}/` and `dto/admin/user_permission/{request,dxo,response}/` matching the canonical `dto/admin/user/` shape. **Single commit.**

The new DTOs are NOT YET WIRED into controllers (Task 4 does that). They compile against existing imports of `RoutePermissionWithCode` and `CustomUserPermissionMapper.UserPermissionEntryRow`.

**Files (delete):**
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionResponse.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/RoutePermissionListResponse.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionEntry.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/rbac/UserPermissionView.java`

(Also delete `UserPermissionEntryResponse.java` if it exists in `rbac/` — P2T10 implementer mentioned creating one. Verify with `ls dto/src/main/java/jp/co/htkk/dto/admin/rbac/`.)

**Files (create):** Per File Plan section above.

- [ ] **Step 0: Verify the rbac folder contents**

```bash
ls dto/src/main/java/jp/co/htkk/dto/admin/rbac/
```

Note any extra files beyond the 6 listed (e.g., `UserPermissionEntryResponse`, `RoutePermissionListResponse` from prior commits). Delete those too in Step 11.

- [ ] **Step 1: Create `RoutePermissionCreateRequest`**

```java
package jp.co.htkk.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.common.REQUEST;
import jp.co.htkk.framework.validation.ValidationPatterns;
import jp.co.htkk.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class RoutePermissionCreateRequest extends REQUEST {

    @Schema(description = "HTTP method or wildcard", example = "GET")
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.HTTP_METHOD)
    private String httpMethod;

    @Schema(description = "Ant path pattern", example = "/admin/users/**")
    @RequiredNotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.ABSOLUTE_PATH)
    private String pathPattern;

    @Schema(description = "Permission code", example = "USER_READ")
    @RequiredNotBlank
    private String permissionCode;

    @Override
    public RoutePermissionCreateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionCreateDxo dxo = new RoutePermissionCreateDxo();
        dxo.setHttpMethod(this.httpMethod);
        dxo.setPathPattern(this.pathPattern);
        dxo.setPermissionCode(this.permissionCode);
        return dxo;
    }
}
```

- [ ] **Step 2: Create `RoutePermissionUpdateRequest`**

Same shape as Create but with an `id` field carried through (set by controller from `@PathVariable`):

```java
package jp.co.htkk.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import jp.co.htkk.dto.common.REQUEST;
import jp.co.htkk.framework.validation.ValidationPatterns;
import jp.co.htkk.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class RoutePermissionUpdateRequest extends REQUEST {

    /** Set by controller from @PathVariable, not from JSON body. */
    private Long routeId;

    @Schema(example = "GET")
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.HTTP_METHOD)
    private String httpMethod;

    @Schema(example = "/admin/users/**")
    @RequiredNotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.ABSOLUTE_PATH)
    private String pathPattern;

    @Schema(example = "USER_READ")
    @RequiredNotBlank
    private String permissionCode;

    @Override
    public RoutePermissionUpdateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionUpdateDxo dxo = new RoutePermissionUpdateDxo();
        dxo.setRouteId(this.routeId);
        dxo.setHttpMethod(this.httpMethod);
        dxo.setPathPattern(this.pathPattern);
        dxo.setPermissionCode(this.permissionCode);
        return dxo;
    }
}
```

- [ ] **Step 3: Create `RoutePermissionCreateDxo`**

```java
package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.framework.enums.EDeleteFlag;
import lombok.Data;

@Data
public class RoutePermissionCreateDxo extends DXO {
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;

    /** Build the entity; AuditInterceptor fills created_by/at from LoginInfo ThreadLocal. */
    public RoutePermission toEntity(Long permissionId) {
        RoutePermission e = new RoutePermission();
        e.setHttpMethod(httpMethod);
        e.setPathPattern(pathPattern);
        e.setPermissionId(permissionId);
        e.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return e;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

- [ ] **Step 4: Create `RoutePermissionUpdateDxo`**

```java
package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
import lombok.Data;

@Data
public class RoutePermissionUpdateDxo extends DXO {
    private Long routeId;
    private String httpMethod;
    private String pathPattern;
    private String permissionCode;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

- [ ] **Step 5: Create `RoutePermissionResponse`**

```java
package jp.co.htkk.dto.admin.route_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.dto.common.RESPONSE;
import lombok.Data;

import java.util.Date;

@Data
public class RoutePermissionResponse extends RESPONSE {

    @JsonProperty("data")
    private RoutePermissionData data;

    public static RoutePermissionResponse of(RoutePermissionWithCode row) {
        RoutePermissionResponse r = new RoutePermissionResponse();
        r.setData(RoutePermissionData.of(row));
        return r;
    }

    @Schema(name = "RoutePermissionResponse.Data")
    @Data
    public static class RoutePermissionData {
        private Long routeId;
        private String httpMethod;
        private String pathPattern;
        private String permissionCode;
        private Date createdAt;
        private Date updatedAt;

        public static RoutePermissionData of(RoutePermissionWithCode row) {
            RoutePermissionData d = new RoutePermissionData();
            d.setRouteId(row.getRouteId());
            d.setHttpMethod(row.getHttpMethod());
            d.setPathPattern(row.getPathPattern());
            d.setPermissionCode(row.getPermissionCode());
            d.setCreatedAt(row.getCreatedAt());
            d.setUpdatedAt(row.getUpdatedAt());
            return d;
        }
    }
}
```

- [ ] **Step 6: Create `RoutePermissionListResponse`**

```java
package jp.co.htkk.dto.admin.route_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.dto.common.PageMeta;
import jp.co.htkk.dto.common.RESPONSE;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class RoutePermissionListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<RoutePermissionResponse.RoutePermissionData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static RoutePermissionListResponse of(Page<RoutePermissionWithCode> page) {
        RoutePermissionListResponse r = new RoutePermissionListResponse();
        r.setData(page.getResult().stream()
                .map(RoutePermissionResponse.RoutePermissionData::of)
                .collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }
}
```

- [ ] **Step 7: Create `UserPermissionAddRequest`**

```java
package jp.co.htkk.dto.admin.user_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jp.co.htkk.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import jp.co.htkk.dto.common.REQUEST;
import jp.co.htkk.framework.validation.ValidationPatterns;
import jp.co.htkk.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class UserPermissionAddRequest extends REQUEST {

    /** Set by controller from @PathVariable, not from JSON body. */
    private Long userId;

    @Schema(example = "USER_WRITE")
    @RequiredNotBlank
    private String permissionCode;

    @Schema(example = "GRANT", allowableValues = {"GRANT", "DENY"})
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.GRANT_OR_DENY)
    private String effect;

    @Override
    public UserPermissionAddDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UserPermissionAddDxo dxo = new UserPermissionAddDxo();
        dxo.setUserId(this.userId);
        dxo.setPermissionCode(this.permissionCode);
        dxo.setEffect(this.effect);
        return dxo;
    }
}
```

- [ ] **Step 8: Create `UserPermissionAddDxo`**

```java
package jp.co.htkk.dto.admin.user_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.framework.enums.EDeleteFlag;
import lombok.Data;

@Data
public class UserPermissionAddDxo extends DXO {
    private Long userId;
    private String permissionCode;
    private String effect;

    public UserPermission toEntity(Long permissionId) {
        UserPermission e = new UserPermission();
        e.setUserId(userId);
        e.setPermissionId(permissionId);
        e.setEffect(effect);
        e.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return e;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

- [ ] **Step 9: Create `UserPermissionEntryResponse`**

```java
package jp.co.htkk.dto.admin.user_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.dto.common.RESPONSE;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper.UserPermissionEntryRow;
import lombok.Data;

import java.util.Date;

@Data
public class UserPermissionEntryResponse extends RESPONSE {

    @JsonProperty("data")
    private UserPermissionEntryData data;

    public static UserPermissionEntryResponse of(UserPermission entity, String permissionCode) {
        UserPermissionEntryResponse r = new UserPermissionEntryResponse();
        r.setData(UserPermissionEntryData.of(entity, permissionCode));
        return r;
    }

    public static UserPermissionEntryResponse of(UserPermissionEntryRow row) {
        UserPermissionEntryResponse r = new UserPermissionEntryResponse();
        r.setData(UserPermissionEntryData.of(row));
        return r;
    }

    @Schema(name = "UserPermissionEntryResponse.Data")
    @Data
    public static class UserPermissionEntryData {
        private Long id;
        private String permissionCode;
        private Date createdAt;
        private Long createdBy;

        public static UserPermissionEntryData of(UserPermission entity, String permissionCode) {
            UserPermissionEntryData d = new UserPermissionEntryData();
            d.setId(entity.getUserPermissionId());
            d.setPermissionCode(permissionCode);
            d.setCreatedAt(entity.getCreatedAt());
            d.setCreatedBy(entity.getCreatedBy());
            return d;
        }

        public static UserPermissionEntryData of(UserPermissionEntryRow row) {
            UserPermissionEntryData d = new UserPermissionEntryData();
            d.setId(row.getUserPermissionId());
            d.setPermissionCode(row.getPermissionCode());
            d.setCreatedAt(row.getCreatedAt());
            d.setCreatedBy(row.getCreatedBy());
            return d;
        }
    }
}
```

- [ ] **Step 10: Create `UserPermissionViewResponse`**

```java
package jp.co.htkk.dto.admin.user_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.dto.common.RESPONSE;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class UserPermissionViewResponse extends RESPONSE {

    @JsonProperty("data")
    private UserPermissionViewData data;

    public static UserPermissionViewResponse of(
            Long userId,
            String username,
            List<String> roles,
            List<String> inheritedPermissions,
            List<UserPermissionEntryResponse.UserPermissionEntryData> directGrants,
            List<UserPermissionEntryResponse.UserPermissionEntryData> directDenies,
            List<String> effectivePermissions) {
        UserPermissionViewResponse r = new UserPermissionViewResponse();
        UserPermissionViewData d = new UserPermissionViewData();
        d.setUserId(userId);
        d.setUsername(username);
        d.setRoles(roles);
        d.setInheritedPermissions(inheritedPermissions);
        d.setDirectGrants(directGrants);
        d.setDirectDenies(directDenies);
        d.setEffectivePermissions(effectivePermissions);
        r.setData(d);
        return r;
    }

    @Schema(name = "UserPermissionViewResponse.Data")
    @Data
    public static class UserPermissionViewData {
        private Long userId;
        private String username;
        private List<String> roles;
        private List<String> inheritedPermissions;
        private List<UserPermissionEntryResponse.UserPermissionEntryData> directGrants;
        private List<UserPermissionEntryResponse.UserPermissionEntryData> directDenies;
        private List<String> effectivePermissions;
    }
}
```

- [ ] **Step 11: Delete the `dto/admin/rbac/` folder**

```bash
rm -rf dto/src/main/java/jp/co/htkk/dto/admin/rbac/
```

(Removes all old RBAC DTOs in one swoop, including any extras the P2 implementers added.)

- [ ] **Step 12: Compile — EXPECTED to FAIL with "cannot find symbol"**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -25
```

Expected: BUILD FAILURE in `application/api` referencing classes from `dto.admin.rbac.*` (controllers + service impls + tests still import them). This is INTENTIONAL — Task 4 fixes by rewriting controllers + moving service impls; Task 4 also adapts the tests. Do NOT try to fix compile errors here.

- [ ] **Step 13: Commit (even though compile is red — Task 4 follows immediately)**

The plan deliberately commits the DTO move as its own atomic step for clean history. The next commit (Task 4) restores green.

```bash
git status --short
git add dto/src/main/java/jp/co/htkk/dto/admin/route_permission \
        dto/src/main/java/jp/co/htkk/dto/admin/user_permission
git add -u dto/src/main/java/jp/co/htkk/dto/admin/rbac  # captures deletions

git commit -m "refactor(dto): reorganize rbac DTOs into route_permission and user_permission with request/dxo/response split

Compile breaks at this commit because controllers + service impls + tests still
import the deleted classes; Task 4 atomically restores green by rewriting them.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task 4: Atomic swap — service layer move + controller rewrite + endpoint.yml + test adapt

**Goal:** This is the spec's "T4+T5+T6 atomic commit". Moves services from `application/api` to `business/business-{interface,implementation}`, rewrites both controllers to follow the canonical `UserController` pattern, extends `endpoint.yml`, and updates integration tests for the new response shapes/paths. **Single large commit.**

**Files (delete):**
- `application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java`
- `application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java`

**Files (create — business module):**
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java`
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserPermissionService.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserPermissionServiceImpl.java`

**Files (modify):**
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java` (rewrite)
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java` (rewrite)
- `application/api/src/main/resources/endpoint.yml` (extend)
- `application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java` (adapt)
- `application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java` (adapt)

- [ ] **Step 1: Delete old service files (currently in wrong module)**

```bash
rm -f application/api/src/main/java/jp/co/htkk/api/service/admin/RoutePermissionService.java \
      application/api/src/main/java/jp/co/htkk/api/service/admin/UserPermissionService.java
```

Also remove the empty parent directory if it becomes empty:

```bash
rmdir application/api/src/main/java/jp/co/htkk/api/service/admin 2>/dev/null || true
rmdir application/api/src/main/java/jp/co/htkk/api/service 2>/dev/null || true
```

- [ ] **Step 2: Create `RoutePermissionService` interface**

```java
package jp.co.htkk.business.service.admin;

import com.github.pagehelper.Page;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;

public interface RoutePermissionService {

    Page<RoutePermissionWithCode> listRoutePermissions(String methodFilter, String pathLike, int pageNum, int pageSize);

    RoutePermissionWithCode getRoutePermission(Long routeId);

    RoutePermissionWithCode createRoutePermission(RoutePermissionCreateDxo dxo);

    RoutePermissionWithCode updateRoutePermission(RoutePermissionUpdateDxo dxo);

    void deleteRoutePermission(Long routeId);
}
```

- [ ] **Step 3: Create `UserPermissionService` interface**

```java
package jp.co.htkk.business.service.admin;

import jp.co.htkk.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper.UserPermissionEntryRow;

import java.util.List;

public interface UserPermissionService {

    /** Aggregate view: roles, inherited perms, direct grants/denies, effective set. */
    UserPermissionView viewUserPermissions(Long userId);

    /** Add a GRANT or DENY direct user permission. Returns the inserted row. */
    UserPermission addUserPermission(UserPermissionAddDxo dxo);

    /** Soft-delete a user permission row (by user_permission_id, scoped to userId). */
    void deleteUserPermission(Long userId, Long userPermissionId);

    /** Aggregate view payload returned by viewUserPermissions. */
    final class UserPermissionView {
        public final Long userId;
        public final String username;
        public final List<String> roles;
        public final List<String> inheritedPermissions;
        public final List<UserPermissionEntryRow> directGrants;
        public final List<UserPermissionEntryRow> directDenies;
        public final List<String> effectivePermissions;

        public UserPermissionView(Long userId, String username, List<String> roles,
                                  List<String> inheritedPermissions,
                                  List<UserPermissionEntryRow> directGrants,
                                  List<UserPermissionEntryRow> directDenies,
                                  List<String> effectivePermissions) {
            this.userId = userId;
            this.username = username;
            this.roles = roles;
            this.inheritedPermissions = inheritedPermissions;
            this.directGrants = directGrants;
            this.directDenies = directDenies;
            this.effectivePermissions = effectivePermissions;
        }
    }
}
```

- [ ] **Step 4: Create `RoutePermissionServiceImpl`**

```java
package jp.co.htkk.business.service.impl.admin;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import jp.co.htkk.business.service.AbstractBaseService;
import jp.co.htkk.business.service.admin.RoutePermissionService;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import jp.co.htkk.entity.generator.Permission;
import jp.co.htkk.entity.generator.PermissionCriteria;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.entity.generator.RoutePermissionCriteria;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.persistence.dao.custom.CustomRoutePermissionMapper;
import jp.co.htkk.persistence.dao.generator.PermissionMapper;
import jp.co.htkk.persistence.dao.generator.RoutePermissionMapper;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.AntPathMatcher;

import java.util.List;

@Service
@AllArgsConstructor
public class RoutePermissionServiceImpl extends AbstractBaseService implements RoutePermissionService {

    private final RoutePermissionMapper routePermissionMapper;
    private final CustomRoutePermissionMapper customRoutePermissionMapper;
    private final PermissionMapper permissionMapper;
    private final RoutePermissionPolicy policy;
    private final AntPathMatcher matcher = new AntPathMatcher();

    @Override
    public Page<RoutePermissionWithCode> listRoutePermissions(String methodFilter, String pathLike, int pageNum, int pageSize) {
        return PageHelper.startPage(pageNum, pageSize)
                .doSelectPage(() -> customRoutePermissionMapper.findAllWithPermissionCode(methodFilter, pathLike));
    }

    @Override
    public RoutePermissionWithCode getRoutePermission(Long routeId) {
        RoutePermissionWithCode row = customRoutePermissionMapper.findOneWithPermissionCode(routeId);
        if (row == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + routeId);
        }
        return row;
    }

    @Override
    @Transactional
    public RoutePermissionWithCode createRoutePermission(RoutePermissionCreateDxo dxo) {
        validatePattern(dxo.getPathPattern());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoConflict(dxo.getHttpMethod(), dxo.getPathPattern(), null);

        RoutePermission entity = dxo.toEntity(permId);
        routePermissionMapper.insertSelective(entity);
        policy.refresh();
        return customRoutePermissionMapper.findOneWithPermissionCode(entity.getRouteId());
    }

    @Override
    @Transactional
    public RoutePermissionWithCode updateRoutePermission(RoutePermissionUpdateDxo dxo) {
        validatePattern(dxo.getPathPattern());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoConflict(dxo.getHttpMethod(), dxo.getPathPattern(), dxo.getRouteId());

        RoutePermission existing = routePermissionMapper.selectByPrimaryKey(dxo.getRouteId());
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + dxo.getRouteId());
        }
        existing.setHttpMethod(dxo.getHttpMethod());
        existing.setPathPattern(dxo.getPathPattern());
        existing.setPermissionId(permId);
        routePermissionMapper.updateByPrimaryKey(existing);
        policy.refresh();
        return customRoutePermissionMapper.findOneWithPermissionCode(dxo.getRouteId());
    }

    @Override
    @Transactional
    public void deleteRoutePermission(Long routeId) {
        RoutePermission existing = routePermissionMapper.selectByPrimaryKey(routeId);
        if (existing == null || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Route permission not found: " + routeId);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        routePermissionMapper.updateByPrimaryKey(existing);
        policy.refresh();
    }

    private void validatePattern(String pattern) {
        try {
            matcher.match(pattern, "/probe");
        } catch (Exception e) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Invalid path pattern: " + pattern);
        }
    }

    private Long resolvePermissionId(String code) {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria()
                .andPermissionCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Permission p = permissionMapper.selectOneByExample(c);
        if (p == null) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Unknown permission_code: " + code);
        }
        return p.getPermissionId();
    }

    private void ensureNoConflict(String method, String pattern, Long excludeId) {
        RoutePermissionCriteria c = new RoutePermissionCriteria();
        c.createCriteria()
                .andHttpMethodEqualTo(method)
                .andPathPatternEqualTo(pattern)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        List<RoutePermission> existing = routePermissionMapper.selectByExample(c);
        for (RoutePermission rp : existing) {
            if (excludeId != null && rp.getRouteId().equals(excludeId)) continue;
            throw new ServiceException(HttpStatus.CONFLICT, "Route already exists: " + method + " " + pattern);
        }
    }
}
```

Note: `EDeleteFlag.NOT_DELETED.getCode()` returns `short` (primitive, from `@Getter` on `public final short code`); entity's `getDelFlag()` returns `Short` (boxed). Use `!=` (Short auto-unboxes). `del_flag` is NOT NULL in DB so no NPE risk.

- [ ] **Step 5: Create `UserPermissionServiceImpl`**

```java
package jp.co.htkk.business.service.impl.admin;

import jp.co.htkk.business.service.AbstractBaseService;
import jp.co.htkk.business.service.admin.UserPermissionService;
import jp.co.htkk.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import jp.co.htkk.entity.generator.Permission;
import jp.co.htkk.entity.generator.PermissionCriteria;
import jp.co.htkk.entity.generator.User;
import jp.co.htkk.entity.generator.UserCriteria;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.entity.generator.UserPermissionCriteria;
import jp.co.htkk.framework.enums.EDeleteFlag;
import jp.co.htkk.framework.enums.EPermissionCode;
import jp.co.htkk.framework.enums.EUserPermissionEffect;
import jp.co.htkk.framework.exception.type.ServiceException;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper;
import jp.co.htkk.persistence.dao.generator.PermissionMapper;
import jp.co.htkk.persistence.dao.generator.UserMapper;
import jp.co.htkk.persistence.dao.generator.UserPermissionMapper;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
import jp.co.htkk.security.web.LoginInfo;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class UserPermissionServiceImpl extends AbstractBaseService implements UserPermissionService {

    private final UserMapper userMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final PermissionMapper permissionMapper;
    private final CustomUserPermissionMapper customUserPermissionMapper;
    private final EffectiveAuthorityResolver resolver;

    @Override
    public UserPermissionView viewUserPermissions(Long userId) {
        User user = findActiveUser(userId);

        List<String> roles = customUserPermissionMapper.findRoleCodes(userId);
        List<String> inherited = customUserPermissionMapper.findInheritedPermissions(userId);
        List<CustomUserPermissionMapper.UserPermissionEntryRow> grants =
                customUserPermissionMapper.findGrantsByUserId(userId);
        List<CustomUserPermissionMapper.UserPermissionEntryRow> denies =
                customUserPermissionMapper.findDeniesByUserId(userId);
        List<String> effective = customUserPermissionMapper.findEffectivePermissions(userId);

        return new UserPermissionView(
                user.getUserId(), user.getUsername(),
                roles, inherited, grants, denies, effective);
    }

    @Override
    @Transactional
    public UserPermission addUserPermission(UserPermissionAddDxo dxo) {
        Long currentUid = LoginInfo.fromContext().getUid();

        // Self-lock guard: cannot DENY RBAC_MANAGE on yourself
        if (dxo.getUserId().equals(currentUid)
                && EPermissionCode.RBAC_MANAGE.getCode().equals(dxo.getPermissionCode())
                && EUserPermissionEffect.DENY.getCode().equals(dxo.getEffect())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST,
                    "Cannot DENY RBAC_MANAGE on yourself");
        }

        findActiveUser(dxo.getUserId());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoActiveDuplicate(dxo.getUserId(), permId);

        UserPermission entity = dxo.toEntity(permId);
        userPermissionMapper.insertSelective(entity);
        resolver.invalidate(dxo.getUserId());
        return entity;
    }

    @Override
    @Transactional
    public void deleteUserPermission(Long userId, Long userPermissionId) {
        UserPermission existing = userPermissionMapper.selectByPrimaryKey(userPermissionId);
        if (existing == null
                || !existing.getUserId().equals(userId)
                || existing.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User permission not found: " + userPermissionId);
        }
        existing.setDelFlag(EDeleteFlag.DELETED.getCode());
        userPermissionMapper.updateByPrimaryKey(existing);
        resolver.invalidate(userId);
    }

    private User findActiveUser(Long userId) {
        UserCriteria c = new UserCriteria();
        c.createCriteria()
                .andUserIdEqualTo(userId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        User user = userMapper.selectOneByExample(c);
        if (user == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        return user;
    }

    private Long resolvePermissionId(String code) {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria()
                .andPermissionCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Permission p = permissionMapper.selectOneByExample(c);
        if (p == null) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Unknown permission_code: " + code);
        }
        return p.getPermissionId();
    }

    private void ensureNoActiveDuplicate(Long userId, Long permissionId) {
        UserPermissionCriteria c = new UserPermissionCriteria();
        c.createCriteria()
                .andUserIdEqualTo(userId)
                .andPermissionIdEqualTo(permissionId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        long count = userPermissionMapper.countByExample(c);
        if (count > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Permission already granted/denied");
        }
    }
}
```

**Note** on `LoginInfo` import: confirm the package by reading `security/core/src/main/java/jp/co/htkk/security/web/LoginInfo.java`. Earlier reports said `jp.co.htkk.framework.security.model.LoginInfo` — verify before this step. Adjust the import line if needed.

- [ ] **Step 6: Extend `endpoint.yml`**

Open `application/api/src/main/resources/endpoint.yml`. Replace with:

```yaml
endpoint:
  admin:
    user:
      create: /admin/users
      getById: /admin/users/{userId}
      list: /admin/users
    route_permission:
      list:     /admin/route-permissions
      getById:  /admin/route-permissions/{routeId}
      create:   /admin/route-permissions
      update:   /admin/route-permissions/{routeId}
      delete:   /admin/route-permissions/{routeId}
    user_permission:
      view:   /admin/users/{userId}/permissions
      add:    /admin/users/{userId}/permissions
      delete: /admin/users/{userId}/permissions/{userPermissionId}
```

- [ ] **Step 7: Rewrite `RoutePermissionController`**

```java
package jp.co.htkk.api.controller.admin;

import com.github.pagehelper.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jp.co.htkk.api.controller.AbstractBaseController;
import jp.co.htkk.business.service.admin.RoutePermissionService;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.dto.admin.route_permission.request.RoutePermissionCreateRequest;
import jp.co.htkk.dto.admin.route_permission.request.RoutePermissionUpdateRequest;
import jp.co.htkk.dto.admin.route_permission.response.RoutePermissionListResponse;
import jp.co.htkk.dto.admin.route_permission.response.RoutePermissionResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "RoutePermissionController", description = "Admin RBAC: route → permission CRUD")
@RestController
@AllArgsConstructor
public class RoutePermissionController extends AbstractBaseController {

    private final RoutePermissionService service;

    @Operation(summary = "List route permissions")
    @GetMapping(value = "${endpoint.admin.route_permission.list}")
    public ResponseEntity<RoutePermissionListResponse> list(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(value = "method", required = false) String method,
            @RequestParam(value = "pathLike", required = false) String pathLike) {
        Page<RoutePermissionWithCode> page = service.listRoutePermissions(method, pathLike, pageNum, pageSize);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionListResponse.of(page));
    }

    @Operation(summary = "Get a route permission by id")
    @GetMapping(value = "${endpoint.admin.route_permission.getById}")
    public ResponseEntity<RoutePermissionResponse> getById(@PathVariable("routeId") Long routeId) {
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(service.getRoutePermission(routeId)));
    }

    @Operation(summary = "Create a route permission")
    @PostMapping(value = "${endpoint.admin.route_permission.create}")
    public ResponseEntity<RoutePermissionResponse> create(
            @Valid @RequestBody RoutePermissionCreateRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        RoutePermissionWithCode created =
                (RoutePermissionWithCode) bindingResultWithValidate(bindingResult, request, service::createRoutePermission);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(created));
    }

    @Operation(summary = "Update a route permission")
    @PutMapping(value = "${endpoint.admin.route_permission.update}")
    public ResponseEntity<RoutePermissionResponse> update(
            @PathVariable("routeId") Long routeId,
            @Valid @RequestBody RoutePermissionUpdateRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setRouteId(routeId);
        RoutePermissionWithCode updated =
                (RoutePermissionWithCode) bindingResultWithValidate(bindingResult, request, service::updateRoutePermission);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(updated));
    }

    @Operation(summary = "Soft-delete a route permission")
    @DeleteMapping(value = "${endpoint.admin.route_permission.delete}")
    public ResponseEntity<Void> delete(@PathVariable("routeId") Long routeId) {
        service.deleteRoutePermission(routeId);
        return ResponseEntity.noContent().build();
    }
}
```

- [ ] **Step 8: Rewrite `UserPermissionController`**

```java
package jp.co.htkk.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jp.co.htkk.api.controller.AbstractBaseController;
import jp.co.htkk.business.service.admin.UserPermissionService;
import jp.co.htkk.business.service.admin.UserPermissionService.UserPermissionView;
import jp.co.htkk.dto.admin.user_permission.request.UserPermissionAddRequest;
import jp.co.htkk.dto.admin.user_permission.response.UserPermissionEntryResponse;
import jp.co.htkk.dto.admin.user_permission.response.UserPermissionViewResponse;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.persistence.dao.custom.CustomUserPermissionMapper.UserPermissionEntryRow;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "UserPermissionController", description = "Admin RBAC: user direct GRANT/DENY override CRUD")
@RestController
@AllArgsConstructor
public class UserPermissionController extends AbstractBaseController {

    private final UserPermissionService service;

    @Operation(summary = "View user's permission breakdown (roles, inherited, direct grants/denies, effective)")
    @GetMapping(value = "${endpoint.admin.user_permission.view}")
    public ResponseEntity<UserPermissionViewResponse> view(@PathVariable("userId") Long userId) {
        UserPermissionView v = service.viewUserPermissions(userId);
        List<UserPermissionEntryResponse.UserPermissionEntryData> grants = v.directGrants.stream()
                .map(UserPermissionEntryResponse.UserPermissionEntryData::of)
                .collect(Collectors.toList());
        List<UserPermissionEntryResponse.UserPermissionEntryData> denies = v.directDenies.stream()
                .map(UserPermissionEntryResponse.UserPermissionEntryData::of)
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.OK).body(
                UserPermissionViewResponse.of(
                        v.userId, v.username, v.roles, v.inheritedPermissions,
                        grants, denies, v.effectivePermissions));
    }

    @Operation(summary = "Add a direct GRANT or DENY for a user")
    @PostMapping(value = "${endpoint.admin.user_permission.add}")
    public ResponseEntity<UserPermissionEntryResponse> add(
            @PathVariable("userId") Long userId,
            @Valid @RequestBody UserPermissionAddRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setUserId(userId);
        UserPermission created =
                (UserPermission) bindingResultWithValidate(bindingResult, request, service::addUserPermission);
        return ResponseEntity.status(HttpStatus.OK).body(
                UserPermissionEntryResponse.of(created, request.getPermissionCode()));
    }

    @Operation(summary = "Soft-delete a direct user permission row")
    @DeleteMapping(value = "${endpoint.admin.user_permission.delete}")
    public ResponseEntity<Void> delete(
            @PathVariable("userId") Long userId,
            @PathVariable("userPermissionId") Long userPermissionId) {
        service.deleteUserPermission(userId, userPermissionId);
        return ResponseEntity.noContent().build();
    }
}
```

- [ ] **Step 9: Adapt `RoutePermissionControllerIntegrationTest`**

The test exists already from P2T9. Update it to assert the new wrapper shape and use the new path (`{routeId}` instead of `{id}`):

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
                .andExpect(status().isOk())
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
                .andExpect(status().isOk());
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

Note: POST returns 200 (not 201) because the canonical `UserController.create` returns 200; we follow the canonical.

- [ ] **Step 10: Adapt `UserPermissionControllerIntegrationTest`**

```java
package jp.co.htkk.api.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import jp.co.htkk.security.port.EffectiveAuthorityResolver;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserPermissionControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EffectiveAuthorityResolver resolver;

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM user_permissions");
        resolver.invalidateAll();
    }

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
                .andExpect(status().isOk());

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
                .andExpect(status().isOk());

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
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateActiveEntry_returns409() throws Exception {
        String token = adminToken();
        String body = "{\"permissionCode\":\"USER_WRITE\",\"effect\":\"GRANT\"}";
        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mockMvc.perform(post("/admin/users/2/permissions").servletPath("/admin/users/2/permissions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
    }
}
```

- [ ] **Step 11: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -15
```

Expected: `BUILD SUCCESS`. If failures occur about `LoginInfo` import location — fix in `UserPermissionServiceImpl.java` (likely `jp.co.htkk.framework.security.model.LoginInfo` per P2T10 implementer's NOTES).

- [ ] **Step 12: Run full test suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -20
```

Expected: 44/44 green (same count as before — RBAC tests rebadged to new shape, behaviour preserved).

If RED, debug:
- 404/wrong path — check `endpoint.yml` keys + controller `@PostMapping(value="${endpoint...}")`.
- 200/wrong JSON shape — check `$.data.X` paths in test vs `XxxResponse.of` factory.
- 500 with `LoginInfo not found` — wrong import; verify.

- [ ] **Step 13: Commit (atomic — restores green)**

```bash
git status --short
git add business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java \
        business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserPermissionService.java \
        business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java \
        business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserPermissionServiceImpl.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/UserPermissionController.java \
        application/api/src/main/resources/endpoint.yml \
        application/api/src/test/java/jp/co/htkk/api/controller/admin/RoutePermissionControllerIntegrationTest.java \
        application/api/src/test/java/jp/co/htkk/api/controller/admin/UserPermissionControllerIntegrationTest.java
git add -u application/api/src/main/java/jp/co/htkk/api/service  # captures deletions

git commit -m "refactor(business,api): move RBAC services to business module + rewrite controllers per Feature CRUD pattern

- Services moved from application/api/.../api/service/admin to
  business/business-{interface,implementation}/.../service/{,impl}/admin
- Both controllers rewritten: extends AbstractBaseController, @Tag/@Operation,
  paths via endpoint.yml SpEL, bindingResultWithValidate REQUEST→DXO flow
- endpoint.yml extended with route_permission.* and user_permission.*
- UserPermissionServiceImpl: self-lock guard reads LoginInfo.fromContext()
  inside impl (matches AuditInterceptor precedent)
- Service impls use generated XxxMapper + XxxCriteria + EDeleteFlag enum;
  CustomRoutePermissionMapper handles the join for list/get
- Integration tests adapted to new wrapper shape ($.data.*) and new routeId
  path variable

Restores green after Task 3's intentional broken DTO move.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task 5: Refactor `RoutePermissionPolicyImpl` adapter — swap `JdbcTemplate` for mapper

**Goal:** Adapter at `application/api/.../security/adapter/RoutePermissionPolicyImpl.java` currently uses `JdbcTemplate` + raw SQL. Replace with `CustomRoutePermissionMapper.findAllWithPermissionCode(null, null)`. Adapter location does NOT change (per spec §3 — security infrastructure, not business). **Single commit.**

**Files:**
- Modify: `application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java`

- [ ] **Step 1: Read current implementation to confirm exact signature**

```bash
cat application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java
```

Note the constructor injection style (Lombok `@RequiredArgsConstructor` per P2T5), `@Scheduled` config key (`refresh-interval-seconds`), and `RouteEntry` record name. We preserve all of these.

- [ ] **Step 2: Rewrite the adapter**

Replace the file contents with:

```java
package jp.co.htkk.api.security.adapter;

import jakarta.annotation.PostConstruct;
import jp.co.htkk.business.service.admin.model.RoutePermissionWithCode;
import jp.co.htkk.framework.constants.HttpMethods;
import jp.co.htkk.persistence.dao.custom.CustomRoutePermissionMapper;
import jp.co.htkk.security.port.RoutePermissionPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoutePermissionPolicyImpl implements RoutePermissionPolicy {

    private final CustomRoutePermissionMapper customRoutePermissionMapper;
    private final AntPathMatcher matcher = new AntPathMatcher();

    private volatile List<RouteEntry> cache = List.of();

    record RouteEntry(String method, String pattern, String permCode) {}

    @PostConstruct
    public void init() { refresh(); }

    @Scheduled(fixedDelayString = "${app.security.route-permissions.refresh-interval-seconds:60}",
               timeUnit = TimeUnit.SECONDS)
    @Override
    public void refresh() {
        try {
            List<RoutePermissionWithCode> rows = customRoutePermissionMapper.findAllWithPermissionCode(null, null);
            List<RouteEntry> fresh = new ArrayList<>(rows.size());
            for (RoutePermissionWithCode row : rows) {
                fresh.add(new RouteEntry(row.getHttpMethod(), row.getPathPattern(), row.getPermissionCode()));
            }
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
        List<RouteEntry> matched = new ArrayList<>();
        for (RouteEntry r : cache) {
            if ((HttpMethods.WILDCARD.equals(r.method) || r.method.equalsIgnoreCase(m))
                    && matcher.match(r.pattern, uri)) {
                matched.add(r);
            }
        }
        if (matched.isEmpty()) return Optional.empty();
        matched.sort((a, b) -> matcher.getPatternComparator(uri).compare(a.pattern, b.pattern));
        return Optional.of(matched.get(0).permCode);
    }
}
```

Changes from the JdbcTemplate version:
- Field `private final JdbcTemplate jdbc;` → `private final CustomRoutePermissionMapper customRoutePermissionMapper;`
- Remove `import org.springframework.jdbc.core.JdbcTemplate;`
- `refresh()` body uses `customRoutePermissionMapper.findAllWithPermissionCode(null, null)` instead of raw SQL
- `requiredPermission` uses `HttpMethods.WILDCARD` constant instead of literal `"*"`

- [ ] **Step 3: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -10
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 4: Run tests — adapter integration tests must still pass**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test \
  -Dtest='RoutePermissionPolicyImplIntegrationTest,RoutePermissionCoverageVerifierIntegrationTest,SecurityIntegrationTest' 2>&1 | tail -15
```

Expected: green (cache loader test, coverage verifier, security chain — all rely on the refresh path).

- [ ] **Step 5: Run full suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -10
```

Expected: 44/44 green.

- [ ] **Step 6: Commit**

```bash
git add application/api/src/main/java/jp/co/htkk/api/security/adapter/RoutePermissionPolicyImpl.java
git commit -m "refactor(api): RoutePermissionPolicyImpl uses CustomRoutePermissionMapper instead of JdbcTemplate

Adapter stays at application/api/.../security/adapter (security infrastructure,
not business). Only DB-access changes: JdbcTemplate + raw SQL replaced by the
custom mapper added in Task 2. HttpMethods.WILDCARD constant replaces literal '*'.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task 6: CLAUDE.md — codify Feature CRUD pattern as durable rule

**Goal:** Append the "Feature CRUD pattern" sub-section into the existing "Coding rules / quy ước" block in `CLAUDE.md`. **Single commit.**

**Files:**
- Modify: `CLAUDE.md`

- [ ] **Step 1: Open `CLAUDE.md` and locate insertion point**

The new sub-section goes **AFTER the "Lombok & style" sub-section** and **BEFORE the "Test" sub-section** in "Coding rules / quy ước". Read both adjacent sections to confirm the heading style (`### Title`) and tone (Vietnamese + English mix, bullet-heavy).

```bash
grep -n '^### ' CLAUDE.md
```

- [ ] **Step 2: Insert the new sub-section**

Use the Edit tool to insert this content between "Lombok & style" and "Test":

```markdown
### Feature CRUD pattern (BẮT BUỘC theo cho mọi feature CRUD mới)

**Canonical reference** (đọc trước khi tạo feature mới):
- Controller: `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java`
- Service interface: `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserService.java`
- Service impl: `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserServiceImpl.java`
- DTO layout: `dto/src/main/java/jp/co/htkk/dto/admin/user/{request,dxo,response}/`

**Mọi feature CRUD mới (`/admin/<entity>`...) PHẢI tuân thủ 10 điểm:**

1. **Module placement**. Service interface ở `business/business-interface/.../service/admin/`; impl ở `business/business-implementation/.../service/impl/admin/` (extends `AbstractBaseService`, `@Service @AllArgsConstructor`); controller ở `application/api/.../api/controller/admin/` (extends `AbstractBaseController`, `@RestController @AllArgsConstructor`). KHÔNG đặt service ở `application/api/.../api/service/` (chỗ đó chỉ adapter security/cross-cutting).

2. **DTO layout** = `dto/admin/<entity>/{request,dxo,response}/`. Multi-word entity → folder dùng `underscore_lowercase` khớp tên bảng (vd `route_permission/`, `user_permission/`).

3. **Validate + REQUEST→DXO flow**. Controller dùng `bindingResultWithValidate(BindingResult, REQUEST, service::method)` từ `AbstractBaseController`. KHÔNG gọi service trực tiếp với REQUEST. Service nhận DXO duy nhất.

4. **Endpoint path**. KHÔNG `@RequestMapping` ở class. KHÔNG hardcode path. Khai ở `endpoint.yml`: `endpoint.admin.<entity>.<action>`. Controller dùng SpEL `@PostMapping(value = "${endpoint.admin.<entity>.<action>}")`.

5. **DB access trong service**: inject **generated `<Entity>Mapper`** + **`<Entity>Criteria`**; join đa bảng → `Custom<Entity>Mapper.{java,xml}` ở `persistence/.../dao/custom/`. Pagination → `PageHelper.startPage().doSelectPage(() -> mapper.method(...))`. **CẤM `JdbcTemplate` trong service layer.**

6. **OpenAPI**: `@Tag` ở class; `@Operation(summary=...)` mỗi method handler.

7. **`currentUserId`**: dùng `LoginInfo.fromContext().getUid()` **TRỰC TIẾP trong service impl** khi cần (vd self-lock). CẤM truyền qua DXO/method param. Audit cột `created_by/updated_by` do `AuditInterceptor` tự điền.

8. **Soft delete + literal constants**:
   - `del_flag` → `EDeleteFlag.NOT_DELETED.getCode()` / `EDeleteFlag.DELETED.getCode()`.
   - Order-by → `<Entity>.Column.<field>.asc()` / `.desc()`, KHÔNG string `"field_name"`.
   - **String DB-code** (permission, effect, status, type) → enum prefix `E` ở `framework/enums/` (vd `EPermissionCode`, `EUserPermissionEffect`).
   - **HTTP method** → `org.springframework.http.HttpMethod`; wildcard `"*"` → `HttpMethods.WILDCARD`.
   - **Regex** (validation `@Pattern`) → `public static final String` ở `framework/validation/ValidationPatterns.java` (annotation cần compile-time constant).
   - **i18n key** → constant ở `framework/i18n/MessageKeys.java`; dùng qua `MessageService.getMessage(key, req)`. Tạm chấp nhận inline English message với `// TODO i18n` — extract sau.
   - **CẤM hardcode** rải rác string literal cho code DB enum-like value, regex, hoặc error message.

9. **Exception handling**: `ServiceException(HttpStatus.X, message)`; framework advice tự map response. KHÔNG catch generic `Exception` rồi nuốt.

10. **Test convention** (xem thêm section "Test"): integration test với H2 PostgreSQL mode, KHÔNG mock; 1 file `<Entity>ControllerIntegrationTest.java` cover happy path, validation 400, RBAC denial 403, conflict 409, not-found 404.

**Anti-pattern (đã từng vi phạm trong commits 6f8d349/c08a7ea — KHÔNG lặp lại):**
- Service ở `application/api` thay vì `business-implementation`.
- `JdbcTemplate` + SQL string nối tay trong service.
- Hardcode endpoint path trong `@RequestMapping`/`@GetMapping`.
- DTO trong 1 folder `xxx/` flat, không split `request`/`dxo`/`response`.
- Hardcode permission code / effect / regex / message string.
- Controller gọi service trực tiếp với REQUEST (skip DXO).
- Truyền `currentUserId` qua DXO hoặc method param từ controller.

**Khi tạo feature CRUD mới**, agent PHẢI scaffold đầy đủ 10 mục trên trong cùng PR. Nếu không có thời gian → break thành sub-tasks, KHÔNG ship nửa vời.
```

- [ ] **Step 3: Verify the insert is at the right location**

```bash
grep -n '^### ' CLAUDE.md
```

Confirm "Feature CRUD pattern" appears between "Lombok & style" and "Test".

- [ ] **Step 4: Quick sanity build (CLAUDE.md doesn't affect compile, but verify nothing else broke)**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -10
```

Expected: 44/44 green.

- [ ] **Step 5: Commit**

```bash
git add CLAUDE.md
git commit -m "docs(CLAUDE.md): codify Feature CRUD pattern as durable rule

10-point rule covering module placement, DTO layout, validate flow, endpoint
path, DB access, OpenAPI, currentUserId, soft delete + constants, exception
handling, test convention. Anti-pattern checklist explicitly calls out the
violations introduced in commits 6f8d349 / c08a7ea (now fixed in this branch).

Future feature CRUD MUST scaffold all 10 points in the same PR.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Final regression

After all 6 commits land:

- [ ] **Step F1: Full application/api test suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl application/api -am test 2>&1 | tail -10
```

Expected: 44/44 green.

- [ ] **Step F2: Whole-project install (sanity)**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean install -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -10
```

Expected: `BUILD SUCCESS`.

- [ ] **Step F3: Confirm no `@PreAuthorize`, no `JdbcTemplate` in admin services**

```bash
grep -rn '@PreAuthorize' application/api/src/main
grep -rn 'JdbcTemplate' business/ application/api/src/main/java/jp/co/htkk/api/service application/api/src/main/java/jp/co/htkk/api/security/adapter
grep -rn 'jp.co.htkk.api.service.admin' application/api business/ persistence/ dto/
```

Expected:
- `@PreAuthorize` → 0 hits.
- `JdbcTemplate` → 0 hits in business/ or admin-service/ or adapter/ (test code may still reference `JdbcTemplate` for setup — fine).
- `api.service.admin` package → 0 hits (only `business.service.admin` should appear).

- [ ] **Step F4: Confirm commit log shape**

```bash
git log --oneline -8
```

Expected (newest first):
```
<sha> docs(CLAUDE.md): codify Feature CRUD pattern as durable rule
<sha> refactor(api): RoutePermissionPolicyImpl uses CustomRoutePermissionMapper instead of JdbcTemplate
<sha> refactor(business,api): move RBAC services to business module + rewrite controllers per Feature CRUD pattern
<sha> refactor(dto): reorganize rbac DTOs into route_permission and user_permission with request/dxo/response split
<sha> feat(persistence): add CustomRoutePermissionMapper + extend CustomUserPermissionMapper
<sha> refactor(framework): add RBAC constants/enums + generate PermissionMapper
45f16e3 docs(rbac): convention refactor design — Feature CRUD pattern + rule
4fceef0 docs(rbac): RBAC v2 design spec + 2 implementation plans
```

Done. Branch is convention-clean and ship-ready.
