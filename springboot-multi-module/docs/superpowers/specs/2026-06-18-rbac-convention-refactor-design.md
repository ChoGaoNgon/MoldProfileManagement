# RBAC admin code — convention refactor + Feature CRUD rule

**Status:** Draft (awaiting user review)
**Date:** 2026-06-18
**Branch:** `feat/google-oauth` (in-place, same branch as RBAC v2 implementation)
**Implementation:** single plan, 8 tasks, ~6 commits

## 1. Goal

Refactor RBAC admin code shipped in P2T9 + P2T10 (commits `6f8d349`, `c08a7ea`) to match the project's established Feature CRUD pattern, and **codify the pattern as a rule** in `CLAUDE.md` so future feature work follows it by default.

**Canonical references:**
- Controller: `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java`
- Service interface: `business/business-interface/.../service/admin/UserService.java`
- Service impl: `business/business-implementation/.../service/impl/admin/UserServiceImpl.java`
- DTO layout: `dto/src/main/java/jp/co/htkk/dto/admin/user/{request,dxo,response}/`

## 2. Violations to fix (current vs canonical)

| Aspect | Canonical | Current RBAC admin (violation) |
|---|---|---|
| Service module | `business/business-{interface,implementation}` | `application/api/.../api/service/` |
| Interface separation | Interface + impl in 2 modules | Impl only, no interface |
| DB access | Generated `XxxMapper` + `XxxCriteria`; `Custom*Mapper` for joins | `JdbcTemplate` + raw SQL strings |
| Soft delete | `EDeleteFlag.NOT_DELETED.getCode()` | Literal `0`/`1` |
| Controller path | SpEL `${endpoint.admin.xxx}` from `endpoint.yml` | Hardcoded `@RequestMapping(...)` |
| Controller base | `extends AbstractBaseController` | None |
| Validate flow | `bindingResultWithValidate(BindingResult, REQUEST, service::method)` | `@Valid @RequestBody`, calls service directly |
| DTO layout | `dto/admin/<entity>/{request,response,dxo}/` sub-folders | `dto/admin/rbac/` flat, no DXO |
| REQUEST → service | `REQUEST → toDxo() → DXO → service → entity → XxxResponse.of(entity)` | REQUEST passed straight to service |
| OpenAPI | `@Tag` + `@Operation` per method | Missing |
| Response shape | `XxxResponse extends RESPONSE` + `@JsonProperty("data")` + static `of(...)` factory | Mixed: Lombok `@Value` + `Map.of("data", e)` |
| String literals | Enum (`EXxxCode`) for codes, constants for regex/messages | `"RBAC_MANAGE"`, `"DENY"`, regex inline, `"GET|POST|..."` inline |

## 3. Decisions (resolved during brainstorming)

| ID | Decision |
|---|---|
| Q1 | **Scope = C**: full refactor of admin code + adapters using JdbcTemplate + extract durable rule into `CLAUDE.md`. |
| Q2 | **currentUserId via `LoginInfo.fromContext()` inside service impl** (not via DXO or method param) — matches `AuditInterceptor` precedent. |
| Q3 | **Same branch** `feat/google-oauth` — keeps RBAC v2 feature work + convention compliance as one logical PR. |
| Q4 | **CLAUDE.md sub-section** "Feature CRUD pattern" — 1 source of truth, auto-loaded into agent context. |
| Section A | DTO sub-folder names use **underscore lowercase** (`route_permission`, `user_permission`) matching DB table names. |
| Section A | **Adapter `RoutePermissionPolicyImpl` stays at `application/api/.../security/adapter/`** (security infrastructure, not business); only refactor `JdbcTemplate` → MyBatis mapper. |
| Section E | Commit shape: **6 commits** for 8 tasks; T4+T5+T6 atomic ("swap service layer"). |

### Alternatives considered and rejected
- Move adapters to business module → semantic muddle (security infrastructure ≠ business logic).
- DXO carrying `currentUserId` → breaks `Function<DXO, ?>` arity in `bindingResultWithValidate`.
- New branch for refactor → 2 PRs requires rebasing first PR after review feedback; wasted churn.
- Rule doc as separate file → indirection cost without rule length justifying it.
- Per-feature `@Primary` swap (T4-T6 staggered) → leaves codebase in broken-state across commits.

## 4. Architecture / file map

### 4.1 Module reorganization

