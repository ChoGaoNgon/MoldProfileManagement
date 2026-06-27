# Feature: Mold backbone (P1b) — Design spec

> **Phase:** P1 (xương sống khuôn), **lát P1b** — làm Mold trước, Master Data (P1a) sau.
> **Ngày:** 2026-06-27 · **Trạng thái:** đã brainstorm + chốt, chờ viết plan.
> **Tham chiếu:** nghiệp vụ [`CONTEXT.md`](../../../../CONTEXT.md) §3.2/§3.3/§4.1/§8/§13.2-3/§14.2/§15/§16; lộ trình [`docs/ROADMAP.md`](../../../../docs/ROADMAP.md) P1; convention BE [`mold-profile-be/CLAUDE.md`](../../../CLAUDE.md) ("Feature CRUD pattern 10 mục"); schema hiện tại [`mold-profile-be/docs/DATABASE.md`](../../DATABASE.md).

## 1. Mục tiêu

Dựng **xương sống quản lý khuôn**: thực thể `Mold` + CRUD + Danh sách (tìm kiếm/phân trang) + Chi tiết tab **Tổng quan** + danh sách sản phẩm + upload/quản lý file CAD. Đây là nền để các lifecycle tab (Thử khuôn → Bàn giao → Sản xuất/Bảo trì → Sự cố, P2–P5) bám vào.

## 2. Phạm vi

**Trong P1b:**
- Entity `Mold` + migration + CRUD API (list/detail/overview/create/update/delete).
- Danh sách khuôn: tìm kiếm (mã/tên/model/khách hàng) + lọc theo `stage` + phân trang 10/trang.
- Chi tiết khuôn: tab **Tổng quan** (read-only theo nhóm) + section **Sản phẩm** (thêm/xóa) + section **File CAD** (upload/list/tải/xóa).
- Form **Thêm** + **Sửa** khuôn (Sửa tái dùng form Thêm).
- Upload CAD bất đồng bộ hai pha (lean) — xem §6.

**Hoãn (ngoài P1b):**
- **3D viewer** (render CAD) → P6 spike.
- **Master Data** (P1a): dropdown của form tạm dùng `<datalist>` + hằng số hardcode ở `framework`/`shared`, swap sang Master Data sau.
- 5 tab còn lại (Thử khuôn/Bàn giao/Khuôn sự cố/Bảo trì/Tài liệu) = **placeholder**.
- Auto-tạo event "Nhận bàn giao khuôn từ nhà máy" trong trial timeline khi tạo khuôn (§4.1) → để **P2** (khi có trial timeline).
- Tài liệu đính kèm khi tạo khuôn (§4.1 "Tài liệu đính kèm") → để P6 (Tài liệu/version).

## 3. Lệch CONTEXT (đã chốt khi brainstorm)

| CONTEXT | Quyết định P1b | Lý do |
|---|---|---|
| §14.2 `molds.id UUID` | **`mold_id BIGINT` identity**; `code VARCHAR(100)` UNIQUE (nhà máy cấp, tự nhập) | Đồng bộ convention RBAC + mybatis-generator/audit hiện có; định danh nghiệp vụ là `code`. |
| §14.2 `created_by UUID REFERENCES users(id)` | audit `created_by`/`updated_by` **VARCHAR(50) = empCode** (qua `AuditInterceptor`) | users đã refactor sang `emp_code` (xem DATABASE.md). |
| §16 lưu nested `/molds/{id}/cad/` tên gốc | lưu **phân cấp theo loại + khuôn**: `mold_cad/{mold_id}/{uuid}.ext`; tên **random**; DB (`files.storage_path`) ánh xạ id→tên gốc→đường dẫn lưu | dễ tìm/backup/xóa theo khuôn, không thư mục khổng lồ, chống đụng tên + path-traversal; bảng `files` generic tái dùng cho docs/incident sau. |
| §13.2 path `/api/molds` | giữ ở domain `/molds` (context-path `/api/v1`), **không** `/admin/` | `/admin/*` dành cho RBAC admin; mold là domain. |

## 4. Data model

Migration mới (Postgres) + mirror H2 test (`schema.sql`/`data.sql`). Soft delete `del_flag`, audit VARCHAR empCode theo convention.

