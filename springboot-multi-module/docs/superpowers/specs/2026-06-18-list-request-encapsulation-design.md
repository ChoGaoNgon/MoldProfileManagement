# List Request encapsulation — design

**Status:** Draft (awaiting user review)
**Date:** 2026-06-18
**Branch:** `feat/google-oauth` (in-place)
**Implementation:** single plan, 4 tasks → 4 commits

## 1. Goal

Encapsulate GET list-endpoint query parameters (`pageNum`, `pageSize`, filters) into REQUEST objects that extend a shared `PaginatedListRequest` base, validated via `@Valid` and processed through the same `bindingResultWithValidate(BindingResult, REQUEST, service::method)` flow as POST/PUT endpoints. Eliminate scattered `@RequestParam(defaultValue=...)` annotations and centralize pagination defaults + caps.

**Trigger:** Current codebase has 2 list endpoints (`UserController.list`, `RoutePermissionController.list`) using `@RequestParam` directly, with inconsistent defaults (`pageSize=10` vs `pageSize=20`). The convention drift will only grow as more list endpoints land.

## 2. Decisions (resolved during brainstorming)

| ID | Decision |
|----|----------|
| Q1 | **Pagination semantic: `pageNum`/`pageSize`** (1-based count, matches PageHelper API, retains canonical `UserController` style). NOT `offset`/`limit`. |
| Q2 | **Shared base `PaginatedListRequest extends REQUEST`** + per-feature subclass adding filters. NOT composition with `PaginationParams` value object (Spring binds nested objects awkwardly from query string). |
| Q3 | **Shared base `PaginatedListDxo extends DXO`** with flat `pageNum`/`pageSize` fields via inheritance. NOT embedded `PageRequest` sub-object (asymmetric with REQUEST side; PageHelper takes 2 ints natively). |
| Q4 | **Field type `Integer`** + field initializer defaults from `Pagination` constants. Validation: `@NotNull @Min(1)` for `pageNum`; `@NotNull @Min(1) @Max(100)` for `pageSize`. Cap 100 prevents DoS via `?pageSize=10000000`. |

### Alternatives considered and rejected

- **`offset`/`limit` semantics**: would force every service to convert (`pageNum = offset/limit + 1`) before calling `PageHelper.startPage`. Doesn't justify the migration cost.
- **`String` field type with `@Number` custom annotation** (per user's example): Spring's native `Integer` conversion already handles parsing + 400 on malformed input. Custom `@Number` adds maintenance.
- **Per-feature standalone (no shared base)**: defeats DRY purpose; drift risk (already observed: default 20 vs 10).
- **Composition over inheritance**: nested query-string binding (`?pagination.pageNum=2`) reads awkwardly.

## 3. Architecture

### 3.1 New shared infrastructure

```
framework/src/main/java/jp/co/htkk/framework/constants/Pagination.java    [NEW]
dto/src/main/java/jp/co/htkk/dto/common/PaginatedListRequest.java         [NEW]
dto/src/main/java/jp/co/htkk/dto/common/PaginatedListDxo.java             [NEW]
```

`Pagination` constants:
```java
public static final int DEFAULT_PAGE_NUM  = 1;
public static final int DEFAULT_PAGE_SIZE = 20;
public static final int MAX_PAGE_SIZE     = 100;
```

`PaginatedListRequest` (abstract, extends `REQUEST`):
```java
@NotNull @Min(1)
private Integer pageNum = Pagination.DEFAULT_PAGE_NUM;

@NotNull @Min(1) @Max(Pagination.MAX_PAGE_SIZE)
private Integer pageSize = Pagination.DEFAULT_PAGE_SIZE;
```

`PaginatedListDxo` (abstract, extends `DXO`):
```java
private Integer pageNum;
private Integer pageSize;
```

### 3.2 Refactor `UserController.list` (no filter)

```
dto/.../admin/user/request/UserListRequest.java   [NEW] empty subclass + toDxo()
dto/.../admin/user/dxo/UserListDxo.java           [NEW] empty subclass + toPrm() returns null

business/business-interface/.../UserService.java
  Before: Page<User> listUsers(int pageNum, int pageSize);
  After:  Page<User> listUsers(UserListDxo dxo);

business/business-implementation/.../UserServiceImpl.java
  Update method signature; replace pageNum/pageSize with dxo.getPageNum()/getPageSize()

application/api/.../UserController.java
  Replace 2 @RequestParam with @Valid UserListRequest request, BindingResult bindingResult
  Cast (Page<User>) bindingResultWithValidate(...)
```

### 3.3 Refactor `RoutePermissionController.list` (with filters)

```
dto/.../admin/route_permission/request/RoutePermissionListRequest.java  [NEW]
  fields: method, pathLike; toDxo()

dto/.../admin/route_permission/dxo/RoutePermissionListDxo.java          [NEW]
  fields: method, pathLike; toPrm() returns null

business/business-interface/.../RoutePermissionService.java
  Before: Page<...> listRoutePermissions(String, String, int, int);
  After:  Page<...> listRoutePermissions(RoutePermissionListDxo dxo);

business/business-implementation/.../RoutePermissionServiceImpl.java
  Use dxo accessors throughout (single-line body change)

application/api/.../RoutePermissionController.java
  Replace 4 @RequestParam with @Valid RoutePermissionListRequest + BindingResult
```

### 3.4 Tests

Test query strings **stay identical** (`?pageNum=1&pageSize=20&pathLike=...`) — Spring binds query params to REQUEST object fields automatically. Response shape unchanged. No assertion changes expected unless tests hardcode count expectations dependent on `pageSize=10` default of the old `UserController.list`.

### 3.5 CLAUDE.md rule update

Three insertions in "Coding rules / quy ước → Feature CRUD pattern" sub-section:

1. **Item 3 (Validate flow)** — Add sub-bullet covering list endpoints: REQUEST/DXO shared bases, `@Valid <X>ListRequest request, BindingResult bindingResult`, ban on `@RequestParam(defaultValue=...)` for pagination.
2. **Item 8 (Soft delete + constants)** — Add bullet on pagination constants (`Pagination.DEFAULT_PAGE_NUM`/`DEFAULT_PAGE_SIZE`/`MAX_PAGE_SIZE`).
3. **Anti-pattern checklist** — Add explicit anti-pattern: scattered `@RequestParam(value="pageNum", defaultValue="1") int pageNum, @RequestParam(value="pageSize", defaultValue="10") int pageSize` in controller.

## 4. Layer templates (canonical shapes)

### 4.1 REQUEST template

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class <Entity>ListRequest extends PaginatedListRequest {

    @Schema(description = "...", example = "...")
    private String <filterField>;   // optional filters

    @Override
    public <Entity>ListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        <Entity>ListDxo dxo = new <Entity>ListDxo();
        dxo.setPageNum(this.getPageNum());
        dxo.setPageSize(this.getPageSize());
        dxo.set<FilterField>(this.<filterField>);
        return dxo;
    }
}
```

### 4.2 DXO template

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class <Entity>ListDxo extends PaginatedListDxo {

    private String <filterField>;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
```