```
application/api/.../api/service/admin/RoutePermissionService.java       [DELETE]
application/api/.../api/service/admin/UserPermissionService.java        [DELETE]
                                ↓
business/business-interface/.../service/admin/
  ├── RoutePermissionService.java            [NEW — interface]
  ├── UserPermissionService.java             [NEW — interface]
  └── model/RoutePermissionWithCode.java     [NEW — projection class for join result]

business/business-implementation/.../service/impl/admin/
  ├── RoutePermissionServiceImpl.java        [NEW]
  └── UserPermissionServiceImpl.java         [NEW]
```

### 4.2 DTO reorganization

```
dto/.../admin/rbac/{6 files}                                            [DELETE]
                                ↓
dto/.../admin/route_permission/
  ├── request/RoutePermissionCreateRequest.java   [NEW — extends REQUEST]
  ├── request/RoutePermissionUpdateRequest.java   [NEW]
  ├── dxo/RoutePermissionCreateDxo.java           [NEW — extends DXO]
  ├── dxo/RoutePermissionUpdateDxo.java           [NEW]
  ├── response/RoutePermissionResponse.java       [NEW — extends RESPONSE + of()]
  └── response/RoutePermissionListResponse.java   [NEW]

dto/.../admin/user_permission/
  ├── request/UserPermissionAddRequest.java       [NEW]
  ├── dxo/UserPermissionAddDxo.java               [NEW — carries userId from @PathVariable]
  ├── response/UserPermissionEntryResponse.java   [NEW]
  └── response/UserPermissionViewResponse.java    [NEW]
```

### 4.3 Persistence layer additions

```
mybatis-generator/src/main/resources/generatorConfig.xml                [MODIFY — add <table tableName="permissions">]

entity/.../generator/{Permission.java, PermissionCriteria.java}         [GENERATED]
persistence/.../dao/generator/{PermissionMapper.java, .xml}             [GENERATED]

persistence/.../dao/custom/
  ├── CustomRoutePermissionMapper.{java,xml}     [NEW — list w/ join, lookup by id]
  └── CustomUserPermissionMapper.{java,xml}      [MODIFY — add findRoleCodes,
                                                                findInheritedPermissions,
                                                                findGrantsByUserId,
                                                                findDeniesByUserId]
```

### 4.4 Framework constants/enums

```
framework/.../enums/EPermissionCode.java                                [NEW]
framework/.../enums/EUserPermissionEffect.java                          [NEW]
framework/.../constants/HttpMethods.java                                [NEW — WILDCARD sentinel]
framework/.../validation/ValidationPatterns.java                        [NEW — HTTP_METHOD, ABSOLUTE_PATH regex]
framework/.../i18n/MessageKeys.java                                     [NEW — durable message key catalog]
```

### 4.5 Controller + endpoint.yml

```
application/api/.../api/controller/admin/RoutePermissionController.java [REWRITE — extends AbstractBaseController]
application/api/.../api/controller/admin/UserPermissionController.java  [REWRITE — same]

application/api/src/main/resources/endpoint.yml                         [EXTEND — admin.route_permission.*, admin.user_permission.*]
```

### 4.6 Adapter

```
application/api/.../api/security/adapter/RoutePermissionPolicyImpl.java [MODIFY — JdbcTemplate → CustomRoutePermissionMapper]
```

(`EffectiveAuthorityResolverImpl` already uses MyBatis mapper — no change.)

### 4.7 Tests

```
application/api/src/test/.../controller/admin/RoutePermissionControllerIntegrationTest.java  [ADAPT — new wrapper shape, new paths]
application/api/src/test/.../controller/admin/UserPermissionControllerIntegrationTest.java   [ADAPT]
```

### 4.8 Rule documentation

```
CLAUDE.md                                                               [MODIFY — add "Feature CRUD pattern" sub-section]
```

## 5. Layer templates (canonical shapes)

### 5.1 Controller (mirrors `UserController`)

```java
@Tag(name = "RoutePermissionController", description = "Admin RBAC: route permission CRUD")
@RestController
@AllArgsConstructor
public class RoutePermissionController extends AbstractBaseController {

    private final RoutePermissionService service;

    @Operation(summary = "Create a route permission")
    @PostMapping(value = "${endpoint.admin.route_permission.create}")
    public ResponseEntity<RoutePermissionResponse> create(
            @Valid @RequestBody RoutePermissionCreateRequest request,
            BindingResult bindingResult) throws BindException, ... {
        RoutePermissionWithCode created =
            (RoutePermissionWithCode) bindingResultWithValidate(bindingResult, request, service::create);
        return ResponseEntity.ok(RoutePermissionResponse.of(created));
    }
    // get / list / update / delete — same shape
}
```