### 4.1 `molds`
`mold_id BIGINT GENERATED ... PK` · `code VARCHAR(100) NOT NULL UNIQUE` · `name VARCHAR(255) NOT NULL` · đầy đủ trường NMD (§8.1) + bảo trì (§8.2): `customer, model, hi_code, die_no, type, cavity, gate_type, hot_runner, water_screw, oil_valve, weight DECIMAL(10,2), sprue_dia, locating_ring, size, surface, insert_sets, lifters, sliders, date_pins, connectors, gas_coils, date_year/month/day, mold_temp, plastic_color, plastic_prop, core_material, special_note TEXT, receive_date DATE, hsk_class, hsk_pos, mold_pos, condition, status, stage VARCHAR(20) NOT NULL DEFAULT 'develop', warranty_shots BIGINT, total_shots BIGINT DEFAULT 0, last_prod_date, last_maint_date, shots_at_last_maint, shots_after_maint, maint_shot_threshold BIGINT DEFAULT 100000, max_maint_days INT DEFAULT 240, maint_note TEXT, note TEXT` · audit (`created_by/updated_by VARCHAR(50)`, `created_at/updated_at`) · `del_flag SMALLINT DEFAULT 0`.
Index: `code` (unique đã có), `stage`, `customer`.

### 4.2 `mold_products`
`id BIGINT PK` · `mold_id BIGINT NOT NULL REFERENCES molds(mold_id)` · `code VARCHAR(100) NOT NULL` · audit · `del_flag`. Unique `(mold_id, code) WHERE del_flag=0`.

### 4.3 `files` (generic, tái dùng)
`id BIGINT PK` · `original_name VARCHAR(255) NOT NULL` · `storage_path VARCHAR(512) NOT NULL UNIQUE` (đường dẫn **tương đối** dưới `app.files.path`, gồm loại + chủ sở hữu + tên random — vd `mold_cad/{mold_id}/{uuid}.ext`) · `ext VARCHAR(16)` (lưu **viết HOA** — GLTF/DWG/ELT/IFC/STP/GLB, §8.3; tách riêng để truy vấn/badge và làm **khóa chọn renderer cho CAD viewer online sau này**) · `content_type VARCHAR(100)` · `size_bytes BIGINT` · `status VARCHAR(16) NOT NULL DEFAULT 'STORED'` (STORED/PROCESSING/READY/FAILED) · `checksum VARCHAR(64)` (SHA-256) · `error_message TEXT` · audit · `del_flag`.

### 4.4 `mold_cad_files` (link mold ↔ file)
`id BIGINT PK` · `mold_id BIGINT NOT NULL REFERENCES molds(mold_id)` · `file_id BIGINT NOT NULL REFERENCES files(id)` · audit · `del_flag`. Index `(mold_id) WHERE del_flag=0`.

## 5. API (BE)

Theo **"Feature CRUD pattern 10 mục"** (controller ở `application/api/.../controller`, service interface ở `business-interface`, impl ở `business-implementation`, DTO flow REQUEST→DXO→…→RESPONSE, path khai ở `endpoint.yml` + SpEL, `@PreAuthorize('hasAuthority(...)')`). Quyền theo §13.2 (mã đã seed trong `permissions`).

| Method | Path (sau `/api/v1`) | Mô tả | Quyền |
|---|---|---|---|
| GET | `/molds` | Danh sách (paginate 10 + filter) | `mold.view` |
| GET | `/molds/{id}` | Chi tiết (toàn bộ field) | `mold.view` |
| GET | `/molds/{id}/overview` | Tổng quan (mold + products + gauges tính sẵn) | `mold.view` |
| POST | `/molds` | Tạo (stage=develop) | `mold.create` |
| PUT | `/molds/{id}` | Sửa | `mold.edit` |
| DELETE | `/molds/{id}` | Xóa mềm | `mold.delete` |
| GET/POST/DELETE | `/molds/{id}/products` (+`/{code}`) | Quản lý mã SP | `mold.view`/`mold.edit` |
| POST | `/molds/{id}/cad-files` (multipart) | Upload CAD (pha 1) | `mold.edit` |
| GET | `/molds/{id}/cad-files` | List CAD của khuôn | `mold.view` |
| GET | `/cad-files/{fileId}` | Trạng thái 1 file (cho poll) | `mold.view` |
| GET | `/cad-files/{fileId}/download` | Tải file | `mold.view` |
| POST | `/cad-files/{fileId}/reprocess` | Retry xử lý (không re-upload) | `mold.edit` |
| DELETE | `/cad-files/{fileId}` | Xóa file (soft + xóa đĩa tùy chọn) | `mold.edit` |

