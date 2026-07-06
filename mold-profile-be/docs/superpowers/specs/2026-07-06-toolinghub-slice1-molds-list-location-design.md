# ToolingHub Slice 1 — Danh sách khuôn + Vị trí khuôn — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-06. Slice 1 của EPIC #55 (issue #57). Fullstack. Nguồn: blueprint `2026-07-06-toolinghub-redesign-blueprint.md` §2/§4.1 + prototype `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` (dòng 183). Dựng trên nền design-system đã fixed (PR #70).

## 1. Bối cảnh & phát hiện

Bảng `molds` đã có **56 cột** (dựng từ P1b "mold backbone" cho hồ sơ khuôn NMD đầy đủ). Đối chiếu prototype cho thấy **hầu hết cột cần đã có sẵn** → migration Slice 1 rất nhỏ. Các màn nghiệp vụ hiện là placeholder; Slice 1 dựng 3 màn thật.

## 2. Quyết định đã chốt (KHÔNG hỏi lại)

| # | Quyết định |
|---|---|
| 1 | **Giữ toàn bộ form nhập NMD hiện có (~42 field)**, re-style bằng component design-system; **thêm field mới theo design mới**. Modal Thêm/Sửa KHÔNG rút gọn còn 8 ô như prototype (đánh đổi có chủ đích: ưu tiên giữ dữ liệu chi tiết). **Bảng Danh sách** thì đúng 8 cột prototype. |
| 2 | **Vị trí** dùng thẳng cột `molds.mold_pos` (VARCHAR text tự do) — KHÔNG thêm bảng/FK master_data. |
| 3 | **Xuất Excel = server-side Apache POI** (`GET /molds/export`). Chưa có template → POI sinh sheet gọn; viết theo hướng **nạp template** để sau thả file mẫu vào `resources`. |
| 4 | Khuôn **tạo mới mặc định `stage=develop` (Khuôn mới)** + `status=active` (Hoạt động). (Khớp hành vi code hiện tại.) |
| 5 | Màn Danh sách **dùng chung 1 component cho cả 2 tab**: Khuôn MP lọc `stage=production`, Khuôn mới lọc `stage=develop`. "Thêm mới" → khuôn develop → hiện ở tab Khuôn mới. Chỉ tab "Vấn đề" (dev-problem) còn placeholder. |
| 6 | Giữ **ô tìm kiếm** (keyword) trên Danh sách — bổ sung thực dụng ngoài prototype (bảng khuôn không search thì khó dùng). |

## 3. Data model

### 3.1 Migration (mới, nhỏ)
File `mybatis-schema-migration/.../scripts/20260706xxxxxx_molds_runner_status.sql`:
- `ALTER TABLE molds ADD COLUMN IF NOT EXISTS runner_type VARCHAR(20);` — kiểu runner Hot/Cold (phân biệt với `hot_runner` INT là số lượng).
- Không đổi cột `status` (VARCHAR(100) đã có) — chỉ chuẩn hoá giá trị qua enum ở tầng app. Backfill tùy chọn: `UPDATE molds SET status='active' WHERE status IS NULL OR status='';`
- `//@UNDO`: `ALTER TABLE molds DROP COLUMN IF EXISTS runner_type;`
- KHÔNG thêm bảng/route mới (dùng lại `/molds*` + thêm route `/molds/export`).

### 3.2 Enum `EMoldStatus` (framework/enums)
4 mã DB-code + nhãn + map badge design-system (`BADGE.status`):

| Code | Nhãn (VI) | Badge kind=status |
|---|---|---|
| `active` | Hoạt động | `ok` (xanh) |
| `maintenance` | Bảo dưỡng | `warn` (cam) |
| `repair` | Sửa chữa | `danger` (đỏ) |
| `stopped` | Dừng | `neutral` (xám) |

`EMoldStatus.getCode()`/`getLabel()`. Khuôn mới default `active`. Giá trị `status` cũ không thuộc 4 mã → FE hiển thị fallback xám (badge neutral). Enum này forward-compatible: slice Sửa chữa/Bảo dưỡng sau sẽ đổi `status` khi mở repair/maintenance.