### 5.2 Service interface (in `business-interface`)

```java
public interface RoutePermissionService {
    Page<RoutePermissionWithCode> list(String method, String pathLike, int pageNum, int pageSize);
    RoutePermissionWithCode get(Long id);
    RoutePermissionWithCode create(RoutePermissionCreateDxo dxo);
    RoutePermissionWithCode update(RoutePermissionUpdateDxo dxo);
    void delete(Long id);
}
```

### 5.3 Service impl (in `business-implementation`)

```java
@Service
@AllArgsConstructor
public class RoutePermissionServiceImpl extends AbstractBaseService implements RoutePermissionService {

    private final RoutePermissionMapper routePermissionMapper;            // generated
    private final CustomRoutePermissionMapper customRoutePermissionMapper; // joins
    private final PermissionMapper permissionMapper;                       // generated
    private final RoutePermissionPolicy policy;                            // cache invalidate hook

    @Override
    public Page<RoutePermissionWithCode> list(String method, String pathLike, int pageNum, int pageSize) {
        return PageHelper.startPage(pageNum, pageSize)
            .doSelectPage(() -> customRoutePermissionMapper.findAllWithPermissionCode(method, pathLike));
    }

    @Override
    public RoutePermissionWithCode create(RoutePermissionCreateDxo dxo) {
        validatePattern(dxo.getPathPattern());
        Long permId = resolvePermissionId(dxo.getPermissionCode());
        ensureNoConflict(dxo.getHttpMethod(), dxo.getPathPattern(), null);

        RoutePermission entity = dxo.toEntity(permId);
        routePermissionMapper.insertSelective(entity);  // AuditInterceptor fills audit cols
        policy.refresh();                                // cache invalidate
        return customRoutePermissionMapper.findOneWithPermissionCode(entity.getRouteId());
    }

    private Long resolvePermissionId(String code) {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria()
            .andPermissionCodeEqualTo(code)
            .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Permission p = permissionMapper.selectOneByExample(c);
        if (p == null)
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Unknown permission_code: " + code);
        return p.getPermissionId();
    }

    private void ensureNoConflict(String method, String pattern, Long excludeId) { /* via XxxCriteria */ }
    private void validatePattern(String pattern) { /* AntPathMatcher probe */ }
}
```

### 5.4 UserPermissionService — self-lock via ThreadLocal

```java
@Override
public UserPermission add(UserPermissionAddDxo dxo) {
    Long currentUid = LoginInfo.fromContext().getUid();    // Q2 decision
    if (dxo.getUserId().equals(currentUid)
            && EPermissionCode.RBAC_MANAGE.getCode().equals(dxo.getPermissionCode())
            && EUserPermissionEffect.DENY.getCode().equals(dxo.getEffect())) {
        throw new ServiceException(HttpStatus.BAD_REQUEST,
            messageService.getMessage(MessageKeys.ERROR_SELF_LOCK, ...));
    }
    // ... rest
}
```

### 5.5 DTO shapes (REQUEST / DXO / RESPONSE)

```java
// Request
@Data
@EqualsAndHashCode(callSuper = false)
public class RoutePermissionCreateRequest extends REQUEST {
    @NotBlank @Pattern(regexp = ValidationPatterns.HTTP_METHOD) private String httpMethod;
    @NotBlank @Size(max = 255) @Pattern(regexp = ValidationPatterns.ABSOLUTE_PATH) private String pathPattern;
    @NotBlank private String permissionCode;

    @Override
    public RoutePermissionCreateDxo toDxo() { /* builder */ }
}

// DXO
@Data @Builder
@EqualsAndHashCode(callSuper = false)
public class RoutePermissionCreateDxo extends DXO {
    private String httpMethod, pathPattern, permissionCode;
    public RoutePermission toEntity(Long permissionId) { /* set fields, EDeleteFlag.NOT_DELETED */ }
}

// Response
@Data
@EqualsAndHashCode(callSuper = false)
public class RoutePermissionResponse extends RESPONSE {
    @JsonProperty("data") private Data data;
    public static RoutePermissionResponse of(RoutePermissionWithCode entity) { /* map */ }
    @lombok.Data public static class Data { /* fields */ }
}
```

### 5.6 endpoint.yml extension

