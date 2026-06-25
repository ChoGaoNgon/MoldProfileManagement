# List Request encapsulation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace scattered `@RequestParam(defaultValue="...")` pagination/filter annotations in list endpoints with REQUEST objects extending a shared `PaginatedListRequest` base, processed through the same `bindingResultWithValidate(BindingResult, REQUEST, service::method)` flow as POST/PUT endpoints. Centralize pagination defaults + caps via `Pagination` constants; codify the convention in `CLAUDE.md`.

**Architecture:** Shared abstract `PaginatedListRequest extends REQUEST` and `PaginatedListDxo extends DXO` carry `pageNum`/`pageSize` via inheritance. Per-feature subclasses (e.g. `RoutePermissionListRequest`) add optional filter fields and override `toDxo()`. List controllers swap to `@Valid <Entity>ListRequest request, BindingResult bindingResult` and call `bindingResultWithValidate(bindingResult, request, service::listX)`, casting the returned `Object` to `Page<X>`. Service interfaces take the DXO directly.

**Tech Stack:** Spring Boot 3.3.5, Java 21, MyBatis 3.0.3 + PageHelper, jakarta.validation, Lombok, springdoc-openapi.

**Reference spec:** `docs/superpowers/specs/2026-06-18-list-request-encapsulation-design.md`

**Branch:** `feat/google-oauth` (in-place; latest HEAD = spec commit).

**Test target:** `mvn -pl application/api -am test` MUST report **44/44 green** at the end of each task.

---

## File Plan

**Create (LT1):**
- `framework/src/main/java/jp/co/htkk/framework/constants/Pagination.java`
- `dto/src/main/java/jp/co/htkk/dto/common/PaginatedListRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/common/PaginatedListDxo.java`

**Create (LT2):**
- `dto/src/main/java/jp/co/htkk/dto/admin/user/request/UserListRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/user/dxo/UserListDxo.java`

**Modify (LT2):**
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserService.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserServiceImpl.java`
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java`

**Create (LT3):**
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/request/RoutePermissionListRequest.java`
- `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/dxo/RoutePermissionListDxo.java`

**Modify (LT3):**
- `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java`
- `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java`
- `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`

**Modify (LT4):**
- `CLAUDE.md` (3 insertions inside "Coding rules / quy ước → Feature CRUD pattern")

---

## Task LT1: Framework Pagination constants + dto common bases

**Files:**
- Create: `framework/src/main/java/jp/co/htkk/framework/constants/Pagination.java`
- Create: `dto/src/main/java/jp/co/htkk/dto/common/PaginatedListRequest.java`
- Create: `dto/src/main/java/jp/co/htkk/dto/common/PaginatedListDxo.java`

- [ ] **Step 1: Create `Pagination` constants**

```java
package jp.co.htkk.framework.constants;

public final class Pagination {

    public static final int DEFAULT_PAGE_NUM = 1;

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private Pagination() {}
}
```

- [ ] **Step 2: Create `PaginatedListRequest` abstract base**

```java
package jp.co.htkk.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jp.co.htkk.framework.constants.Pagination;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public abstract class PaginatedListRequest extends REQUEST {

    @Schema(description = "1-based page number", example = "1")
    @NotNull
    @Min(1)
    private Integer pageNum = Pagination.DEFAULT_PAGE_NUM;

    @Schema(description = "page size (capped at " + Pagination.MAX_PAGE_SIZE + ")", example = "20")
    @NotNull
    @Min(1)
    @Max(Pagination.MAX_PAGE_SIZE)
    private Integer pageSize = Pagination.DEFAULT_PAGE_SIZE;
}
```

- [ ] **Step 3: Create `PaginatedListDxo` abstract base**

```java
package jp.co.htkk.dto.common;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public abstract class PaginatedListDxo extends DXO {
    private Integer pageNum;
    private Integer pageSize;
}
```

- [ ] **Step 4: Compile**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q clean compile -DskipTests -pl -mybatis-generator,-mybatis-schema-migration 2>&1 | tail -5
```

