# RBAC — Màn "Cấu hình quyền" (§3.7) — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-02. Fullstack (BE + FE). Nguồn: CONTEXT §3.7 (màn Cấu hình quyền), §3.8/§10 (cơ cấu tổ chức), §12.3 (permission model). Kéo feature RBAC lên trước P2 theo yêu cầu.

## Mục tiêu

Màn **`/permissions`** cho admin (quyền `permission.manage`) gán quyền cho nhân viên: panel trái = danh bạ NV (cây tổ chức + nhóm nhanh), panel phải = ma trận quyền tick/untick áp cho **tất cả NV đang chọn**. Tận dụng tối đa nền RBAC đã có (grant/deny, effective resolver, HR directory, provisioning).

## Bối cảnh nền đã có (KHÔNG làm lại)

- `HrDirectoryCache` (security): snapshot HR in-memory theo `MaNV`, refresh 30′, fail-soft; `all()` + `findByMaNV()`. `HrEmployee(maNV, hoVaTen, email, boPhan, phongBan, chucDanh, trangThai)`. Nguồn: `http://10.0.9.254:3000/api/hralldata`; dev/test dùng `StubHrDirectoryClient`.
- `user_permissions(user_permission_id, emp_code FK→users, permission_id FK→permissions, effect GRANT|DENY, audit, del_flag)`; UNIQUE `(emp_code, permission_id) WHERE del_flag=0`.
- `EffectiveAuthorityResolver`: effective = `(role_perms ∪ direct_grants) − direct_denies`; đã đọc được role + inherited. `DynamicAuthorizationFilter` kiểm quyền mỗi request.
- API sẵn (`/admin/users/{empCode}/permissions`): GET breakdown (roles, inherited, grants, denies, effective) · POST add GRANT/DENY (self-lock: không DENY `permission.manage` cho chính mình) · DELETE 1 dòng.
- `UserProvisioningService`: tạo `users` row từ portal/HR (dùng khi SSO login).
- `permissions`: 27 code, cột `category` **có trong DB nhưng CHƯA map** vào entity/mapper.
- `roles`/`user_roles`: có bảng, **chưa có entity/API** — v1 **không** quản trị role, chỉ đọc inherited qua resolver sẵn có.

## Quyết định thiết kế

### 0. Gate quyền: hợp nhất `RBAC_MANAGE` → `permission.manage` (chốt 2026-07-02)

Hiện DB tồn tại **2 key trùng ý nghĩa**: `RBAC_MANAGE` (cũ, đã gán role ADMIN + gate 8 route `/admin/route-permissions*` + `/admin/users/*/permissions*`) và `permission.manage` (seed từ `20260626000000` theo CONTEXT §12.3, **mồ côi** — chưa gán role/route nào). Nếu giữ cả 2, ma trận §3.7 sẽ hiển thị ô `permission.manage` không có tác dụng thật → bẫy cho admin.

**Quyết định: hợp nhất về `permission.manage` bằng migration rename** (rẻ vì `route_permissions`/`role_permissions`/`user_permissions` tham chiếu `permission_id`, không phải chuỗi code):

1. Xoá row `permission.manage` mồ côi (chưa ai tham chiếu).
2. `UPDATE permissions SET permission_code='permission.manage', permission_name='Cấu hình quyền người dùng', category='Hệ thống' WHERE permission_code='RBAC_MANAGE'` → mọi route/role-assignment/grant-deny cũ **tự đi theo id**, ADMIN giữ nguyên quyền.
3. Code đổi theo: giá trị chuỗi trong `EPermissionCode` (self-lock dùng enum nên ăn theo), seed `data.sql` test + các test assert chuỗi `RBAC_MANAGE`, FE nếu có check code này.

> `USER_READ`/`USER_WRITE` (legacy, gate `/admin/users*`) giữ nguyên — ngoài phạm vi.

### 0b. Bật method security thật (`@PreAuthorize`) — chốt 2026-07-02

**Phát hiện:** toàn bộ `@PreAuthorize` hiện **không có hiệu lực** — không có `@EnableMethodSecurity` ở đâu, và `JwtAuthenticationFilter` set authorities rỗng có chủ đích (bằng chứng chéo: nếu method security đang bật thì mọi request đã 403 vì authorities rỗng). Lớp gate thật duy nhất là `DynamicAuthorizationFilter`. Note trong plan `2026-06-27-mold-backbone.md` ("test 403 dựa vào @PreAuthorize") là sai — test pass nhờ seed `route_permissions` trong `data.sql`.

