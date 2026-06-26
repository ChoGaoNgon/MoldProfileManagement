# Thiết kế: Xác thực SSO (cookie portal) + RBAC nền cho Mold Profile

> Spec NỀN (foundation) cho sub-project **RBAC + Auth** — phase đầu của roadmap HTMP Mold Profile.
> Ngày: 2026-06-26. Nguồn: brainstorm từ `CONTEXT.md` + `mold-profile-fe/docs/LUONG_XAC_THUC.md` + dữ liệu thật do chủ dự án cung cấp.

## 1. Bối cảnh & vấn đề

Dự án có **3 mô tả auth/permission mâu thuẫn**: CONTEXT.md §12 (self-login user/pass + refresh token), backend đã code (password login + RBAC route/permission), và `LUONG_XAC_THUC.md` (cookie SSO từ portal). `CONTEXT.md §19` trỏ sang `LUONG_XAC_THUC.md` → đây là hướng mới nhất.

**Quyết định nền (đã chốt khi brainstorm):**

| # | Quyết định |
|---|---|
| 1 | **Authentication = cookie SSO** từ portal cùng domain. KHÔNG có màn login. → **gỡ password-login** đã code. |
| 2 | **Authorization = RBAC local** (giữ RBAC đã code). SPM/codien chỉ cấp gate thô. |
| 3 | **Gate** lấy từ **codien (MySQL)**: SUPERADMIN → check **tồn tại uid**; user thường → check **MOLD_PROFILE**. |
| 4 | **Danh sách NV + cây tổ chức** lấy từ **HR API public** `http://10.0.9.254:3000/api/hralldata`, cache in-memory, reload 30'. |
| 5 | **Mô hình quyền 2**: "nhóm quyền" = `roles` (mang quyền, NV ∈ nhiều nhóm → **union**), + `user_permissions` grant/deny đè lên. |
| 6 | **Định danh xuyên suốt = `MaNV` (String empCode)**; `uid` (numeric) chỉ để query codien. |
| 7 | Tập 24 permission key là **seed mặc định, động** (thêm/bớt trong DB). |

## 2. Kiến trúc & nguồn dữ liệu

| Nguồn | Vai trò | Cơ chế |
|---|---|---|
| Cookie `access_token` (portal cùng domain) | Danh tính: `sub`(MaNV), `uid`, `role` | decode JWT, **KHÔNG verify chữ ký** |
| **codien** (MySQL `apps.htmp.vn:3306`) | Gate `MOLD_PROFILE` / tồn tại uid | datasource #2 (read-only), query theo `uid` |
| **HR API** `http://10.0.9.254:3000/api/hralldata` (public, no-auth, trả **mảng**) | NV + cây tổ chức (§3.7), tên/email | cache in-memory, reload 30' |
| **Postgres local** | Domain khuôn + RBAC local (nhóm/quyền theo MaNV) | datasource #1 (chính) |

Nguyên tắc: SSO chỉ trả lời "ai là user"; phân quyền chi tiết do **RBAC local** quyết. **Fail-closed**: codien lỗi/timeout → từ chối.

### Mẫu dữ liệu (thật)

Cookie JWT payload:
```json
{ "sub": "HP4667", "role": "SUPERADMIN", "uid": 6925, "token_type": "access", "iat": 1782463097, "exp": 1782464897 }
```
HR API item (`sub` = `MaNV`):
```json
{ "MaNV": "HP0001", "HoVaTen": "Nguyễn Văn Hào", "Email": "", "ChucDanh": "Giám đốc",
  "BoPhan": "Ban Giám đốc", "PhongBan": "Công ty Cổ phần HTMP", "TrangThai": "Bình thường", ... }
```

## 3. Authentication — luồng bootstrap

Điểm DUY NHẤT đọc cookie là endpoint bootstrap. Mọi API khác bảo vệ bằng **JWT local** (filter hiện có).

