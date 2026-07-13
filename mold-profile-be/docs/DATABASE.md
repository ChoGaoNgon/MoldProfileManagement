# Database — Quản lý Hồ sơ Khuôn (HTMP)

> **Nguồn sự thật:** các migration trong `mybatis-schema-migration/.../migration/scripts/` (PostgreSQL 16). Test chạy trên H2 (`MODE=PostgreSQL`) với `application/api/src/test/resources/schema.sql` mirror lại shape này.
> **Trạng thái (cập nhật 2026-07-11):** nền **identity + RBAC** (sau refactor SSO/empCode) + bảng nghiệp vụ **`molds`** (P1b — xem khuôn) + **`mold_products`** (mã sản phẩm của khuôn) + **`files`/`mold_cad_files`** (upload CAD 2 pha) + **`mold_trials`/`mold_trial_files`** (ghi nhận thử khuôn NMD, tái dùng `files`, upload đồng bộ) + **`mold_milestones`** (lịch mốc kế hoạch thử khuôn cấu hình per-khuôn — thay 2 cột `plan_inspect_date`/`plan_mp_date` đã gỡ) + **`mold_trial_conditions`/`mold_trial_condition_files`** (ghi nhận hiện trạng thử khuôn slice 1 — bảng động Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + ảnh, con của 1 trial, tái dùng `files`) + **`mold_handovers`/`mold_handover_files`** (bàn giao khuôn mới → MP, tái dùng `files`, upload đồng bộ, đặt `molds.stage='production'`) + **`maintenance_records`/`maintenance_check_results`/`maintenance_references`** (bảo dưỡng khuôn MP, slice 3 #59 — đến hạn tính ở Java, luồng 2 bước Bắt đầu/Hoàn tất, reset chu kỳ khuôn) + **`repairs`/`repair_files`** (sửa chữa khuôn MP, slice 2 #58 — phiếu ghi nhận lỗi luồng 3 trạng thái `open`→`in_progress`→`done`, tái dùng `files`, đồng bộ `molds.status` `repair`/`active`) + **`activity_log`** (nhật ký hoạt động, ghi khi CRUD khuôn/mã SP/thử khuôn/bàn giao/bảo dưỡng/sửa chữa) + **`documents`/`document_versions`** (thư viện tài liệu có versioning — kéo sớm từ P6) + **`master_data`** (danh mục dùng chung §3.8, hiện dùng `documentCategory`/`defectType`; `documents.category` đổi sang FK). Còn lại (dashboard NG tổng hợp…) thêm dần theo [`ROADMAP`](../../docs/ROADMAP.md).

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
| `molds` | **Khuôn** — thực thể nghiệp vụ xương sống (thông tin NMD + bảo trì) | `mold_id` |
| `mold_products` | **Mã sản phẩm** gắn với khuôn (1 khuôn ↔ N mã SP) | `id` |
| `files` | **File** generic (upload CAD 2 pha: STORED→PROCESSING→READY/FAILED) | `id` |
| `mold_cad_files` | Link N–N khuôn ↔ file CAD | `id` |
| `mold_trials` | **Thử khuôn (NMD)** — ghi nhận từng bước nhận/thử/gửi sửa/sửa xong | `id` |
| `mold_trial_files` | Link N–N thử khuôn ↔ file đính kèm (ảnh/hồ sơ, tái dùng `files`) | `id` |
| `mold_milestones` | **Lịch mốc kế hoạch thử khuôn** — mốc cấu hình per-khuôn (T0/T1/T2/LPP/EVT…), thay `plan_inspect_date`/`plan_mp_date` cũ | `id` |
| `mold_trial_conditions` | **Hiện trạng thử khuôn** (slice 1) — bảng động Hạng mục/Mô tả/Mã lỗi/Nguyên nhân, con của 1 `mold_trials` | `id` |
| `mold_trial_condition_files` | Link N–N hiện trạng ↔ file đính kèm (ảnh, tái dùng `files`) | `id` |
| `mold_handovers` | **Bàn giao khuôn mới → MP** — 1 bản ghi/khuôn, ghi nhận xong đặt `molds.stage='production'` | `id` |
| `mold_handover_files` | Link N–N bàn giao ↔ file đính kèm (tái dùng `files`) | `id` |
| `maintenance_records` | **Bảo dưỡng khuôn MP** (slice 3 #59) — 1 bản ghi / lần bảo dưỡng, luồng 2 bước `in_progress`→`completed` | `id` |
| `maintenance_check_results` | Dòng check sheet của 1 lần bảo dưỡng (Hạng mục/Nội dung/Kết quả pass\|monitor) | `id` |
| `maintenance_references` | Tài liệu tham khảo bảo dưỡng (GUIDE/CHECK_ITEM/NOTE) — **seed sẵn, read-only** | `id` |
| `repairs` | **Sửa chữa khuôn** (#58) — phiếu ghi nhận lỗi NG khuôn MP, luồng 3 trạng thái `open`→`in_progress`→`done` | `id` |
| `repair_files` | Link N–N phiếu sửa chữa ↔ file ảnh lỗi đính kèm (tái dùng `files`) | `id` |
| `activity_log` | **Nhật ký hoạt động** — 1 dòng / sự kiện CRUD khuôn & sản phẩm & thử khuôn & bàn giao & bảo dưỡng & sửa chữa | `id` |
| `documents` | **Tài liệu** logic (thư viện chung, có nhiều version) | `id` |
| `document_versions` | Phiên bản của tài liệu (trỏ `files`); hiện hành = `version_no` max active | `id` |
| `master_data` | **Danh mục dùng chung** (§3.8) theo `category_code`; hiện dùng `documentCategory` cho category tài liệu | `id` |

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
| `category` | VARCHAR(50) | null | Nhóm hiển thị ở UI phân quyền (§3.7). Đã map **đọc-only** vào entity `Permission` (field `category` + `Column` enum) và `PermissionMapper` (`BaseResultMap` + `Base_Column_List`); các statement `insert`/`update` generated KHÔNG có cột này — API hiện tại không ghi bảng `permissions`. |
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
| `path_pattern` | VARCHAR(255) | NOT NULL | Viết theo **`servletPath`** (KHÔNG có context-path `/api/v1`), vd `/molds/{id}`, `/admin/route-permissions/{id}` |
| `permission_id` | BIGINT | NOT NULL, FK → `permissions(permission_id)` | Quyền yêu cầu |
| audit + `del_flag` | | | như trên |

**Index:** `UNIQUE (http_method, path_pattern) WHERE del_flag = 0`; `INDEX (permission_id)`.

### `molds` — khuôn (domain)
Thực thể xương sống. PK nghiệp vụ `mold_id` (BIGINT identity); `code` (mã nhà máy cấp) UNIQUE = định danh nghiệp vụ. Gồm đầy đủ trường NMD cung cấp (CONTEXT §8.1) + trường bảo trì (§8.2). Entity generated `entity.generator.Mold`; list đa điều kiện qua `CustomMoldMapper.findList`.

| Nhóm cột | Cột (rút gọn) |
|---|---|
| Định danh | `mold_id` PK · `code` UNIQUE · `name` · `customer` · `model` · `hi_code` · `die_no` |
| Thông số NMD | `type` · `cavity` · `gate_type` · `hot_runner` · `runner_type VARCHAR(20)` · `water_screw` · `oil_valve` · `weight DECIMAL(10,2)` · `sprue_dia` · `locating_ring` · `size` · `surface` · `insert_sets` · `lifters` · `sliders` · `date_pins` · `connectors` · `gas_coils` · `date_year/month/day` · `mold_temp` · `plastic_color` · `plastic_prop` · `core_material` · `special_note TEXT` |
| Tiếp nhận & vị trí | `receive_date` · `hsk_class` · `hsk_pos` · `mold_pos` · `condition` · `status` · `stage VARCHAR(20) NOT NULL DEFAULT 'develop'` |
| SX & bảo trì | `warranty_shots` · `total_shots DEFAULT 0` · `last_prod_date` · `last_maint_date` · `shots_at_last_maint` · `shots_after_maint` · `maint_shot_threshold DEFAULT 100000` · `max_maint_days DEFAULT 240` · `maint_note TEXT` · `note TEXT` |
| Audit + soft delete | `created_by/updated_by VARCHAR(50)` · `created_at/updated_at` · `del_flag` |

> `runner_type` (thêm ở migration `20260706120000`, slice 1 #57) = **kiểu runner Hot/Cold** — KHÁC `hot_runner` (số lượng runner nóng). `status` chuẩn hoá qua enum `EMoldStatus` (`framework/enums`): `active`/`maintenance`/`repair`/`stopped` ↔ Hoạt động/Bảo dưỡng/Sửa chữa/Dừng; khuôn tạo mới default `status=active`. **`plan_inspect_date`/`plan_mp_date`** (thêm ở migration `20260708100000`, mốc kế hoạch đơn "hạn kiểm tra"/"hạn bàn giao-chạy MP") **đã bị DROP bởi migration `20260708120000`** (milestone plan slice 1) — thay bằng lịch mốc cấu hình per-khuôn ở bảng `mold_milestones` (xem bên dưới).

> **`total_shots`/`shots_after_maint` — nguồn nhập (ghi nhận shot khuôn, mới):** 2 cột này đã có sẵn từ đầu nhưng trước đây KHÔNG có luồng ghi nào; nay có **nguồn nhập thật**, KHÔNG thêm bảng/cột (chỉ migration seed route `20260711140000`, xem lịch sử migration): `POST /molds` (tạo khuôn) nhận field `initialShots` (≥0, default 0) và set **CẢ 2 cột** bằng giá trị này (khuôn mới coi như chưa bảo dưỡng lần nào); `POST /molds/{id}/shots` (`mold.edit`) **cộng dồn cả 2** theo delta client truyền (`shots`, **cho phép âm** để điều chỉnh giảm, null-safe) — 400 nếu kết quả sau cộng bị âm; Hoàn tất bảo dưỡng (`maintenance_records`, xem bên dưới) **reset `shots_after_maint=0`** (giữ nguyên `total_shots`). `MoldUpdateRequest` (sửa khuôn) KHÔNG có field shot — không có đường sửa tay ngoài 2 luồng trên. Chi tiết endpoint: [`mold-profile-be/CLAUDE.md`](../CLAUDE.md) mục "Ghi nhận shot khuôn".

**Index:** `UNIQUE (code)`; `INDEX (stage) WHERE del_flag=0`; `INDEX (customer) WHERE del_flag=0`. (`stage` ∈ develop/handover/production/maintenance/storage — enum `EMoldStage`.)

### `mold_products` — mã sản phẩm của khuôn
Một khuôn có thể tạo ra nhiều mã sản phẩm. Quản lý qua API: `GET/POST /molds/{id}/products`, `DELETE /molds/{id}/products/{code}` (quyền `mold.view`/`mold.edit`); endpoint gộp `GET /molds/{id}/overview` trả khuôn + danh sách mã SP. `GET /molds` (danh sách) cũng trả `productCodes` gộp theo khuôn — lấy **batch** qua `CustomMoldProductMapper` + projection `MoldProductCode` (1 query cho cả trang, KHÔNG N+1).

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn sở hữu mã SP |
| `code` | VARCHAR(100) | NOT NULL | Mã sản phẩm |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `UNIQUE (mold_id, code) WHERE del_flag = 0` (mỗi khuôn không trùng mã SP active). *(Test H2 dùng unique thường — không partial.)* Thêm mã trùng active → 409; thao tác trên khuôn không tồn tại → 404.

### `files` + `mold_cad_files` — file CAD (upload 2 pha)
Lưu file CAD của khuôn theo cơ chế **bất đồng bộ 2 pha**: pha 1 (đồng bộ) stream file ra đĩa + tạo `files(STORED)` + link; pha 2 (`@Async`, `CadUploadProcessor`) `PROCESSING` → checksum SHA-256 → `READY`/`FAILED`. File vật lý lưu phân cấp `mold_cad/{moldId}/{uuid}.{ext}` (qua `FileStorageService`, chống path-traversal). API: `POST/GET /molds/{id}/cad-files`, `GET /cad-files/{id}` (poll), `/download`, `POST /cad-files/{id}/reprocess`, `DELETE /cad-files/{id}` (soft delete; dọn đĩa bằng job P6). Pha 2 chỉ kích hoạt **sau khi transaction pha 1 commit** (TransactionSynchronization) để thread async thấy được row.

**`files`** (generic, tái dùng cho loại file khác sau):

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `original_name` | VARCHAR(255) | NOT NULL | Tên file gốc khi upload |
| `storage_path` | VARCHAR(512) | NOT NULL, **UNIQUE** | Đường dẫn tương đối trên đĩa (`mold_cad/{moldId}/{uuid}.ext`) |
| `ext` | VARCHAR(16) | null | Phần mở rộng lưu **HOA** (khóa renderer cho 3D viewer P6) |
| `content_type` | VARCHAR(100) | null | MIME khi upload |
| `size_bytes` | BIGINT | null | Kích thước thực ghi |
| `status` | VARCHAR(16) | NOT NULL, default `STORED` | STORED/PROCESSING/READY/FAILED — enum `EFileStatus` |
| `checksum` | VARCHAR(64) | null | SHA-256 (set ở pha 2 khi READY) |
| `error_message` | TEXT | null | Lý do FAILED (≤1000 ký tự) |
| audit + `del_flag` | | | như quy ước chung |

**`mold_cad_files`** (link khuôn ↔ file):

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `id` | BIGINT | **PK**, identity |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` |
| audit + `del_flag` | | |

**Index:** `mold_cad_files (mold_id) WHERE del_flag = 0`. Whitelist ext + giới hạn ≤200MB ở `framework/constants/CadFile` (multipart limit ~210MB).

### `mold_trials` + `mold_trial_files` — thử khuôn NMD
Ghi nhận từng bước thử khuôn tại NMD trước khi bàn giao SX: nhận bàn giao từ nhà máy / thử khuôn (OK-NG) / gửi nhà máy sửa / nhà máy sửa xong. Tái dùng bảng **`files`** (không tạo bảng file riêng) qua bảng nối `mold_trial_files`. **Upload đồng bộ** (KHÁC CAD/document — KHÔNG 2 pha async): `MoldTrialServiceImpl` validate ext + size **toàn bộ** file trước rồi mới store lần lượt (tránh file mồ côi trên đĩa nếu 1 file lỗi giữa chừng và transaction rollback), set `files.status=STORED` ngay, không qua `FileChecksumProcessor`. File lưu `mold_trial/{moldId}/{uuid}.{ext}`. API: `GET /molds/{id}/trials` (`mold.view`), `POST /molds/{id}/trials` (`mold.edit`, multipart nhiều file — service tự tính `seq`/`trial_no`, publish `activity_log`), `GET /mold-trial-files/{fileId}` (`mold.view`, serve **inline** — verify file thuộc đúng trial trước khi trả, KHÔNG phải `attachment`/octet-stream như CAD). **Lưu ý RBAC:** dùng lại `mold.view`/`mold.edit`, KHÔNG dùng `trial.view`/`trial.record` (đã seed sẵn từ `20260626000000_sso_identity_refactor.sql` nhưng chưa gán route nào).

**`mold_trials`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn được thử |
| `seq` | INT | NOT NULL | Thứ tự bước trong khuôn — service tính = max hiện có + 1 (KHÔNG DB sequence riêng) |
| `type` | VARCHAR(20) | NOT NULL | `receive`/`trial`/`send`/`fixed` — enum `EMoldTrialType` |
| `result` | VARCHAR(10) | null | `OK`/`NG` — **bắt buộc** khi `type=trial` (400 nếu thiếu), null cho loại khác |
| `trial_no` | INT | null | Số lần thử (T1/T2/T3…) — chỉ set khi `type=trial`, đếm riêng theo khuôn (không tính các bước receive/send/fixed) |
| `defects` | TEXT | null | Mô tả lỗi/NG |
| `place` | VARCHAR(255) | null | Nơi thử/gửi sửa |
| `note` | TEXT | null | Ghi chú |
| `event_date` | DATE | NOT NULL, default `CURRENT_DATE` | Ngày xảy ra sự kiện (client truyền được, mặc định hôm nay) |
| `milestone_id` | BIGINT | null, FK → `mold_milestones(id)` | Mốc kế hoạch tương ứng lần ghi nhận này (optional, thêm ở migration `20260708140000`, milestone plan slice 2) — khi set, service validate mốc thuộc cùng khuôn rồi ghi luôn `mold_milestones.actual_date`/`trial_id` (xem bảng `mold_milestones` bên dưới) |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `mold_trials (mold_id) WHERE del_flag = 0`.

**`mold_trial_files`** (link thử khuôn ↔ file):

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `id` | BIGINT | **PK**, identity |
| `trial_id` | BIGINT | NOT NULL, FK → `mold_trials(id)` |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` |
| audit + `del_flag` | | |

**Index:** `(trial_id) WHERE del_flag=0`; `(file_id) WHERE del_flag=0`. Whitelist ext (ảnh `jpg/jpeg/png/webp/gif` + hồ sơ `pdf/doc/docx/xls/xlsx`) + giới hạn ≤25MB ở `framework/constants/TrialFile`; ảnh (theo `IMAGE_EXT`) FE hiển thị thumbnail + lightbox, file khác hiển thị chip tải.

### `mold_milestones` — lịch mốc kế hoạch thử khuôn (milestone plan, slice 1)
Lịch mốc **cấu hình per-khuôn** (T0/T1/T2/LPP/EVT…, tên/số lượng mốc tùy khuôn) — thay cho 2 cột kế hoạch đơn `plan_inspect_date`/`plan_mp_date` đã DROP (xem bảng `molds`). Quản lý qua `GET/PUT /molds/{id}/milestones` (quyền `mold.view`/`mold.edit`); `PUT` là **bulk upsert theo `code`**: dòng có `code` trùng mốc active hiện có → UPDATE `label`/`seq`/`plan_date` (**GIỮ NGUYÊN** `actual_date`/`trial_id`); `code` mới → INSERT; mốc active cũ vắng mặt trong payload → soft-delete. Payload trùng `code` nhiều lần (2 dòng cùng code mới) → dedup last-wins (dòng sau update dòng trước, không tạo row mồ côi trùng code). `seq` do server gán lại theo thứ tự trong payload (KHÔNG nhận từ client).

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn sở hữu mốc |
| `code` | VARCHAR(30) | NOT NULL | Mã mốc (vd `T0`/`T1`/`LPP`/`EVT`) — **định danh bất biến** dùng để upsert, KHÔNG đổi khi update |
| `label` | VARCHAR(100) | null | Tên hiển thị mốc |
| `seq` | INT | NOT NULL | Thứ tự hiển thị — server gán lại theo vị trí trong payload mỗi lần `PUT` |
| `plan_date` | DATE | null | Ngày kế hoạch |
| `actual_date` | DATE | null | Ngày thực tế mốc hoàn thành — set bởi `MoldTrialServiceImpl.record(...)` (milestone plan **slice 2**) khi ghi nhận thử khuôn có `milestoneId` trỏ tới mốc này (`= trial.event_date`); `PUT /molds/{id}/milestones` (bulk upsert) KHÔNG đụng cột này (giữ nguyên khi update `label`/`seq`/`plan_date`) |
| `trial_id` | BIGINT | null, FK → `mold_trials(id)` | Thử khuôn tương ứng khi mốc hoàn thành — set cùng lúc với `actual_date` (slice 2); mốc bị xóa khỏi kế hoạch → `CustomMoldTrialMapper.clearMilestoneLink` reset `mold_trials.milestone_id` (chiều ngược) **TRƯỚC** khi soft-delete mốc, nhưng bản thân `mold_milestones.trial_id`/`actual_date` KHÔNG bị xóa theo (giữ lịch sử) |
| `note` | VARCHAR(255) | null | Ghi chú |
| audit + `del_flag` | | | như quy ước chung |

> **Cờ `late` suy runtime** (KHÔNG lưu cột DB) — tính bằng SQL `CASE` ở `CustomMoldMilestoneMapper.findByMold`: `actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE` (chỉ đỏ khi **chưa ghi nhận + quá hạn**; mốc **đã ghi nhận** `actual_date` dù trễ hơn `plan_date` coi là **đúng tiến độ**, `late=false` — đổi ở "Mốc 3 màu on-time"). Dùng `CURRENT_DATE` (không phải hàm `now()`) để tương thích cả PostgreSQL lẫn H2 test. Response projection `MoldMilestoneView`/`MilestoneListResponse` map thành `boolean late`.

**Index:** `mold_milestones (mold_id) WHERE del_flag = 0`.

### `mold_trial_conditions` + `mold_trial_condition_files` — hiện trạng thử khuôn (slice 1)
Ghi nhận **"hiện trạng"** (bảng động Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + ảnh) đính kèm mỗi lần ghi nhận thử khuôn — con của 1 `mold_trials` (N dòng/trial). Nhận cùng lúc với trial gốc qua `POST /molds/{id}/trials`: field `conditions` là **JSON string** `[{category,description,errorCode,cause,fileCount}]`, `conditionFiles` là **mảng file phẳng** — `MoldTrialServiceImpl.recordConditions` chia lại theo `fileCount` từng dòng theo đúng thứ tự (tổng `fileCount` khai báo phải khớp số file thực nhận, lệch → 400). Tái dùng bảng **`files`** (không tạo bảng file riêng) qua bảng nối `mold_trial_condition_files`, cùng cơ chế `mold_trial_files`. **Upload đồng bộ** (SYNC, cùng transaction với trial gốc): validate ext + size **toàn bộ** `conditionFiles` trước (dùng chung hằng số `framework/constants/TrialFile` — KHÔNG có constants riêng cho condition), rồi mới insert từng condition + store file lần lượt (tránh file mồ côi nếu lỗi giữa chừng rồi rollback). File lưu `mold_trial_cond/{moldId}/{uuid}.{ext}` (khác thư mục `mold_trial/{moldId}/...` của file đính kèm trial gốc). API: `GET /mold-trial-cond-files/{fileId}` (`mold.view`, serve **inline**, verify file thuộc đúng condition qua `MoldTrialService.conditionFile`). `GET /molds/{id}/trials` trả thêm `conditions[]` trong mỗi `TrialData` (batch 2 query tổng, KHÔNG N+1). Route `PATCH /mold-trial-conditions/{conditionId}` (`mold.edit`) đã **seed sẵn** ở migration này — controller/service toggle `resolved` (+ ngày xử lý `resolved_at`) làm ở slice 2, xem cột `resolved_at` bên dưới.

**`mold_trial_conditions`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `trial_id` | BIGINT | NOT NULL, FK → `mold_trials(id)` | Lần ghi nhận thử khuôn chứa hiện trạng này |
| `seq` | INT | NOT NULL | Thứ tự dòng — tính **per-trial** (reset về 1 mỗi lần ghi nhận), KHÁC `mold_trials.seq` (per-mold) |
| `category` | VARCHAR(255) | null | Hạng mục |
| `description` | TEXT | null | Mô tả |
| `error_code` | VARCHAR(100) | null | Mã lỗi |
| `cause` | TEXT | null | Nguyên nhân |
| `resolved` | SMALLINT | NOT NULL, default 0 | Đã xử lý — mặc định 0 khi tạo; toggle qua `PATCH /mold-trial-conditions/{id}` |
| `resolved_at` | DATE | null (migration `20260708170000`) | Ngày xử lý — `resolved=true` → set (client gửi `yyyy-MM-dd`, để trống → BE mặc định hôm nay); `resolved=false` → về `NULL`. Update qua `updateByPrimaryKey` (FULL, KHÔNG selective — selective bỏ qua field null nên không đưa được về `NULL`) |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `(trial_id) WHERE del_flag = 0`.

**`mold_trial_condition_files`** (link hiện trạng ↔ file):

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `id` | BIGINT | **PK**, identity |
| `condition_id` | BIGINT | NOT NULL, FK → `mold_trial_conditions(id)` |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` |
| audit + `del_flag` | | |

**Index:** `(condition_id) WHERE del_flag = 0`. Whitelist ext/size dùng chung `framework/constants/TrialFile` với file đính kèm trial gốc (ảnh `jpg/jpeg/png/webp/gif` + hồ sơ `pdf/doc/docx/xls/xlsx`, ≤25MB).

### `mold_handovers` + `mold_handover_files` — bàn giao khuôn mới → MP
Ghi hồ sơ bàn giao khuôn từ NMD (giai đoạn `develop`) sang sản xuất (`production`) — **1 bản ghi/khuôn** (unique `mold_id`). Tái dùng bảng **`files`** (không tạo bảng file riêng) qua bảng nối `mold_handover_files`, cùng cơ chế `mold_trial_files`/`mold_trial_condition_files`. **Upload đồng bộ** (SYNC, giống thử khuôn — KHÔNG 2 pha async), dùng chung whitelist ext/size `framework/constants/TrialFile` (KHÔNG có constants riêng cho handover): `MoldHandoverServiceImpl.handover(...)` validate `molds.stage='develop'` trước (409 "Khuôn không ở trạng thái chờ bàn giao" nếu khác), rồi validate ext+size **toàn bộ** file trước khi store lần lượt (tránh file mồ côi nếu lỗi giữa chừng rồi rollback), set `files.status=STORED` ngay. File lưu `mold_handover/{moldId}/{uuid}.{ext}`. Cùng transaction: sau khi tạo hồ sơ + file, **đặt `molds.stage='production'`** (khuôn chuyển hẳn sang nhóm Khuôn MP) rồi publish `MoldActivityEvent.forMold` (action UPDATE, `detail` là JSON tay `{stage:"develop->production", handover:true}` — KHÔNG qua `MoldDiff.TRACKED` diff chuẩn). API: `POST /molds/{id}/handover` (`mold.edit`, multipart `handoverDate`/`receiver`/`note`/`files[]`), `GET /molds/{id}/handover` (`mold.view`, trả bản ghi+files hoặc `data:null` nếu chưa bàn giao), `GET /mold-handover-files/{fileId}` (`mold.view`, serve **inline**).

**`mold_handovers`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn được bàn giao |
| `handover_date` | DATE | NOT NULL | Ngày bàn giao — client truyền được, mặc định hôm nay nếu bỏ trống |
| `receiver` | VARCHAR(255) | null | Người nhận (phía MP) |
| `note` | TEXT | null | Ghi chú |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `UNIQUE (mold_id) WHERE del_flag = 0` (1 bản ghi/khuôn).

**`mold_handover_files`** (link bàn giao ↔ file):

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `id` | BIGINT | **PK**, identity |
| `handover_id` | BIGINT | NOT NULL, FK → `mold_handovers(id)` |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` |
| audit + `del_flag` | | |

**Index:** `(handover_id) WHERE del_flag = 0`.

### `maintenance_records` + `maintenance_check_results` + `maintenance_references` — bảo dưỡng khuôn (slice 3 #59)
Luồng bảo dưỡng khuôn MP (`stage='production'`) theo **2 bước Bắt đầu → Hoàn tất**, mỗi lần bảo dưỡng 1 bản ghi `maintenance_records`. **"Đến hạn" tính hoàn toàn ở tầng Java** (`MaintenanceServiceImpl.getDue`), KHÔNG date-diff trong SQL — `CustomMaintenanceMapper.findProductionMoldCandidates` chỉ SELECT dữ liệu thô (`molds` `stage='production' AND status<>'stopped' AND del_flag=0`), rồi service tính `daysSince = ChronoUnit.DAYS.between(baseline, today)` (`baseline` = `last_maint_date`, hoặc `created_at` nếu khuôn chưa bảo dưỡng lần nào) rồi so `maxMaintDays`/`maintShotThreshold` — tránh lệch hành vi `CURRENT_DATE - date_col` giữa H2 test và Postgres prod. API: `GET /molds/maintenance/due` (`maintenance.view`, trả danh sách khuôn đến hạn kèm `overdueDays`/`dueByShot`/`dueByDays`, sort quá hạn nhiều nhất trước), `GET /maintenance/references` (`maintenance.view`, nhóm theo `type`), `POST /molds/{id}/maintenance/start` (`maintenance.record`, tạo record `in_progress` + `molds.status='maintenance'`, 409 nếu khuôn đang có record `in_progress`), `POST /maintenance-records/{recordId}/complete` (`maintenance.record`, body `{note, checkResults:[{category,content,result}]}` — insert check results, `overall_result` tự tính (**'Theo dõi'** nếu có ≥1 dòng `result='monitor'`, else **'Đạt'**), đóng record + **reset chu kỳ khuôn** (`shots_after_maint=0`, `last_maint_date=hôm nay`, `shots_at_last_maint=total_shots`, `status='active'`) — tất cả cùng transaction + publish `MoldActivityEvent.forMold` (UPDATE)), `GET /molds/{id}/maintenance` (`maintenance.view`, trả record `in_progress` nếu có, else record `completed` gần nhất, `data:null` nếu khuôn chưa từng bảo dưỡng).

**`maintenance_records`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn được bảo dưỡng |
| `status` | VARCHAR(20) | NOT NULL | `in_progress`/`completed` — enum `EMaintenanceStatus` |
| `started_at` | DATE | NOT NULL | Ngày bắt đầu (= hôm nay lúc `start`) |
| `started_by` | VARCHAR(50) | null | empCode người bắt đầu (đọc `LoginInfo.fromContext()` trực tiếp trong service, KHÔNG phải cột do `AuditInterceptor` điền) |
| `completed_at` | DATE | null | Ngày hoàn tất |
| `note` | TEXT | null | Ghi chú chung khi hoàn tất |
| `overall_result` | VARCHAR(20) | null | Kết quả chung — service tự suy từ `checkResults` (enum `EMaintenanceOverallResult`, cột lưu **thẳng nhãn hiển thị** `'Đạt'`/`'Theo dõi'`, KHÔNG tách code riêng như `EMoldStatus`, vì FE hiển thị nguyên văn) |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `(mold_id) WHERE del_flag = 0`.

**`maintenance_check_results`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `record_id` | BIGINT | NOT NULL, FK → `maintenance_records(id)` | Lần bảo dưỡng chứa dòng check này |
| `category` | VARCHAR(255) | null | Hạng mục |
| `content` | TEXT | null | Nội dung check |
| `result` | VARCHAR(20) | null | `pass`/`monitor` — enum `EMaintenanceCheckResult`; request validate `@Pattern` (`pass\|monitor`) + `@Valid` cascade trên list |
| `seq` | INT | null | Thứ tự dòng — service gán theo index trong mảng `checkResults` của payload |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `(record_id) WHERE del_flag = 0`.

**`maintenance_references`** — danh mục **seed sẵn, read-only qua API** (chưa có màn quản lý; sửa nội dung = migration tay):

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `type` | VARCHAR(20) | NOT NULL | `GUIDE`/`CHECK_ITEM`/`NOTE` — nhóm hiển thị (Hướng dẫn/Check sheet mẫu/Lưu ý) |
| `category` | VARCHAR(255) | null | Hạng mục (chỉ có ý nghĩa với `CHECK_ITEM`) |
| `title` | VARCHAR(255) | null | Tiêu đề |
| `content` | TEXT | null | Nội dung |
| `sort_order` | INT | null | Thứ tự hiển thị trong nhóm |
| audit + `del_flag` | | | như quy ước chung |

**Seed:** migration `20260711100000` chèn sẵn 1 `GUIDE` + 1 `NOTE` + 5 `CHECK_ITEM` mẫu (nội dung **sample** — chờ thay bằng checksheet thật), guard `WHERE NOT EXISTS (SELECT 1 FROM maintenance_references)` để idempotent khi chạy lại migration.

> Bảo dưỡng dùng lại các cột đã có sẵn trên `molds` (`shots_after_maint`/`last_maint_date`/`shots_at_last_maint`/`maint_shot_threshold`/`max_maint_days`, xem bảng `molds` ở trên) — KHÔNG thêm cột mới vào `molds`. `status='maintenance'` của `EMoldStatus` (đã có từ trước) được set lúc `start` và trả về `'active'` lúc `complete`.

### `repairs` + `repair_files` — sửa chữa khuôn (#58)
Phiếu ghi nhận lỗi (NG) của khuôn MP (`molds.stage='production'`) và theo dõi tới khi sửa xong — **1 khuôn chỉ được có 1 phiếu chưa `done` tại một thời điểm** (không unique index, chặn bằng đếm ở service). Tái dùng bảng **`files`** (không tạo bảng file riêng) qua bảng nối `repair_files`, cùng cơ chế `mold_trial_files`/`mold_handover_files`. **Upload đồng bộ** (SYNC, giống thử khuôn/bàn giao — KHÔNG 2 pha async), dùng chung whitelist ext/size `framework/constants/TrialFile` (KHÔNG constants riêng cho repair): `RepairServiceImpl.create(...)` validate ext + size **toàn bộ** file trước khi store lần lượt (tránh file mồ côi nếu lỗi giữa chừng rồi rollback), set `files.status=STORED` ngay. File lưu `repair/{moldId}/{uuid}.{ext}`.

**Luồng 3 trạng thái** (`repairs.status`, enum `ERepairStatus`): `open` (Mở, vừa ghi nhận) → `in_progress` (Đang sửa, sau `POST /repairs/{id}/start`) → `done` (Hoàn thành, sau `POST /repairs/{id}/complete` — **cho phép hoàn tất thẳng từ `open`**, không bắt buộc qua `in_progress`). `PUT /repairs/{id}` sửa nội dung phiếu được ở cả `open`/`in_progress`, 409 nếu đã `done`.

**Đồng bộ `molds.status`** (enum `EMoldStatus`, cột có sẵn trên `molds`): tạo phiếu (`POST /molds/{id}/repairs`) → set `molds.status='repair'`; hoàn tất phiếu (`POST /repairs/{id}/complete`) → trả `molds.status='active'`. `start` **không** đổi `molds.status` (khuôn vẫn `repair` suốt từ lúc ghi nhận tới lúc hoàn tất).

**Validate tạo phiếu:** 409 "Chỉ khuôn đang sản xuất mới ghi nhận sửa chữa" nếu `molds.stage≠'production'`; 409 "Khuôn đang có phiếu sửa chữa chưa hoàn thành" nếu khuôn đã có phiếu `status≠'done'` (`CustomRepairMapper.countOpenByMold`); 400 "Danh mục lỗi không hợp lệ" nếu `defectCategoryId` không phải `master_data` category `defectType` active.

API (RBAC `incident.view`/`incident.create`/`incident.fix`, seed migration `20260711160000`): `GET /defect-types` (`incident.view`, danh mục lỗi cho form), `GET /repairs` (`incident.view`, phân trang + filter `status`/`keyword` theo mã/tên khuôn), `GET /repairs/{id}` (`incident.view`, chi tiết kèm file), `GET /repairs/{id}/files/{fileId}` (`incident.view`, serve **inline**, verify file thuộc đúng phiếu — chống IDOR), `POST /molds/{id}/repairs` (`incident.create`, multipart `defectCategoryId`/`issue`/`cause`/`solution`/`plan`/`canRun`/`reportedDate`/`files[]`), `PUT /repairs/{id}` (`incident.create`, sửa nội dung — KHÔNG đổi file đính kèm), `POST /repairs/{id}/start` (`incident.fix`), `POST /repairs/{id}/complete` (`incident.fix`, body `{endDate?, trialResult}`).

**`repairs`:**

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `mold_id` | BIGINT | NOT NULL, FK → `molds(mold_id)` | Khuôn bị lỗi |
| `defect_category_id` | BIGINT | NOT NULL, FK → `master_data(id)` | Loại lỗi — `master_data` category `defectType` |
| `issue` | TEXT | NOT NULL | Mô tả lỗi/hiện tượng NG |
| `cause` | TEXT | null | Nguyên nhân |
| `solution` | TEXT | null | Hướng xử lý/giải pháp |
| `plan` | TEXT | null | Kế hoạch sửa |
| `status` | VARCHAR(20) | NOT NULL, default `'open'` | `open`/`in_progress`/`done` — enum `ERepairStatus` |
| `can_run` | SMALLINT | NOT NULL, default 1 | 1 = khuôn còn chạy được tạm trong lúc chờ sửa; 0 = phải dừng khuôn ngay |
| `reported_date` | DATE | NOT NULL | Ngày ghi nhận lỗi — client truyền được, mặc định hôm nay |
| `start_date` | DATE | null | Ngày bắt đầu sửa — set lúc `POST /repairs/{id}/start` |
| `end_date` | DATE | null | Ngày hoàn tất — set lúc `POST /repairs/{id}/complete` |
| `trial_result` | TEXT | null | Kết quả thử lại sau khi sửa (nhập lúc hoàn tất) |
| audit + `del_flag` | | | như quy ước chung |

**Index:** `(mold_id) WHERE del_flag=0`; `(status) WHERE del_flag=0`.

**`repair_files`** (link phiếu sửa chữa ↔ file):

| Cột | Kiểu | Ràng buộc |
|---|---|---|
| `id` | BIGINT | **PK**, identity |
| `repair_id` | BIGINT | NOT NULL, FK → `repairs(id)` |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` |
| audit + `del_flag` | | |

**Index:** `(repair_id) WHERE del_flag=0`.

### `activity_log` — nhật ký hoạt động
Ghi 1 dòng cho mỗi sự kiện nghiệp vụ. Cơ chế **event-driven**: service publish `MoldActivityEvent` (Spring `ApplicationEvent`) qua factory `forMold(...)` / `forProduct(...)` / `forTrial(...)` / `forRepair(...)`, `ActivityLogEventListener` (`@EventListener`, **đồng bộ — cùng transaction** với thao tác gốc nên atomic) ghi xuống bảng này qua generated `ActivityLogMapper`. Hiện ghi cho **CRUD khuôn** (`MoldServiceImpl`), **thêm/xóa mã sản phẩm** (`MoldProductServiceImpl`), **ghi nhận thử khuôn** (`MoldTrialServiceImpl`), **bàn giao khuôn** (`MoldHandoverServiceImpl`, `forMold` UPDATE khi đổi `stage`), **bắt đầu/hoàn tất bảo dưỡng** (`MaintenanceServiceImpl`, `forMold` UPDATE, `entity_type=MOLD` — bảo dưỡng KHÔNG có `EActivityEntityType` riêng) và **tạo/sửa/bắt đầu/hoàn tất phiếu sửa chữa** (`RepairServiceImpl`, `forRepair` — `entity_type=MOLD_REPAIR`, `entity_id=repairs.id`). Giai đoạn này **write-only** (màn hình đọc nhật ký làm ở P6). Bảng thuộc DataSource chính `mold_profile` (`@Primary`), KHÔNG phải codien.

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | **PK**, identity | |
| `action` | VARCHAR(20) | NOT NULL | `CREATE`/`UPDATE`/`DELETE` — enum `EActivityAction` |
| `entity_type` | VARCHAR(30) | NOT NULL | Loại thực thể: `MOLD` / `MOLD_PRODUCT` / `MOLD_TRIAL` / `MOLD_REPAIR` — enum `EActivityEntityType` |
| `entity_id` | BIGINT | NOT NULL | Khoá thực thể bị tác động trực tiếp (`mold_id` cho MOLD, `mold_products.id` cho MOLD_PRODUCT, `mold_trials.id` cho MOLD_TRIAL, `repairs.id` cho MOLD_REPAIR) |
| `mold_id` | BIGINT | null | Khuôn liên quan — luôn có cho cả thao tác SP/thử khuôn/sửa chữa, để lọc nhật ký theo khuôn |
| `code` | VARCHAR(100) | null | Mã nghiệp vụ tại thời điểm log (mã khuôn hoặc mã SP; null cho thử khuôn/sửa chữa) |
| `summary` | VARCHAR(500) | NOT NULL | Mô tả ngắn (vd "Tạo khuôn ABC", "Thêm sản phẩm SP-003 vào khuôn ABC", "Thử khuôn lần T2 — NG", "Ghi nhận lỗi khuôn ABC: Bavia") |
| `detail` | TEXT | null | JSON, ý nghĩa khác nhau theo `entity_type`: MOLD → CREATE = snapshot trường nghiệp vụ, UPDATE = diff `{field:{from,to}}` (qua `MoldDiff.TRACKED`); MOLD_REPAIR → JSON tay (KHÔNG phải diff chuẩn) cho CREATE (`{defectType, canRun, fileCount}`) và complete (`{endDate, trialResult}`), `null` cho update/start; MOLD_PRODUCT/MOLD_TRIAL/DELETE → `null` |
| audit + `del_flag` | | | `created_by` = empCode người thao tác (AuditInterceptor), `created_at` = thời điểm |

**Index:** `INDEX (created_at)` (timeline); `INDEX (mold_id) WHERE del_flag=0`; `INDEX (entity_type)`.
**Đọc:** `GET /molds/{id}/activities` (quyền `mold.view`) trả timeline hoạt động của 1 khuôn (tăng dần created_at) — FE hiển thị trên màn chi tiết khuôn. Màn nhật ký toàn hệ thống (`activity.view`) để P6.
**Phạm vi ghi hiện tại:** CRUD khuôn (`MOLD`) + thêm/xóa mã sản phẩm (`MOLD_PRODUCT`) + ghi nhận thử khuôn (`MOLD_TRIAL`) + tạo/sửa/bắt đầu/hoàn tất phiếu sửa chữa (`MOLD_REPAIR`, xem bảng `repairs` ở trên). `detail` (diff dạng `{field:{from,to}}`) chỉ áp cho `MOLD` qua `MoldDiff.TRACKED` (loại trường vòng đời/đếm shot: stage, total_shots, last*Date…); thao tác SP/thử khuôn nắm đủ thông tin qua `action` + `code`/`summary` nên `detail` = null; sửa chữa dùng JSON tay riêng (không phải diff, xem cột `detail` ở trên).

### `documents` + `document_versions` — thư viện tài liệu (versioning)
Thư viện tài liệu chung (route FE `documents`) có **nhiều phiên bản** mỗi tài liệu. Tái dùng bảng `files` + `FileStorageService` + upload **async 2 pha** (`FileChecksumProcessor` dùng chung với CAD). File lưu `documents/{documentId}/{uuid}.{ext}`. Whitelist ext `pdf/doc/docx/xls/xlsx/dwg` (`framework/constants/DocFile`), ≤200MB.

**`documents`:** `id` PK · `name` VARCHAR(255) NOT NULL · **`category_id` BIGINT NULL** (FK→`master_data`, danh mục `documentCategory` — thay cột `category` free-text cũ) · **`mold_id` BIGINT NULL** (FK→`molds`; `NULL` = thư viện chung route `documents`, có giá trị = tài liệu **của khuôn đó** — tab Tài liệu trong chi tiết khuôn) · audit + `del_flag`. Index `(mold_id) WHERE del_flag=0`.

> **Tài liệu theo khuôn:** API song song `/molds/{moldId}/documents*` (RBAC riêng `mold.document.view`/`mold.document.edit`), service verify tài liệu thuộc đúng khuôn (404 nếu lệch). Thư viện chung lọc `mold_id IS NULL`. Cùng cơ chế version/upload async/FileChecksumProcessor.

**`document_versions`:** `id` PK · `document_id` FK→`documents` · `file_id` FK→`files` · `version_no` INT · `note` TEXT · audit + `del_flag`. **Index** `(document_id) WHERE del_flag=0`. **Version hiện hành = `version_no` lớn nhất trong version active** (không cờ is_current → xóa version hiện hành tự lùi version trước; version mới = max+1).

**API** (RBAC): `GET/POST /documents`, `GET/PUT /documents/{id}` (`document.view`/`create`), `DELETE /documents/{id}` (`document.delete`), `POST /documents/{id}/versions` (`document.upload`), `GET …/versions/{vId}/download` (`document.view`, Content-Disposition UTF-8 dùng original_name), `POST …/versions/{vId}/reprocess` (`document.upload`, chạy lại pha 2 cho nút Retry), `DELETE …/versions/{vId}` (`document.delete`).

### `master_data` — danh mục dùng chung (§3.8)
Danh mục cấu hình dùng chung, phân theo `category_code`. Hiện dùng **`documentCategory`** (category của tài liệu) và **`defectType`** (danh mục loại lỗi cho phiếu sửa chữa khuôn — 8 nhãn seed sẵn ở migration `20260711160000`: Kẹt SP/Bavia/Thiếu nhựa/Xước/Cong/Bọt khí/Vết flow/Khác — `GET /defect-types` đọc qua đây, `repairs.defect_category_id` FK theo `id`); 10 danh mục còn lại của §3.8 (severity/stage/moldType/…) thêm sau (P1a).

| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `category_code` | VARCHAR(50) | NOT NULL | Mã danh mục (vd `documentCategory`) — **do dev seed, người dùng không nhập** |
| `label` | VARCHAR(255) | NOT NULL | Nhãn hiển thị + khóa nhận diện (vd `Bản vẽ`); `id` là khóa lưu/định danh |
| `sort_order` | INT | NOT NULL default 0 | Thứ tự |
| `active` | SMALLINT | NOT NULL default 1 | 1=hiện trong dropdown; 0=ẩn |
| audit + `del_flag` | | | |

> **Không có cột `value`** (bỏ ở 2026-06-30): `id` định danh + lưu (documents FK theo `id`), `label` hiển thị — hai cột text là thừa. Cột `code` máy (ổn định, tham chiếu nơi khác) **chưa thêm** — bổ sung nullable khi danh mục §3.8 nào đó thực sự cần (YAGNI).

**Index:** `UNIQUE (category_code, label) WHERE del_flag=0`; `INDEX (category_code) WHERE del_flag=0`.

**API:** CRUD `/master-data/{categoryCode}` + `/{id}` (quyền **`master.manage`**) — **nơi duy nhất tạo/sửa danh mục**; `GET /document-categories` (quyền `document.view`) trả `{id, label}` cho combobox. Combobox ở form tài liệu **chỉ chọn** (read-only, không tạo-mới tại chỗ); tạo/sửa tài liệu gửi **`categoryId`** → `documents.category_id` (BE validate `categoryId` active thuộc `documentCategory`, sai → **400**). Màn quản lý FE: route `master`.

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
- **permissions (hệ thống/cũ)**: `USER_READ`, `USER_WRITE`; `RBAC_MANAGE` đã được **rename** thành `permission.manage` bởi migration `20260702000000` (mọi gán role/route cũ theo `permission_id` giữ nguyên). `USER_READ`/`USER_WRITE` được backfill `category` = `'Hệ thống'` bởi migration `20260702100000`.
- **permissions (24 quyền nghiệp vụ, có `category`)** — seed ở migration `20260626000000_sso_identity_refactor.sql`:

| Category | Codes |
|---|---|
| Quản lý khuôn | `mold.view`, `mold.create`, `mold.edit`, `mold.delete` |
| Thử khuôn (NMD) | `trial.view`, `trial.record` *(seed sẵn nhưng chưa gán route — API `/molds/{id}/trials*` thực tế dùng `mold.view`/`mold.edit`, xem bảng `mold_trials`)* |
| Bàn giao | `handover.view`, `handover.submit`, `handover.approve` |
| Khuôn sự cố | `incident.view`, `incident.create`, `incident.fix` *(gán route + gán role ADMIN ở migration `20260711160000` — xem bảng `repairs`)* |
| Bảo trì & bảo dưỡng | `maintenance.view`, `maintenance.record`, `maintenance.config` *(`view`/`record` gán route ở migration `20260711100000` — xem bảng `maintenance_records`; `config` seed sẵn nhưng chưa gán route, chưa có màn cấu hình)* |
| Nhập số shot SX | `shot.view`, `shot.record` |
| Tài liệu (chung) | `document.view`, `document.upload`, `document.create`, `document.delete` *(document.delete seed ở `20260628150000`)* |
| Tài liệu theo khuôn | `mold.document.view`, `mold.document.edit` *(seed ở `20260629000000`; edit = thêm/sửa/upload/xóa, tách khỏi document.* và mold.edit)* |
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
| `20260627100000_create_molds.sql` | Bảng **`molds`** (domain khuôn) + index `stage`/`customer` + seed `route_permissions` `/molds*` → `mold.*` (servletPath-relative) |
| `20260627100001_create_mold_products.sql` | Bảng **`mold_products`** + unique `(mold_id, code)` active + seed routes `/molds/{id}/products*` & `/molds/{id}/overview` → `mold.view/edit` |
| `20260628000000_fix_route_permissions_prefix.sql` | Strip prefix `/api/v1` khỏi `route_permissions.path_pattern` (seed cũ sai → không khớp servletPath filter) |
| `20260628120000_create_activity_log.sql` | Bảng **`activity_log`** (nhật ký hoạt động) + index `created_at`/`mold_id`/`entity_type` |
| `20260628130000_seed_route_mold_activities.sql` | Seed route `GET /molds/{id}/activities` → `mold.view` (đọc nhật ký theo khuôn) |
| `20260628140000_create_files_and_mold_cad.sql` | Bảng **`files`** + **`mold_cad_files`** (upload CAD 2 pha) + seed routes `/molds/{id}/cad-files*` & `/cad-files/{fileId}*` → `mold.view/edit` |
| `20260628150000_create_documents.sql` | Bảng **`documents`** + **`document_versions`** (thư viện tài liệu, versioning) + quyền mới **`document.delete`** (gán ADMIN) + seed routes `/documents*` → `document.view/upload/create/delete` |
| `20260629000000_mold_documents.sql` | Thêm **`documents.mold_id`** (tài liệu theo khuôn) + quyền **`mold.document.view/edit`** (gán ADMIN) + seed routes `/molds/{moldId}/documents*` |
| `20260629120000_master_data_doc_category.sql` | Bảng **`master_data`** (danh mục dùng chung) + đổi `documents.category` → **`category_id` FK** (backfill) + seed routes `/master-data/*` (`master.manage`) & `/document-categories` (`document.view`) |
| `20260702000000_permission_manage_rename.sql` | Hợp nhất `RBAC_MANAGE` → `permission.manage` (rename tại chỗ qua `permission_id`, có guard idempotent chống chạy lại làm mất gán ADMIN/route admin) |
| `20260702100000_rbac_permission_config_routes.sql` | Seed `route_permissions` cho các endpoint màn Cấu hình quyền §3.7 (`/admin/permissions*`, `/admin/employees`, `/admin/permission-groups*`) gate `permission.manage` + backfill `category='Hệ thống'` cho `USER_READ`/`USER_WRITE` |
| `20260706120000_expand_molds_runner_status.sql` | Thêm **`molds.runner_type VARCHAR(20)`** (kiểu runner Hot/Cold, slice 1 #57) + backfill `status='active'` cho khuôn chưa có trạng thái + seed route `GET /molds/export` → `mold.view` |
| `20260707000000_route_mold_summary.sql` | Seed route `GET /molds/summary` → `mold.view` (thống kê đếm khuôn, dashboard v1); không đổi schema |
| `20260708100000_add_mold_plan_dates.sql` | Thêm **`molds.plan_inspect_date`** / **`plan_mp_date`** (DATE, mốc kế hoạch thử khuôn NMD) — **đã DROP bởi `20260708120000`** |
| `20260708110000_create_mold_trials.sql` | Bảng **`mold_trials`** + **`mold_trial_files`** (thử khuôn NMD, tái dùng `files`) + seed routes `/molds/{id}/trials*` → `mold.view/edit`, `/mold-trial-files/{fileId}` → `mold.view` |
| `20260708120000_drop_plan_dates.sql` | **Milestone plan slice 1**: DROP **`molds.plan_inspect_date`** / **`plan_mp_date`** — thay bằng lịch mốc cấu hình (`mold_milestones`) |
| `20260708130000_create_mold_milestones.sql` | Bảng **`mold_milestones`** (lịch mốc kế hoạch thử khuôn per-khuôn, FK `mold_trials` cho slice sau) + seed routes `/molds/{id}/milestones` (GET→`mold.view`, PUT→`mold.edit`) |
| `20260708140000_link_trial_milestone.sql` | **Milestone plan slice 2**: thêm **`mold_trials.milestone_id`** (nullable, FK → `mold_milestones(id)`) — link ghi nhận thử khuôn với mốc kế hoạch tương ứng |
| `20260708160000_create_mold_trial_conditions.sql` | **Ghi nhận hiện trạng thử khuôn slice 1**: bảng **`mold_trial_conditions`** + **`mold_trial_condition_files`** (tái dùng `files`) + seed routes `GET /mold-trial-cond-files/{fileId}`→`mold.view`, `PATCH /mold-trial-conditions/{conditionId}`→`mold.edit` (route PATCH seed sẵn cho slice 2, chưa có controller) |
| `20260708170000_add_condition_resolved_at.sql` | **Cải tiến bảng hiện trạng**: thêm **`mold_trial_conditions.resolved_at DATE`** (ngày xử lý, đi kèm `PATCH /mold-trial-conditions/{id}` nhận thêm `resolvedAt`) |
| `20260710100000_create_mold_handovers.sql` | Bảng **`mold_handovers`** + **`mold_handover_files`** (bàn giao khuôn mới → MP, tái dùng `files`) + unique `(mold_id)` active + seed routes `/molds/{id}/handover*` → `mold.view/edit`, `/mold-handover-files/{fileId}` → `mold.view` |
| `20260711100000_create_maintenance.sql` | **Bảo dưỡng khuôn (slice 3 #59)**: bảng **`maintenance_records`** + **`maintenance_check_results`** + **`maintenance_references`** + seed 1 GUIDE/1 NOTE/5 CHECK_ITEM mẫu (guard idempotent) + seed routes `/molds/maintenance/due` & `/maintenance/references` & `/molds/{id}/maintenance` → `maintenance.view`, `/molds/{id}/maintenance/start` & `/maintenance-records/{recordId}/complete` → `maintenance.record` |
| `20260711140000_route_mold_shots.sql` | **Ghi nhận shot khuôn**: seed route `POST /molds/{id}/shots` → `mold.edit` — **chỉ seed route, KHÔNG DDL** (dùng lại `molds.total_shots`/`shots_after_maint` sẵn có, xem bảng `molds` ở trên) |
| `20260711160000_create_repairs.sql` | **Sửa chữa khuôn (slice 2 #58)**: bảng **`repairs`** + **`repair_files`** (tái dùng `files`) + seed `master_data` category **`defectType`** (8 nhãn) + seed 8 routes `/defect-types`, `/repairs*`, `/repairs/{id}/files/{fileId}`, `/molds/{id}/repairs`, `/repairs/{id}/start`, `/repairs/{id}/complete` → `incident.view/create/fix` + gán 3 quyền `incident.*` cho role ADMIN |
| `20260712100000_route_ng_kpi.sql` | **Dashboard NG (slice 4 #60)**: seed route `GET /molds/ng-kpi` → `mold.view` — **chỉ seed route, KHÔNG DDL** (aggregate từ `repairs`+`molds` đã có sẵn) |

## Ghi chú / việc còn lại

- **EPIC P1b hoàn tất** với bảng `molds` + `mold_products` (mã SP) + `files`/`mold_cad_files` (CAD upload 2 pha) + `activity_log` (nhật ký hoạt động). **EPIC #55 (ToolingHub redesign) đã HOÀN TẤT cả 5 slice**: bảo dưỡng (`maintenance_records`/…, slice 3 #59), sự cố/sửa chữa (`repairs`/…, slice 2 #58), và dashboard NG tổng hợp (`GET /molds/ng-kpi`, slice 4 #60 — chỉ seed route, KHÔNG bảng mới, aggregate từ `repairs`+`molds` sẵn có) — xem `CONTEXT.md` + [`ROADMAP`](../../docs/ROADMAP.md). Khi thêm domain mới muốn ghi nhật ký: publish thêm event tương tự `MoldActivityEvent` rồi mở rộng `EActivityEntityType` (hoặc dùng lại `forMold` nếu thao tác chỉ đổi dữ liệu khuôn, như bảo dưỡng); màn hình đọc nhật ký (`activity.view`) làm ở P6.
- **`route_permissions.path_pattern` = servletPath (KHÔNG `/api/v1`).** Seed cũ `20260618000001` lỡ thêm prefix `/api/v1` → **đã sửa bằng migration `20260628000000`** (strip prefix); migration `molds` đúng từ đầu (`/molds*`).
- **codien (MySQL, read-only)** là DB ngoài, **không** thuộc schema này — chỉ được query qua gate (`MoldProfileAccessGate`) để kiểm quyền truy cập app; không có FK tới nó. Khi bật (`app.codien.enabled=true`) sẽ có **2 DataSource** → DataSource Postgres nghiệp vụ khai **`@Primary`** + `sqlSessionFactory` chính `@Primary` (`MyBatisConfig`); codien dùng `codienSqlSessionFactory` scan riêng `persistence.dao.codien` (`CodienDataSourceConfig`). Thiếu `@Primary` → lỗi "expected single matching bean ... found 2 SqlSessionFactory".
- Một số `route_permissions` seed cũ trỏ tới `/admin/users` (CRUD đã gỡ ở refactor SSO) — nên rà/cập nhật dữ liệu route_permissions cho khớp tập endpoint hiện tại khi triển khai.