### 3.3 Regenerate entity `Mold`
Sau ALTER: regenerate `Mold.java` (thêm field `runnerType` + Column enum) qua mybatis-generator (xóa `MoldMapper.xml` trước khi generate — rule CLAUDE.md). Tiện thể dọn nợ đã ghi nhận: `EMoldStage` còn 3 giá trị chết (`handover`/`maintenance`/`storage` — grep xác nhận không consumer) + comment `EMoldStage.java`/`CadFile.java` trỏ CONTEXT §cũ → cập nhật/gỡ.

### 3.4 Ánh xạ cột prototype ↔ molds
| Cột prototype (bảng) | Nguồn |
|---|---|
| Mã khuôn | `molds.code` |
| Mã sản phẩm | `mold_products.code` (gộp nhiều, 1 khuôn N SP) |
| Vật liệu | `molds.core_material` |
| Số cavity | `molds.cavity` |
| Runner | `molds.runner_type` (mới) |
| Vòng ring | `molds.locating_ring` |
| Kích thước | `molds.size` |
| Tình trạng/Trạng thái | `molds.status` (qua EMoldStatus) |
| Vị trí hiện tại (màn Vị trí) | `molds.mold_pos` |

## 4. Backend API

### 4.1 Mở rộng list response
`MoldListResponse.MoldListData` thêm field cho đủ cột prototype: `productCodes: List<String>` (gộp từ `mold_products`), `coreMaterial`, `cavity`, `runnerType`, `locatingRing`, `size`, `status`, `moldPos`. (Giữ field cũ stage/shot/bảo trì để không vỡ consumer khác nếu có.)
- Tránh N+1: 1 query `mold_products` theo tập `mold_id` của trang hiện tại rồi gộp trong service (KHÔNG query per-mold).
- `MoldListRequest`/`Dxo`: giữ `keyword` + `stage` + phân trang. `stage` dùng để tab MP (`production`) vs Khuôn mới (`develop`) lọc. Sort giữ cố định `updated_at DESC` (không thêm param sort v1).

### 4.2 Endpoint xuất Excel
- `GET ${endpoint.mold.export}` = `/molds/export`, quyền `mold.view`. Nhận cùng filter (`keyword`, `stage`) qua query. Trả `ResponseEntity<byte[]>` content-type `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` + `Content-Disposition: attachment; filename="danh-sach-khuon.xlsx"`.
- Service `MoldExcelExporter` (business-implementation, tách riêng): nhận danh sách khuôn (toàn bộ khớp filter, KHÔNG phân trang) → workbook POI. Cột = cột danh sách prototype. Header row đậm + border cơ bản. **Điểm mở rộng template:** hàm build workbook viết sao cho có thể thay bằng "load `molds-template.xlsx` từ classpath + đổ data từ dòng N" khi template có sẵn (ghi TODO rõ).
- Dependency: thêm `org.apache.poi:poi-ooxml` (version quản lý qua BOM/parent) vào `business-implementation` (hoặc application/api — chọn nơi giữ POI, ghi rõ trong plan).

### 4.3 create/update
`MoldCreateRequest`/`MoldUpdateRequest` + DXO thêm `runnerType` (optional) + `status` (optional, validate ∈ EMoldStatus nếu có giá trị; mặc định `active` khi tạo). Giữ toàn bộ field NMD + `stage=develop` mặc định khi tạo (đã có).

### 4.4 Seed test
`data.sql`: bổ sung cột mới cho molds seed (`runner_type`, `status`, `mold_pos`, `core_material`, `cavity`, `locating_ring`, `size`) + seed route `/molds/export` (permission `mold.view` = id tương ứng). Thêm vài khuôn `stage=production` + `develop` để test lọc 2 tab.

## 5. Frontend

