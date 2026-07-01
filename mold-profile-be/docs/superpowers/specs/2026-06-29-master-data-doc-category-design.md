# Master Data — Danh mục category tài liệu — Thiết kế

> ⚠️ **Đã tinh chỉnh (2026-06-30):** phần cột `value` + combobox tạo-mới (`resolveOrCreate`) trong spec này **đã bị thay thế** bởi [`2026-06-29-master-data-drop-value-design.md`](2026-06-29-master-data-drop-value-design.md) — bỏ `value` (chỉ `id`+`label`), danh mục **read-only** (chỉ tạo/sửa ở màn Master Data), document lưu `categoryId`. Đọc spec đó cho hiện trạng.

> **Trạng thái:** spec đã chốt qua brainstorm 2026-06-29. Khởi đầu Master Data (§3.8, vốn P1a) ở phạm vi hẹp: chỉ danh mục **category của tài liệu**. Đổi `documents.category` (free-text) → có quản lý.
> **Nguồn:** CONTEXT §3.7/§3.8 (màn Master Data, quyền `master.manage`), feature documents #42/#44.

## Mục tiêu

Quản lý **danh mục category của tài liệu** qua Master Data thay vì free-text: bảng `master_data` tổng quát (forward-compatible với 12 danh mục §3.8) nhưng issue này CHỈ dùng danh mục `documentCategory`; `documents.category` đổi sang **FK** vào master_data; form tài liệu dùng **combobox chọn-hoặc-gõ-mới**; có **màn Master Data (route `master`)** để quản lý danh mục.

**KHÔNG thuộc phạm vi:** 11 danh mục còn lại của §3.8 (severity/stage/moldType/...) — để P1a; chỉ dựng khung generic + danh mục `documentCategory`.

## Phạm vi (đã chốt brainstorm)
1. Bảng `master_data` tổng quát; issue này chỉ `documentCategory`.
2. `documents.category` → **FK `category_id`** → master_data.
3. Combobox **chọn hoặc gõ mới**; gõ mới → BE upsert master_data rồi gắn id (FE luôn gửi **value string**, BE resolve→id).
4. **BE CRUD** danh mục (quyền `master.manage`) + **màn quản lý ở route `master`** (FE) + combobox trong form tài liệu.
5. Code danh mục riêng **`documentCategory`** (KHÔNG tái dùng `department`).

## Kiến trúc dữ liệu

### `master_data` — danh mục dùng chung (generic)
| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | PK, identity | |
| `category_code` | VARCHAR(50) | NOT NULL | Mã danh mục (issue này: `documentCategory`; sau: severity/stage/…) |
| `value` | VARCHAR(255) | NOT NULL | Giá trị (vd `NMD`, `Bảo trì`) |
| `label` | VARCHAR(255) | null | Nhãn hiển thị (mặc định = value nếu trống) |
| `sort_order` | INT | NOT NULL default 0 | Thứ tự hiển thị |
| `active` | SMALLINT | NOT NULL default 1 | 1=hiển thị trong dropdown; 0=ẩn (deactivate) |
| audit + `del_flag` | | | quy ước chung |

**Index:** `UNIQUE (category_code, value) WHERE del_flag=0`; `INDEX (category_code) WHERE del_flag=0`.

### `documents` — đổi category sang FK
- Bỏ cột `category` (VARCHAR), thêm **`category_id` BIGINT NULL** FK→`master_data(id)`.
- **Migration backfill:** distinct `documents.category` (text, del_flag=0, không rỗng) → seed `master_data(category_code='documentCategory', value=<text>, label=<text>)`; set `documents.category_id` theo value; rồi DROP cột `category`.
- Áp cho cả tài liệu chung (#42) lẫn theo khuôn (#44) — chung 1 bảng.

### Regenerate entity (CẨN THẬN — bài học #44)
Sinh `MasterData` (bảng mới) + regenerate `Document` (category→category_id). **Chỉ generate 2 bảng này**, xóa mapper XML trước khi generate để tránh generator merge-append nhân đôi resultMap toàn bộ mapper.

## Quyền (RBAC)
- `master.manage` (đã seed §3.8) — cho CRUD danh mục master.
- **Auto-create khi gõ mới**: lúc tạo/sửa tài liệu, nếu category value chưa có → service **upsert master_data** dưới **quyền ghi tài liệu** (`document.create` / `mold.document.edit`), KHÔNG đòi `master.manage` (để combobox gõ-mới hoạt động cho người soạn tài liệu). Quản lý tường minh (rename/deactivate/xóa) mới cần `master.manage`.

## API (servletPath, không prefix `/api/v1`)

**Master data (generic, quyền `master.manage`):**
| Method | Path | Ghi chú |
|---|---|---|
| GET | `/master-data/{categoryCode}` | list active theo sort (FE combobox + màn quản lý) |
| POST | `/master-data/{categoryCode}` `{value, label?}` | thêm (409 nếu trùng value active) |
| PUT | `/master-data/{categoryCode}/{id}` `{value?, label?, sortOrder?, active?}` | sửa/đổi thứ tự/ẩn-hiện |
| DELETE | `/master-data/{categoryCode}/{id}` | xóa mềm |

**Document create/update (chung + theo khuôn):** request thêm/giữ field `category` = **value string** (tùy chọn). BE resolve: rỗng→`category_id=null`; có→tìm `master_data(documentCategory, value)` active, không có thì tạo → gán `category_id`. List/detail **join** master_data → trả field `category` (= value) như shape cũ (FE không đổi cấu trúc đọc). Tài liệu giữ combobox gửi value (như #42/#44 nhưng giờ value đến từ master + cho gõ mới).

## Frontend
- **`CategoryCombobox.vue`** (shared): nạp `GET /master-data/documentCategory`, cho chọn value có sẵn hoặc gõ mới (Nuxt UI `USelectMenu` createable hoặc tương đương); phát ra value string. Gắn vào `DocumentFormModal` (dùng chung global + per-mold) thay input/datalist category hiện tại.
- **Màn Master Data — route `master`** (đã có trong sidebar/router? kiểm; nếu chưa thì thêm): layout đơn giản — danh sách danh mục bên trái (hiện chỉ `documentCategory`), bảng giá trị bên phải + thêm/sửa/deactivate/sắp xếp. Gated `master.manage`. Feature `features/master-data` (api + composable + components).

## Lỗi & log
BE `ServiceException` envelope (400/403/404/409); FE `getApiErrorMessage`. Log INFO MasterDataCreated/Updated/Deleted.

## Test
- BE integration (H2): master_data CRUD + RBAC `master.manage` (user thiếu quyền → 403); trùng value → 409. Document create với category cũ (dùng id sẵn) / mới (auto-create master entry, không cần master.manage) / rỗng (null); list/detail trả `category` value đúng; rename master value → tài liệu phản ánh (vì FK). Cả global lẫn per-mold.
- FE: typecheck 0 lỗi.

## Quyết định đã chốt (brainstorm)
1. Bảng `master_data` generic; issue chỉ `documentCategory`.
2. `documents.category_id` FK→master_data; combobox chọn-hoặc-gõ-mới; FE gửi value, BE resolve→id (upsert khi mới).
3. CRUD danh mục (master.manage) + màn quản lý route `master` + combobox form.
4. Code danh mục `documentCategory` (riêng, không dùng department).
5. Auto-create-on-type dưới quyền ghi tài liệu; quản lý tường minh cần master.manage.