Expected: `BUILD SUCCESS`. No new consumers yet, so this just verifies the new classes themselves compile.

- [ ] **Step 5: Run full application/api test suite — must stay green**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl application/api -am test 2>&1 | grep -E 'Tests run:|BUILD' | tail -3
```

Expected: `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

- [ ] **Step 6: Commit**

```bash
git add framework/src/main/java/jp/co/htkk/framework/constants/Pagination.java \
        dto/src/main/java/jp/co/htkk/dto/common/PaginatedListRequest.java \
        dto/src/main/java/jp/co/htkk/dto/common/PaginatedListDxo.java
git commit -m "feat(framework,dto): add Pagination constants + PaginatedListRequest/Dxo shared bases

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task LT2: UserController.list refactor

**Files:**
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/user/request/UserListRequest.java`
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/user/dxo/UserListDxo.java`
- Modify: `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserService.java`
- Modify: `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserServiceImpl.java`
- Modify: `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java`

- [ ] **Step 1: Create `UserListRequest`**

```java
package jp.co.htkk.dto.admin.user.request;

import jp.co.htkk.dto.admin.user.dxo.UserListDxo;
import jp.co.htkk.dto.common.PaginatedListRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserListRequest extends PaginatedListRequest {

    @Override
    public UserListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UserListDxo dxo = new UserListDxo();
        dxo.setPageNum(this.getPageNum());
        dxo.setPageSize(this.getPageSize());
        return dxo;
    }
}
```

- [ ] **Step 2: Create `UserListDxo`**

```java
package jp.co.htkk.dto.admin.user.dxo;