```
FE load (cookie access_token sẵn có cùng domain)
  → GET /api/v1/auth/session            (whitelist — không cần Bearer)
     BE (SsoBootstrapService):
       1. PortalTokenReader.read(cookie) → decode JWT KHÔNG verify → { sub(MaNV), uid, role }
       2. Gate qua MoldProfileAccessGate (codien, theo uid):
            • role = SUPERADMIN → exists(uid)?       → có: FULL (bỏ qua RBAC local)
            • role ≠ SUPERADMIN → hasMoldProfile(uid)? → có: dùng RBAC local
            • codien lỗi/timeout                       → 401/403 (fail-closed)
       3. HrDirectoryCache.findByMaNV(sub) → HoVaTen, Email, BoPhan…
       4. Provision/load users theo emp_code = MaNV (lazy upsert, cache tên/email)
       5. effective permissions:
            • SUPERADMIN → toàn quyền (gồm permission.manage)
            • thường      → EffectiveAuthorityResolver.resolve(empCode)  = union(roles) ∪ grants − denies
       6. JwtTokenService cấp JWT local (ký bằng app.security.jwt.secret) chứa empCode + cờ superadmin + authorities
       7. trả { token, user{ empCode, fullName, role, superadmin }, permissions[] }
  → FE lưu token (Pinia auth store) → gắn Authorization: Bearer cho request sau
```

- **Request API sau đó:** `JwtAuthenticationFilter` (validate JWT local) → `DynamicAuthorizationFilter` (route_permission → check permission). SUPERADMIN (cờ trong token) → cho qua mọi route.
- **JWT local hết hạn:** FE gọi lại `/auth/session` (cookie vẫn còn) để cấp lại. **Không refresh token riêng.**
- **Cookie:** tên `access_token`, decode (jjwt parse unsigned / base64 payload) — rào chắn thật là gate codien + RBAC, KHÔNG phải chữ ký (chưa có public key portal).

## 4. Authorization — RBAC local (Mô hình 2)

Tái dùng RBAC đã code; định danh đổi sang `empCode`.

- **Nhóm quyền = `roles`** (mang quyền). NV ∈ nhiều nhóm (`user_roles`) → quyền **cộng dồn (union)** các `role_permissions`.
- **Tinh chỉnh riêng = `user_permissions`** (effect `GRANT`/`DENY`) đè lên: `effective = union(role_permissions) ∪ GRANT − DENY` (DENY thắng).
- `EffectiveAuthorityResolver` hiện có tính đúng công thức này → **tái dùng**, chỉ đổi tham số `resolve(String empCode)` + cache key String.
- **24 key động**: `permissions` là nguồn sự thật; seed 24 key mặc định; thêm/bớt qua `RBAC_MANAGE`.
- **Cột `category`** (mới, nullable) trên `permissions`: gom nhóm hiển thị §3.7 theo dữ liệu (8 mục: Quản lý khuôn, Thử khuôn (NMD), Bàn giao…). Thêm permission mới + set category → tự hiện đúng nhóm, không sửa FE.
- **SUPERADMIN bypass**: token mang cờ `superadmin` → `DynamicAuthorizationFilter` cho qua mọi route, không tính effective. Luôn "có" `permission.manage` (↔ `RBAC_MANAGE`) → thấy menu §3.7 để cấu hình RBAC cho user thường.

> Permission keys (seed): 24 key của CONTEXT §12.3 (`mold.view`, `mold.create`, `trial.record`, `handover.approve`, `incident.fix`, `maintenance.config`, `shot.record`, `document.upload`, `dashboard.view`, `permission.manage`, …). `permission.manage` ↔ dùng lại `RBAC_MANAGE`.

## 5. Identity & provisioning

- **Định danh xuyên suốt = `emp_code` (MaNV, String)** — khóa chung nối cookie(`sub`) ↔ HR(`MaNV`) ↔ bảng quyền. (HR API không có `uid` nên MaNV là khóa duy nhất nối được.)
- `uid` (numeric) **chỉ** dùng query codien (lưu `portal_uid` để đối chiếu).
- **Lazy-provision** 1 row `users` khi: (a) lần đầu SSO, HOẶC (b) lần đầu được gán nhóm/quyền ở §3.7. Tên/email lấy từ `HrDirectoryCache`.
- Không pre-provision toàn bộ HR; tên NV hiển thị mọi nơi vẫn lấy live từ cache theo MaNV.