- **List**: `MoldListRequest extends PaginatedListRequest` (field filter: `keyword`, `stage`); service dùng `PageHelper` + join tối thiểu (tổng shot/maint% tính từ cột sẵn có); KHÔNG `@RequestParam` rời rạc.
- **Phân quyền route động**: seed `route_permissions` cho mọi route `/molds*`, `/cad-files*` → mã `mold.*` (để `DynamicAuthorizationFilter` phủ ở prod; dev profile đã nới `fail-fast-on-missing=false`).
- **`FileStorageService`** (framework/api): API generic theo **đường dẫn tương đối** — `store(relativePath, stream)` ghi **streaming** ra `${app.files.path}/{relativePath}` (mặc định `/app/files`, mount Docker), tự tạo thư mục cha; `load(relativePath) → Resource`; `delete(relativePath)`. Caller (CadFileService) dựng `relativePath = mold_cad/{moldId}/{uuid}.ext`. Whitelist ext (`.elt/.dwg/.gltf/.glb/.ifc/.stp`) + max **200MB** (đặt giới hạn tại service); **chống path-traversal**: canonicalize và đảm bảo nằm trong `app.files.path`.

## 6. CAD upload — async hai pha (lean)

File CAD 50–100MB. Tách upload và xử lý; **không** dùng jobs-table/MQ ở P1b — trạng thái nằm trên hàng `files`, `jobId = file_id`.

```
Controller → UploadService (lưu file streaming, tạo files STORED, trả file_id ngay)
                  ↓ @Async (executor riêng)
            UploadProcessor (checksum SHA-256 → READY; chỗ cắm thumbnail/3D-metadata sau)
                  ↓
            cập nhật files.status = READY | FAILED (+ error_message)
```

- **Vòng đời `files.status`**: `STORED` → `PROCESSING` → `READY` | `FAILED`.
- **Pha 1 (đồng bộ, nhanh):** nhận multipart, stream ra đĩa, tạo `files(STORED)` + `mold_cad_files`, **trả ngay** `{ fileId, status }`.
- **Pha 2 (`@Async`):** `UploadProcessor` (bean tách biệt — tránh self-invocation) set `PROCESSING` → checksum → `READY`/`FAILED`. P1b chỉ checksum; thumbnail/đọc metadata 3D cắm vào đây ở slice 3D.
- **Retry:** `POST /cad-files/{id}/reprocess` chạy lại processor trên file đã lưu — **không upload lại**.
- **Hạ tầng:** `@EnableAsync` + `ThreadPoolTaskExecutor` riêng (vd `cadUploadExecutor`); cấu hình `app.files.path`.
- **Lên queue sau:** thay thân `@Async` bằng publish RabbitMQ/Kafka — API + FE **không đổi**.

## 7. Frontend (FSD · TanStack Query · VeeValidate+Zod · Nuxt UI · tái dùng base components shell)

- `features/mold/api/moldApi.ts` — gọi qua `httpClient` (KHÔNG axios trong component).
- **MoldListPage** (thay placeholder): ô tìm kiếm + label "X khuôn" + nút "＋ Thêm khuôn" → `DataTable` (cột: Mã[mono] · Tên/Khách+model · Giai đoạn[`StatusBadge` kind=stage] · Tình trạng · Tổng shot[align right] · Bảo trì[badge + %]) + `TablePagination` (10/trang, reset trang khi tìm). Click dòng → detail. Server-state qua `useQuery`.
- **MoldDetailPage**: header (‹ back, tên + `StatusBadge` stage, mã/khách/model/vị trí, nút **Sửa**) + `PageTabs` (Tổng quan active; 5 tab khác = placeholder "sẽ build ở phase sau"). Tab **Tổng quan**: các nhóm field read-only (§3.3) + section **Sản phẩm** (chip + input "＋ Thêm SP" + ×, `useMutation` + invalidate) + section **File CAD** (list + upload + tải + xóa; **không** 3D).
- **Form Thêm/Sửa** (`ModalShell` hoặc page): section theo §4.1; **dropdown = `<input>`+`<datalist>`** với option **hardcode** (hằng số ở `shared/constants` — sẽ thay bằng Master Data ở P1a); Zod schema (§9); upload CAD trong/sau form với `onUploadProgress` (axios) + poll trạng thái xử lý 1s tới READY/FAILED + nút Retry; Sửa = mở form điền sẵn → `PUT` + invalidate.
- **Gauge bảo trì**: tái dùng `GaugeBar` (shot sau BD / ngưỡng; ngày từ BD / max) cho list-badge % và overview.