### 4.3 Controller list method template

```java
@SuppressWarnings("unchecked")
@Operation(summary = "List <entities>")
@GetMapping(value = "${endpoint.admin.<entity>.list}")
public ResponseEntity<<Entity>ListResponse> list(
        @Valid <Entity>ListRequest request,
        BindingResult bindingResult)
        throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    Page<<EntityProjection>> page =
        (Page<<EntityProjection>>) bindingResultWithValidate(bindingResult, request, service::list<Entity>);
    return ResponseEntity.status(HttpStatus.OK).body(<Entity>ListResponse.of(page));
}
```

### 4.4 Service interface template

```java
Page<<EntityProjection>> list<Entity>(<Entity>ListDxo dxo);
```

### 4.5 Service impl template

```java
@Override
public Page<<EntityProjection>> list<Entity>(<Entity>ListDxo dxo) {
    return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
            .doSelectPage(() -> mapper.<query>(dxo.get<Filter>(), ...));
}
```

## 5. Implementation plan (high-level)

| # | Task | Files | Complexity |
|---|------|-------|------------|
| LT1 | Framework + dto common bases | `Pagination` + `PaginatedListRequest` + `PaginatedListDxo` (3 new) | S |
| LT2 | `UserController.list` refactor | `UserListRequest`, `UserListDxo` (new); `UserService`, `UserServiceImpl`, `UserController` (modify) | S |
| LT3 | `RoutePermissionController.list` refactor | `RoutePermissionListRequest`, `RoutePermissionListDxo` (new); `RoutePermissionService`, `RoutePermissionServiceImpl`, `RoutePermissionController` (modify) | S |
| LT4 | CLAUDE.md rule update | `CLAUDE.md` (3 insertions) | XS |

### 5.1 Commit log target

```
[1] feat(framework,dto): add Pagination constants + PaginatedListRequest/Dxo shared bases  [LT1]
[2] refactor(api): UserController.list uses UserListRequest (REQUEST→DXO flow for GET)     [LT2]
[3] refactor(api): RoutePermissionController.list uses RoutePermissionListRequest          [LT3]
[4] docs(CLAUDE.md): codify list-endpoint REQUEST/DXO convention                           [LT4]
```

### 5.2 Test safety net

- After each commit: `mvn -pl application/api -am test` must keep **44/44** green.
- Behavior unchanged — only parameter shape changes. Test query strings remain `?pageNum=X&pageSize=Y&...`.
- Verify response status + JSON path assertions still pass; no hardcoded count expectations tied to `pageSize=10`.

## 6. Risks

| Risk | Mitigation |
|------|------------|
| Spring `@Valid` validation may not auto-activate without `@ModelAttribute` | Spring auto-treats non-body method param as model attribute and processes `@Valid`. Verified by precedent in Spring Boot 3 + jakarta.validation. Tests confirm. |
| Lombok `@EqualsAndHashCode` callSuper warning on subclasses | Use `@EqualsAndHashCode(callSuper = true)` annotation explicitly. |
| Casting `(Page<X>) bindingResultWithValidate(...)` triggers unchecked warning | Add `@SuppressWarnings("unchecked")` on controller method (matches POST controller precedent). |
| `UserController.list` default changes 10 → 20 | Test seed has 2 users; both 10 and 20 page sizes return full set; no assertions break. |
| Backward incompat for any frontend using `?page=1` instead of `?pageNum=1` | Base template has no live frontend; admin endpoints only. Safe. |
| Inheritance + `@Data` mutable bases may break test setup using positional constructors | None of current tests construct REQUEST/DXO directly; they post JSON. No impact. |

## 7. Out of scope

- Cursor-based pagination (keyset, opaque cursor) — YAGNI.
- Filter DSL / query language — YAGNI.
- Pagination response wrapping changes (already handled by `PageMeta`).
- Migration of any frontend client (no live frontend).
- Adding more list endpoints — separate work.
