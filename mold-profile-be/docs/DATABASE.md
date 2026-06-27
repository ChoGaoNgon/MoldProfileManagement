# Database — Quản lý Hồ sơ Khuôn (HTMP)

> **Nguồn sự thật:** các migration trong `mybatis-schema-migration/.../migration/scripts/` (PostgreSQL 16). Test chạy trên H2 (`MODE=PostgreSQL`) với `application/api/src/test/resources/schema.sql` mirror lại shape này.
> **Trạng thái (cập nhật 2026-06-27):** mới có nền **identity + RBAC** (sau refactor SSO/empCode). **Chưa có bảng nghiệp vụ khuôn** (Mold, thử khuôn, bàn giao, sự cố, bảo trì, shot, tài liệu…) — sẽ thêm ở các phase sau.

## Quy ước chung

- **Định danh người dùng = `emp_code`** (VARCHAR, = MaNV). Mọi FK tới người dùng dùng `emp_code`, KHÔNG dùng id số. `portal_uid` chỉ để query codien (gate), **không** là khoá ngoại.
- **Soft delete:** cột `del_flag SMALLINT` (0 = active, 1 = deleted). Mọi truy vấn lọc `del_flag = 0`.
- **Audit:** `created_by` / `updated_by` kiểu **VARCHAR(50)** = `emp_code` người thao tác (hoặc `'system'` khi seed/không có phiên). `created_at` / `updated_at` TIMESTAMP, do `AuditInterceptor` tự điền.
- **Authority string:** `permission_code` = quyền dùng trong `@PreAuthorize('hasAuthority(...)')`; role map thành `ROLE_<role_code>`.
- **SUPERADMIN**: KHÔNG nằm trong DB — role này đến từ cookie portal; người dùng SUPERADMIN **bypass** toàn bộ kiểm quyền (hiệu lực permission = `*`).

## Sơ đồ quan hệ (ERD)

```mermaid
erDiagram
    users ||--o{ user_roles : "có vai trò"
    roles ||--o{ user_roles : "gán cho user"
    roles ||--o{ role_permissions : "có quyền"
    permissions ||--o{ role_permissions : "thuộc role"
    users ||--o{ user_permissions : "override quyền"
    permissions ||--o{ user_permissions : "đối tượng"
    permissions ||--o{ route_permissions : "bảo vệ route"

    users {
        varchar  emp_code PK "= MaNV"
        bigint   portal_uid "uid cookie (codien gate)"
        varchar  full_name
        varchar  email
        smallint active
        smallint del_flag
    }
    roles {
        bigint  role_id PK
        varchar role_code UK
        varchar role_name
    }
    permissions {
        bigint  permission_id PK
        varchar permission_code UK
        varchar permission_name
        varchar category
    }
    user_roles {
        varchar emp_code PK,FK
        bigint  role_id PK,FK
    }
    role_permissions {
        bigint role_id PK,FK
        bigint permission_id PK,FK
    }
    user_permissions {
        bigint  user_permission_id PK
        varchar emp_code FK
        bigint  permission_id FK
        varchar effect "GRANT|DENY"
    }
    route_permissions {
        bigint  route_id PK
        varchar http_method
        varchar path_pattern
        bigint  permission_id FK
    }
```

## Danh sách bảng

| Bảng | Vai trò | Khoá chính |
|---|---|---|
| `users` | Người dùng cục bộ (provision từ SSO) | `emp_code` |
| `roles` | Vai trò RBAC | `role_id` |
| `permissions` | Danh mục quyền (24 quyền nghiệp vụ + quyền hệ thống) | `permission_id` |
| `user_roles` | N–N: user ↔ role | `(emp_code, role_id)` |
| `role_permissions` | N–N: role ↔ permission | `(role_id, permission_id)` |
| `user_permissions` | Override quyền theo từng user (GRANT/DENY) | `user_permission_id` |
| `route_permissions` | Map `method + path` → quyền yêu cầu (authz động) | `route_id` |

> Ngoài ra có bảng `changelog` do **mybatis-migrations** tự tạo để theo dõi migration đã chạy — là metadata công cụ, không thuộc schema ứng dụng.

---

## Chi tiết từng bảng