```yaml
endpoint:
  admin:
    user:
      create: /admin/users
      getById: /admin/users/{userId}
      list: /admin/users
    route_permission:
      list:     /admin/route-permissions
      getById:  /admin/route-permissions/{id}
      create:   /admin/route-permissions
      update:   /admin/route-permissions/{id}
      delete:   /admin/route-permissions/{id}
    user_permission:
      view:   /admin/users/{userId}/permissions
      add:    /admin/users/{userId}/permissions
      delete: /admin/users/{userId}/permissions/{userPermissionId}
```

### 5.7 Custom mapper SQL pattern (no `JdbcTemplate`)

```xml
<resultMap id="routePermissionWithCodeRow"
           type="jp.co.htkk.business.service.admin.model.RoutePermissionWithCode">
  <id column="route_id" property="routeId" jdbcType="BIGINT"/>
  <result column="http_method" property="httpMethod" jdbcType="VARCHAR"/>
  <!-- ... -->
</resultMap>

<select id="findAllWithPermissionCode" resultMap="routePermissionWithCodeRow">
  SELECT rp.route_id, rp.http_method, rp.path_pattern, p.permission_code, ...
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
```

## 6. Constants & enums policy

| Category | Where it lives | Form |
|---|---|---|
| DB enum-like codes (permission code, effect, status, type) | `framework/enums/EXxxCode.java` | `@Getter` enum with `code` field, prefix `E` |
| HTTP method | Spring `org.springframework.http.HttpMethod` | Built-in enum |
| HTTP method wildcard `*` | `framework/constants/HttpMethods.WILDCARD` | `public static final String` |
| Regex (Bean validation `@Pattern`) | `framework/validation/ValidationPatterns.HTTP_METHOD`, `ABSOLUTE_PATH` | `public static final String` (annotation needs compile-time constant) |
| i18n message keys | `framework/i18n/MessageKeys.java` | `public static final String` |
| Numeric "magic" (page defaults, etc.) | `framework/constants/Pagination.java` or annotation default | Constants where reuse expected |
| `del_flag` literal | `EDeleteFlag` (already exists) | enum |

**NEVER hardcode** rải rác string literal cho DB enum-like value, regex, hoặc error message.

## 7. CLAUDE.md rule section (final form lands in T8 commit)

Insertion point: after **Lombok & style**, before **Test** section in `CLAUDE.md`'s "Coding rules / quy ước" block.

Approximate size: ~80 lines.

**Required coverage (10 numbered points):**
1. **Module placement** — service interface in `business-interface`, impl in `business-implementation`, controller in `application/api`; explicitly forbid placing service in `application/api`.
2. **DTO layout** — `dto/admin/<entity>/{request,dxo,response}/` with sub-folder per direction; multi-word entity uses underscore lowercase matching DB table name.
3. **Validate + REQUEST→DXO flow** — controller uses `bindingResultWithValidate(BindingResult, REQUEST, service::method)` from `AbstractBaseController`; service takes DXO only.
4. **Endpoint path** — no `@RequestMapping` on class; all paths from `endpoint.yml` via SpEL `${endpoint.admin.<entity>.<action>}`.
5. **DB access in service** — generated `XxxMapper` + `XxxCriteria` for single-table; `Custom*Mapper.xml` for joins; `PageHelper.startPage` for pagination; **forbid `JdbcTemplate`** in service layer.
6. **OpenAPI** — `@Tag` on class, `@Operation` on each method.
7. **`currentUserId`** — `LoginInfo.fromContext().getUid()` directly in service impl; **forbid** passing via DXO/method param from controller; audit cols filled by `AuditInterceptor`.
8. **Soft delete & literal constants** — `EDeleteFlag.NOT_DELETED.getCode()`; `<Entity>.Column.<field>.asc()`; **forbid** hardcoded string literals for DB enum-like codes (use `EXxxCode` enum), regex (use `ValidationPatterns` constants), HTTP methods (use `HttpMethod` enum + `HttpMethods.WILDCARD`), error messages (use `MessageKeys` + `MessageService`).
9. **Exception handling** — `ServiceException(HttpStatus, message)`; let framework advice handle.
10. **Test convention** — integration tests with H2 PostgreSQL mode, no mocks; one `<Entity>ControllerIntegrationTest.java` covering happy path, validation 400, RBAC denial 403, conflict 409, not-found 404.