### Schema thay đổi (greenfield — migration mới)

`users` (revise):
```
emp_code    VARCHAR PRIMARY KEY        -- = MaNV (định danh quyền)
portal_uid  BIGINT                     -- = uid (chỉ gate codien)
full_name   VARCHAR                    -- cache HR.HoVaTen
email       VARCHAR                    -- cache HR.Email (có thể rỗng → fallback notify)
active      SMALLINT
created_by  VARCHAR, created_at, updated_by VARCHAR, updated_at, del_flag
-- BỎ: password, google_sub
```
- `user_roles(emp_code, role_id)`, `user_permissions(emp_code, permission_id, effect)` — key bằng MaNV (đổi cột từ BIGINT → VARCHAR).
- `permissions`: thêm cột `category VARCHAR` + seed 24 key.
- `roles`, `role_permissions`, `route_permissions`: giữ cấu trúc; seed `route_permissions` cho domain endpoint **làm dần theo feature-phase**.
- **Audit toàn hệ**: `created_by`/`updated_by` → **VARCHAR = MaNV** (mọi bảng RBAC + domain sau này). `AuditInterceptor` điền từ `LoginInfo.getEmpCode()`.

## 6. Tích hợp ngoài — 3 port (hexagonal, có stub)

| Port | Hợp đồng | Adapter thật | Stub dev/test |
|---|---|---|---|
| `PortalTokenReader` | đọc cookie `access_token` → `PortalIdentity{ maNV(sub), uid, role }` | decode JWT không verify | đọc từ header/config |
| `MoldProfileAccessGate` | `exists(uid)` · `hasMoldProfile(uid)` | query MySQL codien (datasource #2, read-only) | tập uid trong config |
| `HrDirectoryClient` | `fetchEmployees(): List<HrEmployee>` | GET `…/api/hralldata` (public, trả mảng) | fixture JSON |

- **`HrDirectoryCache`** (singleton): `@PostConstruct` load lúc start + `@Scheduled(fixedDelayString="${app.hr.reload-interval:30m}")` reload; giữ `List<HrEmployee>` + cây tổ chức (từ `PhongBan` → `BoPhan` → NV), swap reference (volatile) khi reload xong; reload lỗi → **giữ snapshot cũ**, log error; khởi động khi HR chết → **không block app**, cache rỗng, thử lại lần sau. **Chỉ `HrDirectoryCache` gọi `HrDirectoryClient`**; mọi nơi khác đọc từ cache.
- **Multi-datasource**: #1 PostgreSQL (chính, domain + RBAC) — config hiện có; #2 MySQL codien (read-only, chỉ cho gate) — DataSource + SqlSessionFactory riêng, scope đúng mapper adapter codien, KHÔNG trộn factory chính.
- Pattern cache khớp `RoutePermissionPolicyImpl` (đã có trong codebase): `@PostConstruct` + `@Scheduled` + giữ snapshot cũ khi lỗi.

### codien — schema & query gate (đã có thật)

codien dùng RBAC riêng (role + per-employee grant/revoke), trả **danh sách CODE quyền toàn công ty** theo `:userId = uid` (= `employees.id`). Bảng: `employees(id, role)`, `permissions(id, code)`, `role_permissions(permission_id, role_name)`, `employee_permissions(employee_id, permission_id, is_granted)`.

`hasMoldProfile(uid)` = code `MOLD_PROFILE` có trong kết quả query effective-permission của codien:
```sql
-- (A) quyền theo role, trừ quyền bị thu hồi riêng
SELECT p.code FROM permissions p
JOIN role_permissions rp ON rp.permission_id = p.id
JOIN employees e ON e.role = rp.role_name
WHERE e.id = :userId
  AND NOT EXISTS (SELECT 1 FROM employee_permissions ep
                  WHERE ep.employee_id = :userId AND ep.permission_id = p.id AND ep.is_granted = 0)
UNION
-- (B) quyền cấp riêng cho nhân viên
SELECT p.code FROM permissions p
JOIN employee_permissions ep ON ep.permission_id = p.id
WHERE ep.employee_id = :userId AND ep.is_granted = 1;
```
Adapter có thể chạy nguyên query rồi check `contains("MOLD_PROFILE")`, hoặc dùng biến thể `EXISTS` lọc thẳng `code='MOLD_PROFILE'` cho nhẹ. `exists(uid)` (cho SUPERADMIN) = `SELECT 1 FROM employees WHERE id = :userId`. Các code khác (ASSET_BORROW…, CUSTOMER…) **không liên quan** mold-profile → bỏ qua; 24 key fine-grained vẫn quản local.

## 7. Thay đổi code hiện có

- ❌ Gỡ password-login: `AuthController POST /auth/login`, `LoginRequest/LoginResponse`, nhánh xác thực mật khẩu trong `SecurityUserServiceImpl`.
- 🔧 `security-core` đổi định danh `uid:Long` → `empCode:String`: `JwtPrincipal`, `LoginInfo` (`getEmpCode()`), `EffectiveAuthorityResolver.resolve(String)`, cache key, FK RBAC, `AuditInterceptor`.
- ✅ Giữ: `JwtTokenService` (cấp JWT local), `JwtAuthenticationFilter` (validate), `DynamicAuthorizationFilter` + RBAC local (thêm nhánh bypass superadmin).
- ➕ Thêm: `SsoBootstrapController` (`GET /api/v1/auth/session`, whitelist) + `SsoBootstrapService` orchestrate 3 port → provision → cấp JWT.
- (Google OAuth đã gỡ ở lần trước — nhất quán.)
- **FE**: bỏ màn login; `auth` store (Pinia) gọi `/auth/session` lúc app load, lưu JWT, gắn Bearer; re-bootstrap khi 401/JWT hết hạn.

## 8. Ngoài phạm vi (phase sau)

- **Màn §3.7 thật** (UI + endpoint quản nhóm / gán quyền / nhóm quyền nhanh) → phase "Permissions feature". Nền này chỉ cung cấp **model + resolver + provisioning**.
- Domain khuôn (Mold, trial, handover, maintenance, incident, document…).
- Email notification (§17). Batch jobs (§9).
- Seed `route_permissions` cho endpoint domain — làm dần theo từng feature-phase khi endpoint ra đời.

## 9. Mục cần làm rõ khi viết plan/code (open items)

1. ~~codien schema~~ — ✅ **ĐÃ CÓ** (xem §6 "codien — schema & query gate"). Còn cần: connection codien thật để env (host/db/user/pass) + xác nhận `MOLD_PROFILE` là code chính xác trong `permissions.code`.
2. **HR API** — đã xác nhận: public no-auth, trả **mảng**. Cần xem có phân trang/giới hạn số bản ghi không khi data lớn.
3. **Cookie** — xác nhận tên cookie chính xác = `access_token`; xử lý khi cookie thiếu/hết hạn (FE điều hướng/thông báo "không có quyền truy cập").
4. **Deploy cùng domain** với portal (điều kiện hạ tầng để trình duyệt gửi cookie).
5. **Secret/credential** — codien credential + HR URL để ở env (gitignored); `JWT secret` dùng lại `app.security.jwt.secret`.

## 10. Kiểm thử

- **Unit/integration không phụ thuộc hệ ngoài**: dùng **stub** cho 3 port (PortalTokenReader/codien gate/HR client) → test toàn bộ luồng bootstrap + RBAC + SUPERADMIN bypass trên H2 (PostgreSQL mode) như convention test hiện có.
- Case bắt buộc: SSO SUPERADMIN (tồn tại/không tồn tại uid), SSO user thường (có/không MOLD_PROFILE), fail-closed khi gate lỗi, effective = union(roles) ∪ grant − deny, JWT local validate + route enforcement, lazy-provision lần đầu.
```