## 8. Upload UX (FE)
- Pha 1: `axios` `onUploadProgress` → thanh % truyền file.
- Pha 2: nhận `fileId` → `GET /cad-files/{fileId}` **mỗi 1s** → badge `PROCESSING`→`READY`/`FAILED`; `FAILED` hiện nút **Retry** (`POST …/reprocess`).

## 9. Validation (§15)
- `code` required, unique, ≤100; `name` required ≤255; `customer` required; `stage` ∈ {develop,handover,production,maintenance,storage}; `maint_shot_threshold` > 0; `max_maint_days` 1–730.
- 2 lớp: FE Zod (form) + BE `jakarta` (DXO). Trùng `code` → **409** (`ServiceException(CONFLICT)`).
- Enum DB-code (stage…) → hằng số `framework/enums` (vd `EMoldStage`), KHÔNG hardcode rải rác.

## 10. Error handling · Logging
- `ServiceException(HttpStatus, message)` → envelope chuẩn (`ErrorResponse`/`ErrorCode`); 404 not found, 409 trùng code, 400 validate, 403 RBAC.
- Log business event (INFO): tạo/sửa/xóa khuôn (kèm `mold_id`/`code`), upload CAD (kèm `fileId`, size), xử lý READY/FAILED. KHÔNG log nội dung file.

## 11. Testing
- **BE** integration (H2 PostgreSQL mode, KHÔNG mock; mint JWT empCode + Bearer): CRUD happy path · validate 400 · RBAC 403 · 404 · 409 trùng code · list filter+paginate · products add/remove · CAD upload (status STORED→READY) + reprocess + download.
- **FE** unit (Vitest): Zod form validate; list render + paginate; upload progress/poll state machine.

## 12. Ngoài phạm vi / hoãn
3D viewer · Master Data (P1a, dropdown tạm hardcode) · 5 lifecycle tab (P2–P5) · auto trial-event khi tạo (P2) · tài liệu đính kèm/version (P6) · MQ cho upload (chỉ khi scale).

## 13. Open items (cho người triển khai)
1. Chốt danh sách option **hardcode tạm** cho từng dropdown (customer/moldType/gateType/surface/plastic/coreMaterial/hskClass/location) — lấy từ "Dữ liệu mẫu" §3.8; sẽ thay bằng Master Data ở P1a.
2. `overview` "gauges": công thức maint% = `shots_after_maint / maint_shot_threshold` và `days_since_last_maint / max_maint_days` (mốc cảnh báo 85%, §3.3 tab5/§7) — tính ở service hay FE? Đề xuất: BE trả số liệu thô, FE tính % + màu qua `GaugeBar`.
3. Xóa file CAD: chỉ soft-delete bản ghi hay xóa cả file đĩa? Đề xuất soft-delete bản ghi, dọn đĩa bằng job sau (P6).

## 14. Self-review
- **Placeholder:** không — mỗi tầng có bảng/endpoint/contract cụ thể; open items là quyết định nhỏ có đề xuất sẵn.
- **Nhất quán:** PK BIGINT + audit empCode đồng bộ toàn spec; quyền `mold.*` khớp seed `permissions`; route_permissions được seed cho route mới.
- **Scope:** gói gọn 1 plan (Mold backbone); Master Data/3D/lifecycle tách phase khác.
- **Mâu thuẫn:** các lệch CONTEXT đã liệt kê tường minh ở §3.