import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.dto.common.PaginatedListDxo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserListDxo extends PaginatedListDxo {

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

- [ ] **Step 3: Update `UserService` interface signature**

Open `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserService.java`. The full new contents (only the `listUsers` method signature + import changes):

```java
package jp.co.htkk.business.service.admin;

import com.github.pagehelper.Page;
import jp.co.htkk.dto.admin.user.dxo.UserDxo;
import jp.co.htkk.dto.admin.user.dxo.UserListDxo;
import jp.co.htkk.entity.generator.User;

public interface UserService {

    User createUser(UserDxo dxo);

    User getUser(Long userId);

    Page<User> listUsers(UserListDxo dxo);
}
```

- [ ] **Step 4: Update `UserServiceImpl`**

Open `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserServiceImpl.java`. Replace the `listUsers` method's parameter list and call to PageHelper:

```java
// Add import
import jp.co.htkk.dto.admin.user.dxo.UserListDxo;

// Replace the listUsers method body — keep all other methods unchanged
@Override
public Page<User> listUsers(UserListDxo dxo) {
    UserCriteria criteria = new UserCriteria();
    criteria.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    criteria.setOrderByClause(User.Column.userId.asc());
    return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
            .doSelectPage(() -> userMapper.selectByExample(criteria));
}
```

- [ ] **Step 5: Update `UserController.list`**

Open `application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java`. Replace the `list` method (currently uses `@RequestParam`). Adjust imports as needed.

```java
// New imports to add
import jakarta.validation.Valid;
import jp.co.htkk.dto.admin.user.request.UserListRequest;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import java.lang.reflect.InvocationTargetException;

// Imports to remove if no longer used:
// - org.springframework.web.bind.annotation.RequestParam

// Replace the list method:
@Operation(summary = "List users")
@GetMapping(value = "${endpoint.admin.user.list}")
@SuppressWarnings("unchecked")
public ResponseEntity<UserListResponse> list(
        @Valid UserListRequest request,
        BindingResult bindingResult)
        throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    Page<User> page = (Page<User>) bindingResultWithValidate(bindingResult, request, userService::listUsers);
    return ResponseEntity.status(HttpStatus.OK).body(UserListResponse.of(page));
}
```

- [ ] **Step 6: Compile + run full test suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl application/api -am test 2>&1 | grep -E 'Tests run:|BUILD' | tail -3
```

Expected: `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

If RED:
- **`@Valid` not triggering**: confirm `BindingResult` is the parameter IMMEDIATELY after `@Valid UserListRequest request` (Spring's ordering requirement).
- **Wrong cast**: `Page<User>` cast must match `bindingResultWithValidate` return — that method returns `Object`, so explicit cast is required (matches POST controller precedent).
- **Test pageSize regression**: any test asserting `.list()` returned exactly N users with pageSize=10 needs to adapt. Default now is 20 (from `Pagination.DEFAULT_PAGE_SIZE`).

- [ ] **Step 7: Commit**

```bash
git add dto/src/main/java/jp/co/htkk/dto/admin/user/request/UserListRequest.java \
        dto/src/main/java/jp/co/htkk/dto/admin/user/dxo/UserListDxo.java \
        business/business-interface/src/main/java/jp/co/htkk/business/service/admin/UserService.java \
        business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/UserServiceImpl.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/UserController.java
git commit -m "refactor(api): UserController.list uses UserListRequest (REQUEST→DXO flow for GET)

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task LT3: RoutePermissionController.list refactor (with filters)

**Files:**
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/request/RoutePermissionListRequest.java`
- Create: `dto/src/main/java/jp/co/htkk/dto/admin/route_permission/dxo/RoutePermissionListDxo.java`
- Modify: `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java`
- Modify: `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java`
- Modify: `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`

- [ ] **Step 1: Create `RoutePermissionListRequest`**

```java
package jp.co.htkk.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionListDxo;
import jp.co.htkk.dto.common.PaginatedListRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class RoutePermissionListRequest extends PaginatedListRequest {

    @Schema(description = "Filter by exact HTTP method (optional)", example = "GET")
    private String method;

    @Schema(description = "Filter by path_pattern substring (optional)", example = "/admin/users")
    private String pathLike;

    @Override
    public RoutePermissionListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionListDxo dxo = new RoutePermissionListDxo();
        dxo.setPageNum(this.getPageNum());
        dxo.setPageSize(this.getPageSize());
        dxo.setMethod(this.method);
        dxo.setPathLike(this.pathLike);
        return dxo;
    }
}
```

- [ ] **Step 2: Create `RoutePermissionListDxo`**

```java
package jp.co.htkk.dto.admin.route_permission.dxo;

import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.dto.common.PaginatedListDxo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RoutePermissionListDxo extends PaginatedListDxo {

    private String method;
    private String pathLike;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

- [ ] **Step 3: Update `RoutePermissionService` interface signature**

Open `business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java`. Replace the `listRoutePermissions` declaration:

```java
// Add import
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionListDxo;

// Remove import (no longer needed in this interface):
// - (no String filter args anymore)

// Replace signature
Page<RoutePermissionWithCode> listRoutePermissions(RoutePermissionListDxo dxo);
```

- [ ] **Step 4: Update `RoutePermissionServiceImpl`**

Open `business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java`. Replace the `listRoutePermissions` method body:

```java
// Add import
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionListDxo;

// Replace the method:
@Override
public Page<RoutePermissionWithCode> listRoutePermissions(RoutePermissionListDxo dxo) {
    return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
            .doSelectPage(() -> customRoutePermissionMapper.findAllWithPermissionCode(dxo.getMethod(), dxo.getPathLike()));
}
```

All other methods (`getRoutePermission`, `createRoutePermission`, `updateRoutePermission`, `deleteRoutePermission`, `validatePattern`, `resolvePermissionId`, `ensureNoConflict`) are UNCHANGED.

- [ ] **Step 5: Update `RoutePermissionController.list`**

Open `application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java`. Replace the `list` method:

```java
// Add imports
import jp.co.htkk.dto.admin.route_permission.request.RoutePermissionListRequest;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
// (jakarta.validation.Valid and java.lang.reflect.InvocationTargetException already imported in this file)

// Remove imports (likely no longer used in this controller after change):
// - org.springframework.web.bind.annotation.RequestParam   (only if no other method uses it; verify with grep)

// Replace the list method:
@Operation(summary = "List route permissions")
@GetMapping(value = "${endpoint.admin.route_permission.list}")
@SuppressWarnings("unchecked")
public ResponseEntity<RoutePermissionListResponse> list(
        @Valid RoutePermissionListRequest request,
        BindingResult bindingResult)
        throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    Page<RoutePermissionWithCode> page =
            (Page<RoutePermissionWithCode>) bindingResultWithValidate(bindingResult, request, service::listRoutePermissions);
    return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionListResponse.of(page));
}
```

Before saving, verify with:

```bash
grep -n '@RequestParam' application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java
```

If the result is empty after your edit, the `RequestParam` import can be removed. If grep shows hits in other methods, leave the import.

- [ ] **Step 6: Compile + run full test suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl application/api -am test 2>&1 | grep -E 'Tests run:|BUILD' | tail -3
```