### `users` — người dùng cục bộ
Provision tự động mỗi lần SSO bootstrap (`UserProvisioningServiceImpl`); không có CRUD admin tạo user.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `emp_code` | VARCHAR(50) | **PK** | Mã nhân viên (MaNV) — định danh chính, dùng làm FK khắp nơi |
| `portal_uid` | BIGINT | null | uid lấy từ cookie portal; **chỉ** để query codien gate |
| `full_name` | VARCHAR(255) | null | Họ tên, đồng bộ từ HR directory |
| `email` | VARCHAR(255) | null | Email, đồng bộ từ HR |
| `active` | SMALLINT | NOT NULL, default 1 | Cờ kích hoạt |
| `created_by` / `updated_by` | VARCHAR(50) | null | empCode/`system` (audit) |
| `created_at` / `updated_at` | TIMESTAMP | NOT NULL, default now | (audit) |
| `del_flag` | SMALLINT | NOT NULL, default 0 | Soft delete |

### `roles` — vai trò
| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `role_id` | BIGINT | **PK**, identity | |
| `role_code` | VARCHAR(50) | **UNIQUE**, NOT NULL | Mã role (vd `ADMIN`, `USER`) → authority `ROLE_<code>` |
| `role_name` | VARCHAR(255) | NOT NULL | Tên hiển thị |
| audit + `del_flag` | | | như trên |

### `permissions` — danh mục quyền
| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `permission_id` | BIGINT | **PK**, identity | |
| `permission_code` | VARCHAR(100) | **UNIQUE**, NOT NULL | Mã quyền (vd `mold.view`) = authority string |
| `permission_name` | VARCHAR(255) | NOT NULL | Tên hiển thị |
| `category` | VARCHAR(50) | null | Nhóm hiển thị ở UI phân quyền (§3.7). ⚠️ **Chỉ tồn tại ở DB (migration + test schema), CHƯA map trong entity `Permission`/`PermissionMapper`** — chủ ý hoãn vì Milestone A chưa có consumer; thêm field vào entity khi build UI §3.7 (xem "Ghi chú"). |
| audit + `del_flag` | | | như trên |

### `user_roles` — N–N user ↔ role (bảng nối)
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `emp_code` | VARCHAR(50) | **PK**, FK → `users(emp_code)` |
| `role_id` | BIGINT | **PK**, FK → `roles(role_id)` |

Không có cột audit / del_flag (membership thuần).

### `role_permissions` — N–N role ↔ permission (bảng nối)
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `role_id` | BIGINT | **PK**, FK → `roles(role_id)` |
| `permission_id` | BIGINT | **PK**, FK → `permissions(permission_id)` |

Không có cột audit / del_flag.

### `user_permissions` — override quyền theo user
Cho phép GRANT thêm hoặc DENY (chặn) một quyền cụ thể cho một user, ngoài quyền kế thừa từ role.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `user_permission_id` | BIGINT | **PK**, identity | |
| `emp_code` | VARCHAR(50) | NOT NULL, FK → `users(emp_code)` | |
| `permission_id` | BIGINT | NOT NULL, FK → `permissions(permission_id)` | |
| `effect` | VARCHAR(8) | NOT NULL, CHECK `IN ('GRANT','DENY')` | Hướng override |
| audit + `del_flag` | | | như trên |

**Index:** `UNIQUE (emp_code, permission_id) WHERE del_flag = 0` (mỗi user chỉ 1 override active / quyền); `INDEX (emp_code)`.
*(Test H2 dùng unique thường — không partial — để né hạn chế của H2.)*

### `route_permissions` — map route → quyền (authz động)
`DynamicAuthorizationFilter` tra bảng này theo `http_method` + `servletPath` để biết route cần quyền nào.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `route_id` | BIGINT | **PK**, identity | |
| `http_method` | VARCHAR(10) | NOT NULL | GET/POST/PUT/DELETE/`*` |
| `path_pattern` | VARCHAR(255) | NOT NULL | vd `/api/v1/admin/route-permissions/{id}` |
| `permission_id` | BIGINT | NOT NULL, FK → `permissions(permission_id)` | Quyền yêu cầu |
| audit + `del_flag` | | | như trên |

**Index:** `UNIQUE (http_method, path_pattern) WHERE del_flag = 0`; `INDEX (permission_id)`.

---

## Quan hệ & quy tắc nghiệp vụ