### 5.1 Danh sách (dùng chung 2 tab)
- Refactor `features/mold-list` từ `UTable` → `DataTable` design-system. Cột theo prototype (§3.4): No · Mã khuôn (đậm, màu brand) · Mã sản phẩm (join `productCodes` bằng dấu phẩy) · Vật liệu · Số cavity · Runner · Vòng ring · Kích thước · Tình trạng (`StatusBadge kind="status"` map `EMoldStatus`).
- Toolbar: **Thêm mới** (`AppButton` primary, icon `add`, mở `MoldFormModal`) + **Xuất Excel** (`AppButton` secondary, icon `download`) + ô tìm kiếm (`AppInput`, debounce). Phân trang qua `DataTable`.
- Tiêu đề + filter theo tab: props `stage` (`production` | `develop`) + tiêu đề ("Danh mục khuôn MP" / "Danh mục khuôn mới"). `useMoldList` truyền `stage`.
- Route: `mold-list` (`/molds`) stage=production; `dev-molds` (`/dev/molds`) stage=develop — thay 2 placeholder. `dev-problems` giữ placeholder.
- Row click (điều hướng chi tiết): prototype có `cursor:pointer` nhưng **chưa có màn chi tiết** trong thiết kế → v1 để row không điều hướng (bỏ pointer) hoặc mở modal Sửa. **Quyết định:** click row mở `MoldFormModal` chế độ sửa (tận dụng form sẵn có; không cần màn chi tiết riêng).

### 5.2 Vị trí (`features/location` mới)
- `DataTable` cột: No · Mã khuôn · Mã sản phẩm · Vị trí hiện tại (`moldPos`) · Trạng thái (`StatusBadge`). Tiêu đề "Vị trí khuôn", không toolbar. Route `location` (`/location`) thay placeholder. Dùng chung API list (FE chỉ đổi cột hiển thị). Phân trang qua DataTable.

### 5.3 Form Thêm/Sửa (`features/mold-form`)
- Re-style `MoldFormModal` bằng component design-system (thay input/datalist thô + UButton/UInput bằng `AppInput`/`AppSelect`/`AppButton` trong `ModalShell`). **Giữ toàn bộ 42 field NMD** + section Sản phẩm (`ProductChips`).
- Thêm 2 field: `runnerType` (`AppSelect` items Hot/Cold) + `status` (`AppSelect` 4 giá trị `EMoldStatus`, mặc định "Hoạt động"). Cập nhật `shared/validation/moldSchema.ts` (thêm 2 field optional/enum) + `MoldFormState` + `mapMoldToForm`.

### 5.4 entities/mold
- `MoldListItem` thêm field mới (`productCodes`, `coreMaterial`, `cavity`, `runnerType`, `locatingRing`, `size`, `status`, `moldPos`).
- Thêm `MoldStatus` type + `MOLD_STATUS_LABEL` + `MOLD_STATUS_OPTIONS` + map `moldStatusToBadgeCode(status)` → `'ok'|'warn'|'danger'|'neutral'` (fallback neutral).
- Excel download: `moldListApi.exportMolds(params)` → `GET /molds/export` responseType blob → trigger tải file.

## 6. Testing

- **BE integration (H2):** list trả đủ cột mới + productCodes gộp đúng (không N+1); lọc `stage=production` vs `develop` đúng tab; create khuôn có `runnerType`/`status`, default `active`/`develop`; export trả byte[] không rỗng + đúng content-type + có header cột; 403 khi thiếu `mold.view`; batch context vẫn xanh nếu đụng bean business.
- **FE:** `npm run typecheck` + `npm test`; test map `moldStatusToBadgeCode` (4 giá trị + fallback), test cột DataTable render + productCodes join, test toolbar (nút Thêm/Xuất/search). Verify tay 3 màn + Excel tải về mở được.

## 7. Ngoài phạm vi v1

- Tab "Vấn đề" (dev-problem) — placeholder.
- Màn chi tiết khuôn riêng (dùng modal Sửa thay thế).
- File template Excel thật (POI sinh sheet gọn tạm; thả template sau).
- Danh mục vị trí có cấu trúc (master_data) — dùng text tự do.
- Sort theo cột từ client (giữ `updated_at DESC`).
- Dashboard/Bảo dưỡng/Sửa chữa (slice 2–4).

## Đọc lại prototype
`design/Quan Ly Khuon - Standalone.html` dòng 183. Anchor: `ToolingList` (Danh mục khuôn MP + 9 cột), `TOOLING_DATA` (mock danh sách), `Location`/`LOC_DATA` (màn Vị trí 5 cột), `FORM_FIELDS` (8 field prototype), `function StatusBadge` (map 4 tình trạng → màu).