**Anti-pattern checklist** (explicitly calling out the violations this refactor fixes) — 7 items: service in `application/api`, `JdbcTemplate` + SQL string, hardcoded endpoint path, flat DTO folder without DXO, hardcoded code/regex/message string literal, controller calls service directly with REQUEST, `currentUserId` plumbed via DXO.

**Closing directive:** "When creating a new feature CRUD, agent MUST scaffold all 10 points in the same PR. If time-constrained, break into sub-tasks — do NOT ship half-pattern."

## 8. Implementation plan (high-level)

| # | Task | Files | Complexity | Depends |
|---|---|---|---|---|
| T1 | Framework constants + `PermissionMapper` generation | `EPermissionCode`, `EUserPermissionEffect`, `HttpMethods`, `ValidationPatterns`, `MessageKeys`; regenerate 4 mappers (`PermissionMapper` new) | M | — |
| T2 | `CustomRoutePermissionMapper` + extend `CustomUserPermissionMapper` + `RoutePermissionWithCode` projection | persistence/custom (2), business-interface/model (1) | M | T1 |
| T3 | DTO reorganization (6 deleted, 11 created) | dto module | L | T1 |
| T4-T6 | **Atomic swap**: service layer move + controller rewrite + endpoint.yml + test adapt | business modules (4), controllers (2), endpoint.yml, 2 tests | L | T2, T3 |
| T7 | Adapter `RoutePermissionPolicyImpl` swap `JdbcTemplate` → mapper | 1 adapter | S | T2 |
| T8 | CLAUDE.md "Feature CRUD pattern" rule section | CLAUDE.md | S | T6 |

### Commit shape (6 commits)

```
[1] refactor(framework): add RBAC constants/enums + generate PermissionMapper    [T1]
[2] feat(persistence): add CustomRoutePermissionMapper + extend CustomUserPermissionMapper [T2]
[3] refactor(dto): reorganize rbac DTOs into route_permission/user_permission with request/dxo/response split [T3]
[4] refactor(business,api): move RBAC services to business module; rewrite controllers per Feature CRUD pattern [T4-T6 atomic]
[5] refactor(api): RoutePermissionPolicyImpl uses CustomRoutePermissionMapper instead of JdbcTemplate [T7]
[6] docs(CLAUDE.md): codify Feature CRUD pattern as durable rule [T8]
```

### Test safety net

- After **each** commit: `mvn -pl application/api -am test` must stay green (44+ tests).
- T1-T3 add only — tests unchanged green.
- T4-T6 (atomic) swap controller/service. Test files adapted in same commit. Acceptable temporary local breakage during work; commit only when green.
- T7 swap adapter implementation, integration tests for filter still cover.

## 9. Risks

| Risk | Mitigation |
|---|---|
| mybatis-generator XML append pollution (memory note) | T1 deletes all 4 XMLs before regen, then verifies `BaseResultMap` count = 1 in each |
| `PermissionMapper` generation conflicts with hand-written code if any | Verify no `PermissionMapper.java` exists before generate; force-delete first |
| `endpoint.yml` placeholder not resolved at test time | `@SpringBootTest` loads full context — values resolved. Verified by existing `UserController` pattern |
| Test `@AfterEach` for cache invalidation no longer needed (service does it) — risk of stale test code | T6 simplifies test cleanup to just `DELETE FROM user_permissions` |
| Atomic commit [4] is large (~15 files) | Acceptable; reviewer reads by layer (service → controller → DTO → test); commit message lists files by concern |
| Rule doc drifts from canonical reference if `UserController` changes later | Rule explicitly anchors to canonical files by path; CLAUDE.md instructs to "read canonical first" |
| `EPermissionCode` enum becomes stale if new permissions added in DB | Enum used in Java code only (self-lock check, etc.) — not exhaustive list of all DB permissions. Document this in the enum's Javadoc |

## 10. Out of scope

- Refactor of Plan 1 work (P1T1-T6) — already follows conventions.
- Refactor of security infrastructure (`DynamicAuthorizationFilter`, `JwtTokenService`, etc.) — not business CRUD.
- `RoutePermissionCoverageVerifier` — startup utility, no DB CRUD.
- i18n message extraction to `messages_xx.properties` — `MessageKeys` constants introduced now, actual `.properties` extraction in a separate i18n pass.
- Spring Boot CVE upgrade (flagged by IDE diagnostic on actuator).
- Lombok `@EqualsAndHashCode(callSuper=false)` polish on Plan 2 DTOs — these get rewritten in this refactor anyway.