- **user ↔ role**: N–N qua `user_roles` (key `emp_code`).
- **role ↔ permission**: N–N qua `role_permissions`.
- **user ↔ permission (override)**: qua `user_permissions` với `effect` GRANT/DENY.
- **route → permission**: N–1 qua `route_permissions.permission_id`.

### Công thức quyền hiệu lực (effective permissions)

```
effective(empCode) = ( quyền_từ_role ∪ direct_GRANT ) − direct_DENY
```
- `quyền_từ_role` = `users → user_roles → roles → role_permissions → permissions`.
- `direct_GRANT` / `direct_DENY` = `user_permissions` của user đó (active).
- **SUPERADMIN** (role từ cookie portal): bỏ qua toàn bộ, hiệu lực = `*`.

Cache: `EffectiveAuthorityResolverImpl` (Caffeine, TTL ~30s); route→permission policy refresh theo `@Scheduled`.

## Seed data (tóm tắt)

- **roles**: `ADMIN`, `USER`.
- **permissions (hệ thống/cũ)**: `USER_READ`, `USER_WRITE`, `RBAC_MANAGE`.
- **permissions (24 quyền nghiệp vụ, có `category`)** — seed ở migration `20260626000000_sso_identity_refactor.sql`:

| Category | Codes |
|---|---|
| Quản lý khuôn | `mold.view`, `mold.create`, `mold.edit`, `mold.delete` |
| Thử khuôn (NMD) | `trial.view`, `trial.record` |
| Bàn giao | `handover.view`, `handover.submit`, `handover.approve` |
| Khuôn sự cố | `incident.view`, `incident.create`, `incident.fix` |
| Bảo trì & bảo dưỡng | `maintenance.view`, `maintenance.record`, `maintenance.config` |
| Nhập số shot SX | `shot.view`, `shot.record` |
| Tài liệu | `document.view`, `document.upload`, `document.create` |
| Hệ thống | `dashboard.view`, `activity.view`, `master.manage`, `permission.manage` |

- **route_permissions**: nội dung là dữ liệu cấu hình (route → quyền), quản trị qua feature `/admin/route-permissions`.

## Lịch sử migration (thứ tự áp dụng)

| File | Nội dung |
|---|---|
| `20200907085932_create_changelog.sql` | bảng changelog (tooling) |
| `20221013045051_create_main_tables.sql` | `users`, `roles`, `permissions`, `user_roles`, `role_permissions` (bản gốc, id số) |
| `20260613120000_add_google_sub_to_users.sql` | thêm `users.google_sub` (sau này bị bỏ) |
| `20260618000000_add_user_permissions.sql` | `user_permissions` |
| `20260618000001_add_route_permissions.sql` | `route_permissions` + quyền `RBAC_MANAGE` |
| `20260626000000_sso_identity_refactor.sql` | **Refactor SSO**: `users` PK→`emp_code` (+`portal_uid`/`full_name`/`email`/`active`, bỏ password/google_sub), re-key `user_roles`/`user_permissions` theo emp_code, audit cột → VARCHAR, thêm `permissions.category` + seed 24 quyền |

## Ghi chú / việc còn lại

- **Chưa có bảng nghiệp vụ khuôn** — đây mới là nền identity/RBAC. Domain (Mold, maintenance, handover, incident, shot, document…) thêm sau theo `CONTEXT.md`.
- **codien (MySQL, read-only)** là DB ngoài, **không** thuộc schema này — chỉ được query qua gate (`MoldProfileAccessGate`) để kiểm quyền truy cập app; không có FK tới nó.
- Một số `route_permissions` seed cũ trỏ tới `/admin/users` (CRUD đã gỡ ở refactor SSO) — nên rà/cập nhật dữ liệu route_permissions cho khớp tập endpoint hiện tại khi triển khai.
- **Lệch code↔DB đã biết:** cột `permissions.category` có trong DB nhưng **chưa được map** vào entity `Permission` + `PermissionMapper` (generated). Hệ quả: API hiện tại không đọc/ghi/sắp xếp theo `category`. Khi làm UI phân quyền §3.7, cần thêm field `category` (String) vào `Permission.java` (+ `Column` enum) và `PermissionMapper.xml` BaseResultMap — hoặc regenerate entity qua `mybatis-generator`.