**Quyết định: làm cho `@PreAuthorize` chạy thật** (defense in depth — `route_permissions` sửa được lúc runtime qua CRUD API nên có rủi ro fail-open khi dữ liệu sai; annotation là sàn cứng code-level):

- Thêm `@EnableMethodSecurity` (application/api hoặc security-core auto-config).
- `DynamicAuthorizationFilter` sau khi `resolver.resolve(empCode)` → **set lại `Authentication` với effective authorities** (kết quả đã cache, chi phí ~0).
- **SUPERADMIN**: bypass filter nên không có authorities → nạp **toàn bộ permission codes** làm authorities (đọc từ catalog, cacheable) để `hasAuthority(...)` pass; không sửa annotation từng chỗ.
- Public/whitelist path không qua filter → không có authorities: hiện không có controller whitelist nào gắn `@PreAuthorize` (giữ nguyên tắc này).

### 1. Kiến trúc cache (2 cache riêng biệt trong luồng kiểm quyền)

- **Cache A — route→quyền** (`RoutePermissionPolicy`): giữ nguyên (list in-memory + `@Scheduled` 60s). Không đổi.
- **Cache B — user→tập quyền** (`effectiveAuthorities`): **chuyển sang Spring Cache**.
  - Thêm `spring-boot-starter-cache` + `CaffeineCacheManager` (bean cấu hình tập trung), cache `effectiveAuthorities` TTL 30s + max-size.
  - `EffectiveAuthorityResolver.resolve(empCode)` → `@Cacheable("effectiveAuthorities", key="#empCode")` (thay cache Caffeine thủ công hiện tại).
  - Mọi service đổi quyền của 1 NV → `@CacheEvict("effectiveAuthorities", key="#empCode")` → **hiệu lực tức thì**, không chờ 30s, không cần ApplicationEvent.
  - Business layer chỉ phụ thuộc **tên cache** + `CacheManager` chung (decoupled với module security).
- **KHÔNG** bật MyBatis L2 (cache dòng thô, evict cả namespace — sai granularity, chồng tầng gây stale). MyBatis L1 để mặc định.
- **Caveat:** Caffeine là cache cục bộ từng instance → `@CacheEvict` chỉ xoá node hiện tại. Deploy 1 instance (Compose) → đúng; nhiều instance sau này cần Redis/broadcast (ghi nhận, ngoài phạm vi).

### 2. Danh bạ nhân viên (panel trái)

- Nguồn: `HrDirectoryCache.all()`. **Lọc bỏ NV đã nghỉ**: chỉ giữ NV `trangThai = "Bình thường"`, loại `trangThai = "Đã nghỉ việc"` (đây là 2 giá trị duy nhất trong HR; blacklist "Đã nghỉ việc" để status khác — nếu HR thêm sau — vẫn hiện). Lọc tại `EmployeeDirectoryService` khi dựng cây; hằng giá trị đặt trong constant.
  - Ghi chú edge: NV đã nghỉ nhưng còn `user_permissions` cũ → không hiện trong màn (không revoke qua UI được), nhưng vô hại vì NV nghỉ không login được.
- Cây 2 cấp: `PhongBan` (cấp 1) → `BoPhan` (cấp 2) → NV. Click `PhongBan` → hiện tất cả NV thuộc phòng ban đó.
- Search: ô global (lọc toàn bộ theo tên/`MaNV`) + search trong từng phòng ban.
- Checkbox chọn nhiều NV; footer "X NV đã chọn".
- Endpoint: `GET ${endpoint.admin.employees}` → cây group sẵn `[{ phongBan, boPhans:[{ boPhan, employees:[{ maNV, hoVaTen, chucDanh, trangThai }] }] }]`. Gate `permission.manage`.

### 3. Nhóm quyền nhanh (panel trái, v1 — KHÔNG hoãn)

Lưu sẵn **tập nhân viên** để chọn lại nhanh (KHÔNG phải bó quyền).