Expected: `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

If RED, common causes:
- `RoutePermissionControllerIntegrationTest.create_thenList_includesNew` uses query string `?pathLike=/test/created` — Spring binds to `RoutePermissionListRequest.pathLike` field automatically. No test change needed.
- If 400 returned where test expects 200, check `@Valid` activation + `BindingResult` order.

- [ ] **Step 7: Commit**

```bash
git add dto/src/main/java/jp/co/htkk/dto/admin/route_permission/request/RoutePermissionListRequest.java \
        dto/src/main/java/jp/co/htkk/dto/admin/route_permission/dxo/RoutePermissionListDxo.java \
        business/business-interface/src/main/java/jp/co/htkk/business/service/admin/RoutePermissionService.java \
        business/business-implementation/src/main/java/jp/co/htkk/business/service/impl/admin/RoutePermissionServiceImpl.java \
        application/api/src/main/java/jp/co/htkk/api/controller/admin/RoutePermissionController.java
git commit -m "refactor(api): RoutePermissionController.list uses RoutePermissionListRequest (REQUEST→DXO flow with filters)

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Task LT4: CLAUDE.md rule update

**Files:**
- Modify: `CLAUDE.md`

Three insertions inside the existing "Coding rules / quy ước → Feature CRUD pattern" sub-section.

- [ ] **Step 1: Replace mục 3 (Validate flow) with expanded version**

In `CLAUDE.md`, locate this exact bullet (under "### Feature CRUD pattern"):

```markdown
3. **Validate + REQUEST→DXO flow**. Controller dùng `bindingResultWithValidate(BindingResult, REQUEST, service::method)` từ `AbstractBaseController`. KHÔNG gọi service trực tiếp với REQUEST. Service nhận DXO duy nhất.
```

Replace it with:

```markdown
3. **Validate + REQUEST→DXO flow**. Controller dùng `bindingResultWithValidate(BindingResult, REQUEST, service::method)` từ `AbstractBaseController`. KHÔNG gọi service trực tiếp với REQUEST. Service nhận DXO duy nhất.
   - **List endpoints (GET với pagination/filter)** cũng theo flow REQUEST→DXO, KHÔNG dùng `@RequestParam` rời rạc:
     - REQUEST `<Entity>ListRequest extends PaginatedListRequest` (mở rộng filter fields nếu có).
     - DXO `<Entity>ListDxo extends PaginatedListDxo` (thêm filter fields).
     - Controller: `@Valid <Entity>ListRequest request, BindingResult bindingResult` (Spring auto-bind query string), gọi `bindingResultWithValidate(bindingResult, request, service::listX)`. Cast `(Page<X>)` từ `Object` return.
     - **CẤM** `@RequestParam(value="pageNum", defaultValue="1")` style cho pagination/filter. Default values + validation constraints sống ở `PaginatedListRequest` base, KHÔNG ở controller annotation.
```

- [ ] **Step 2: Add pagination bullet inside mục 8 (Soft delete + literal constants)**

Locate the existing mục 8 sub-bullet list (contains bullets about `EDeleteFlag`, `EXxxCode`, `HttpMethod`, `ValidationPatterns`, `MessageKeys`). Find the last bullet in that group:

```markdown
   - **CẤM hardcode** rải rác string literal cho code DB enum-like value, regex, hoặc error message.
```

Insert this new bullet IMMEDIATELY BEFORE that "CẤM hardcode" closing bullet:

```markdown
   - **Pagination defaults & caps** → `Pagination.DEFAULT_PAGE_NUM` / `DEFAULT_PAGE_SIZE` / `MAX_PAGE_SIZE` ở `framework/constants/Pagination.java`. Annotation `@Max(Pagination.MAX_PAGE_SIZE)` OK vì là `static final int`.
```

- [ ] **Step 3: Add anti-pattern checklist item**

Locate the "Anti-pattern" bullet list at the end of "Feature CRUD pattern":

```markdown
- Truyền `currentUserId` qua DXO hoặc method param từ controller.
```

Insert a new bullet IMMEDIATELY AFTER that line (keep it as the last anti-pattern item):

```markdown
- **List endpoint dùng `@RequestParam(value="pageNum", defaultValue="1") int pageNum, @RequestParam(value="pageSize", defaultValue="10") int pageSize` rời rạc trong controller — phải đóng gói qua `<Entity>ListRequest extends PaginatedListRequest`.**
```

- [ ] **Step 4: Verify CLAUDE.md still parses cleanly**

```bash
grep -n '^### \|^## ' CLAUDE.md
```

Confirm the section structure is unchanged and the "Feature CRUD pattern" sub-section still appears between "Lombok & style" and "Test".

- [ ] **Step 5: Run full test suite (CLAUDE.md doesn't affect build, but confirm nothing else regressed)**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl application/api -am test 2>&1 | grep -E 'Tests run:|BUILD' | tail -3
```

Expected: `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

- [ ] **Step 6: Commit**

```bash
git add CLAUDE.md
git commit -m "docs(CLAUDE.md): codify list-endpoint REQUEST/DXO convention

Add sub-bullet to Feature CRUD pattern item 3 (validate flow) covering
list endpoints. Add pagination constants bullet to item 8 (literal
constants). Add anti-pattern checklist item explicitly banning
@RequestParam(defaultValue=...) style pagination in controllers.

Co-Authored-By: Claude Opus 4.7 (1M context) <noreply@anthropic.com>"
```

---

## Final regression

After all 4 commits land:

- [ ] **Step F1: Full application/api test suite**

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -pl application/api -am test 2>&1 | grep -E 'Tests run:|BUILD' | tail -3
```

Expected: `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

- [ ] **Step F2: Confirm no `@RequestParam(defaultValue=...)` remain in admin controllers**

```bash
grep -rn '@RequestParam.*defaultValue' application/api/src/main/java/jp/co/htkk/api/controller
```

Expected: empty output. The new `PaginatedListRequest` defaults replace every `defaultValue="..."` pagination annotation.

- [ ] **Step F3: Confirm new bases are used in 2 list endpoints**

```bash
grep -rn 'PaginatedListRequest\|PaginatedListDxo' application/api business dto
```

Expected: matches in:
- `dto/.../common/PaginatedListRequest.java`, `PaginatedListDxo.java` (declarations)
- `dto/.../admin/user/request/UserListRequest.java`, `user/dxo/UserListDxo.java`
- `dto/.../admin/route_permission/request/RoutePermissionListRequest.java`, `route_permission/dxo/RoutePermissionListDxo.java`

- [ ] **Step F4: Confirm commit log shape**

```bash
git log --oneline -6
```

Expected (newest first):
```
<sha> docs(CLAUDE.md): codify list-endpoint REQUEST/DXO convention
<sha> refactor(api): RoutePermissionController.list uses RoutePermissionListRequest (REQUEST→DXO flow with filters)
<sha> refactor(api): UserController.list uses UserListRequest (REQUEST→DXO flow for GET)
<sha> feat(framework,dto): add Pagination constants + PaginatedListRequest/Dxo shared bases
5230e84 docs(api): list request encapsulation design
... (prior history)
```

Done. Branch carries the new list-endpoint convention end-to-end.