- Bảng mới:
  - `permission_groups(id PK, name, created_by/at, updated_by/at, del_flag)`; UNIQUE `(name) WHERE del_flag=0`.
  - `permission_group_members(id PK, group_id FK→permission_groups, emp_code VARCHAR(50), audit, del_flag)`; UNIQUE `(group_id, emp_code) WHERE del_flag=0`. `emp_code` là **tham chiếu HR, KHÔNG FK→users** (thành viên có thể chưa provision).
- API (gate `permission.manage`):
  - `GET ${endpoint.admin.permission_group.list}` → `[{ id, name, memberCount, empCodes:[] }]`.
  - `POST ${endpoint.admin.permission_group.create}` `{ name, empCodes:[] }` → 409 nếu trùng name.
  - `DELETE ${endpoint.admin.permission_group.delete}` (soft-delete group + members).
- FE: list nhóm (click → chọn lại toàn bộ member trong cây), tạo nhóm từ tập đang chọn, xoá nhóm.

### 4. Ma trận quyền (panel phải) — chỉ hiện khi ≥1 NV chọn

- Cột nhóm theo `permissions.category` (8 nhóm §3.7). Cần **prefactor map `category`** vào entity/mapper.
- Catalog: `GET ${endpoint.admin.permissions}` → `[{ category, permissions:[{ code, name }] }]` (loại permission `del_flag=1`). Gate `permission.manage`.
- Trạng thái tick cho tập NV đang chọn: `POST ${endpoint.admin.permission_state}` `{ empCodes:[] }` → mỗi NV `{ empCode, effective:[], inheritedFromRole:[], directGrants:[], directDenies:[] }` (tái dùng logic breakdown của `viewUserPermissions`). FE tổng hợp:
  - Tất cả NV có → **tick**; không ai có → **untick**; trộn → **indeterminate** (tri-state).
  - Quyền do **role** (inheritedFromRole) cho mọi NV chọn → tick + **khóa** (chỉ xem; đa số NV không có role).

### 5. Áp quyền (bulk toggle)

- `POST ${endpoint.admin.permission_bulk_toggle}` `{ empCodes:[], permissionCode, desired: boolean }`. Gate `permission.manage`.
- Reconcile **mỗi NV** so với role baseline của chính họ:
  - `desired=true`: nếu đang có DENY row → xoá; nếu chưa effective (không do role) và chưa có GRANT → thêm GRANT. (Nếu đã effective do role → no-op.)
  - `desired=false`: nếu effective do GRANT trực tiếp → xoá GRANT; nếu effective do role → thêm DENY (override).
- **Self-lock guard** giữ nguyên: không tắt `permission.manage` cho chính admin đang thao tác (409/`ECONFLICT`).
- **Provision-on-assign**: NV chưa có trong `users` → gọi `UserProvisioningService` tạo row từ `HrDirectoryCache` trước khi ghi (thoả FK).
- **Xử lý theo từng NV, không fail cả batch vì 1 NV lỗi**: trả `{ applied:[empCode], skipped:[{empCode, reason}] }`.
- Sau mỗi NV đổi → `@CacheEvict("effectiveAuthorities", key=empCode)`.
- `permissionCode` không tồn tại → 400; `empCodes` không có trong HR directory → skip + reason.

### 6. Prefactor: map `permissions.category`

- Migration category: sau rename (§0), `permission.manage` đã có category `Hệ thống`; các code nghiệp vụ khác đã có category từ `20260626000000`. Chỉ cần đảm bảo không còn permission active thiếu `category` (legacy `USER_READ`/`USER_WRITE` → set category `Hệ thống` hoặc chấp nhận nhóm "Khác").
- Regenerate entity **an toàn** (chỉ `permissions` + bảng mới `permission_groups`/`permission_group_members`): `Permission.java` + `PermissionMapper.xml` (+ `Column` enum + `Base_Column_List`) có `category`. Verify mỗi mapper 1 `BaseResultMap`, không corrupt mapper khác.

### 7. Frontend

- Feature `src/features/permissions/`: `api/adminPermissionApi.ts`, composables (`useEmployeeDirectory`, `usePermissionMatrix`, `usePermissionGroups`), components (`EmployeeDirectoryTree.vue`, `QuickGroupsSection.vue`, `PermissionMatrix.vue`).
- `src/pages/PermissionsPage.vue`: layout 2 panel (trái 320px), orchestrate. Route `/permissions` + nav "Cấu hình quyền" đã có.
- Tri-state checkbox (Nuxt UI), search, multi-select, "Chọn tất cả" mỗi nhóm, apply gọi bulk-toggle → refetch state các NV chọn.

## Kiến trúc / ranh giới module (BE)

- **security/core**: `EffectiveAuthorityResolver` `@Cacheable`; cấu hình `CacheManager` (hoặc đặt ở application config dùng chung). `HrDirectoryCache` giữ nguyên.
- **business-implementation**: service mới `EmployeeDirectoryService` (đọc HrDirectoryCache → cây), `PermissionCatalogService` (catalog theo category), mở rộng `UserPermissionService` (`stateFor(empCodes)`, `bulkToggle(...)`, `@CacheEvict`), `PermissionGroupService` (CRUD nhóm). Provisioning reuse.
- **application/api**: controllers mới trong `controller/admin` — `EmployeeDirectoryController`, `PermissionCatalogController`, `PermissionGroupController`; mở rộng `UserPermissionController` (state + bulk-toggle) hoặc controller riêng. Endpoint path khai trong `endpoint.yml`.
- **route_permissions seed**: mọi endpoint mới (servletPath, không `/api/v1`) → `permission.manage`; migration seed + coverage verifier phải xanh.

## Data flow (kiểm quyền — không đổi hành vi)

```
request → DynamicAuthorizationFilter
  ├─ RoutePermissionPolicy.requiredPermission(method, path)   [Cache A: in-memory + 60s]
  ├─ EffectiveAuthorityResolver.resolve(empCode)              [Cache B: Spring @Cacheable, evict khi đổi quyền]
  └─ effective.contains(required) ? pass : 403
```

## Error handling

- Thiếu `permission.manage` → 403 (qua filter).
- Self-lock (tắt `permission.manage` của chính mình) → 409 `ECONFLICT`.
- `permissionCode` sai → 400. Tên nhóm trùng → 409.
- HR API down: `HrDirectoryCache` fail-soft giữ snapshot cũ; nếu snapshot rỗng lúc khởi động → danh bạ rỗng (log cảnh báo).

## Testing

- **BE integration** (H2, stub HR):
  - Rename `permission.manage`: route cũ `/admin/route-permissions*` vẫn gate đúng, ADMIN vẫn truy cập được, user thường 403; self-lock theo code mới.
  - Method security: `@PreAuthorize` chặn thật (user có quyền qua filter nhưng thiếu authority annotation → 403); SUPERADMIN pass mọi `@PreAuthorize`.
  - Catalog: trả đủ quyền group theo category; `permission.manage` thuộc category `Hệ thống`.
  - Directory: cây PhongBan→BoPhan→NV từ stub HR; stub có ≥1 NV `"Đã nghỉ việc"` → assert NV đó **không** xuất hiện trong cây.
  - State: breakdown đúng cho 1 NV (grant/deny/inherited/effective) + tập nhiều NV.
  - Bulk-toggle: desired=true thêm GRANT / gỡ DENY; desired=false gỡ GRANT / thêm DENY khi do role; self-lock 409; provision-on-assign tạo users row; skip empCode lạ.
  - **Cache evict**: sau bulk-toggle, `resolve(empCode)` phản ánh ngay (không chờ TTL).
  - Permission-groups CRUD + 409 trùng name + RBAC 403.
- **FE**: typecheck 0 lỗi.

## Vertical slices (để `to-issues` chẻ sau)

0. **Prefactor**: hợp nhất `RBAC_MANAGE`→`permission.manage` (§0) + bật method security thật (§0b) + map `permissions.category` + Spring Cache (`effectiveAuthorities` @Cacheable/@CacheEvict) + `GET /admin/permissions` catalog.
1. **Danh bạ**: `GET /admin/employees` + FE panel trái (cây + search + multi-select).
2. **Ma trận + apply** (lõi): `POST /admin/permissions/state` + `POST /admin/permissions/bulk-toggle` (reconcile + provision + self-lock + evict) + FE panel phải.
3. **Nhóm quyền nhanh**: bảng + CRUD + FE section.

## Ngoài phạm vi (v1)

- Quản trị role (CRUD role, gán role cho user, gán permission cho role).
- Quản lý `route_permissions` (đã có API riêng).
- Đồng bộ cache đa-instance (Redis).
