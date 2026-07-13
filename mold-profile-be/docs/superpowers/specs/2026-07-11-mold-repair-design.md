# Sửa chữa khuôn (repairs) — Design

**Ngày:** 2026-07-11 · **Issue:** #58 (slice 2 của EPIC ToolingHub #55) · **Blueprint:** `2026-07-06-toolinghub-redesign-blueprint.md` §2, §4.3, §4.5

## Mục tiêu

Nhân viên MOLD ghi nhận khuôn MP bị lỗi (phiếu sửa chữa: loại lỗi, nội dung, nguyên nhân, phương án, kế hoạch, ảnh lỗi, cờ NG chạy được), theo dõi qua 3 trạng thái, và đóng phiếu bằng **báo cáo sửa chữa** (ngày hoàn thành + kết quả thử khuôn). Trạng thái khuôn (`molds.status`) tự đồng bộ **Sửa chữa ↔ Hoạt động**.

Đây cũng là nguồn dữ liệu cho **Dashboard NG** (#60) — nằm ngoài phạm vi spec này.

## Quyết định nghiệp vụ (đã chốt với user)

| Câu hỏi | Chốt |
|---|---|
| Số bước trạng thái | **3**: `open` (Mở) → `in_progress` (Đang sửa) → `done` (Hoàn thành) |
| Nhiều phiếu mở/khuôn | **Không** — khuôn đang có phiếu chưa `done` thì tạo phiếu mới → 409 |
| Phạm vi khuôn | **Chỉ khuôn MP** (`molds.stage = 'production'`); khuôn NMD đã có "ghi nhận hiện trạng" trong tab Thử khuôn |
| Điểm vào UI | Màn `/repair` (danh sách phiếu + nút "Ghi nhận lỗi") **và** action "Ghi nhận lỗi" trên dòng khuôn MP |

## Data model

### `master_data` — seed category mới `defectType`

Bảng `master_data` đã có (`category_code`/`label`/`sort_order`/`active`). Seed 8 dòng category `defectType`, dùng làm danh mục lỗi (nguồn "Top 10 lỗi" của Dashboard NG):

`Kẹt SP` · `Bavia` · `Thiếu nhựa` · `Xước` · `Cong` · `Bọt khí` · `Vết flow` · `Khác`

Chỉ **seed + đọc** (read-only qua `GET /defect-types`) — không làm màn quản trị master data trong v1 (giống check sheet bảo dưỡng).

### Bảng `repairs`

| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | BIGINT PK identity | |
| `mold_id` | BIGINT NOT NULL FK→`molds` | |
| `defect_category_id` | BIGINT NOT NULL FK→`master_data` | phải thuộc category `defectType` (validate ở service) |
| `issue` | TEXT NOT NULL | nội dung lỗi |
| `cause` | TEXT | nguyên nhân |
| `solution` | TEXT | phương án sửa |
| `plan` | TEXT | kế hoạch |
| `status` | VARCHAR(20) NOT NULL DEFAULT `'open'` | `open` \| `in_progress` \| `done` |
| `can_run` | SMALLINT NOT NULL DEFAULT 1 | 1 = NG **chạy được**, 0 = **không chạy được** |
| `reported_date` | DATE NOT NULL | ngày ghi nhận lỗi (mặc định hôm nay) |
| `start_date` | DATE | set khi "Bắt đầu sửa" |
| `end_date` | DATE | set khi "Hoàn tất" |
| `trial_result` | TEXT | kết quả thử khuôn sau sửa |
| audit + `del_flag` | | chuẩn dự án |

Index: `repairs_mold_idx (mold_id) WHERE del_flag = 0` · `repairs_status_idx (status) WHERE del_flag = 0`.

> Ràng buộc "1 phiếu chưa `done`/khuôn" **enforce ở service** (đếm rồi ném 409), không dùng partial unique index — H2 (test) không hỗ trợ `CREATE UNIQUE INDEX ... WHERE`.

### Bảng `repair_files`

Copy nguyên pattern `mold_handover_files`: `id` · `repair_id BIGINT NOT NULL FK→repairs` · `file_id BIGINT NOT NULL FK→files` · audit · `del_flag`. Index `(repair_id) WHERE del_flag = 0`.

Ảnh/tài liệu validate bằng constants dùng chung `framework/constants/TrialFile` (≤25MB, ext `jpg|jpeg|png|webp|gif|pdf|doc|docx|xls|xlsx`; `IMAGE_EXT` quyết định cờ `isImage` khi trả về). Storage path: `repair/{moldId}/{uuid}.{ext}`.

### Enum mới

- `framework/enums/ERepairStatus`: `OPEN("open","Mở")`, `IN_PROGRESS("in_progress","Đang sửa")`, `DONE("done","Hoàn thành")` + `isValid`/`fromCode`.
- `framework/enums/EActivityEntityType`: thêm `MOLD_REPAIR`.
- `MoldActivityEvent`: thêm factory `forRepair(action, repairId, moldId, code, summary, detailJson)`.

## API

Context path `/api/v1`; `path_pattern` seed vào `route_permissions` theo **servletPath** (không có `/api/v1`). Quyền tái dùng `incident.*` đã seed sẵn (không thêm permission code mới).

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/defect-types` | `incident.view` | `[{id,label}]` — category `defectType`, `active=1`, sort theo `sort_order` |
| GET | `/repairs` | `incident.view` | Danh sách phiếu, paging. Query: `status` (open\|in_progress\|done), `keyword` (mã/tên khuôn), `page`, `size` |
| GET | `/repairs/{id}` | `incident.view` | Chi tiết phiếu + danh sách ảnh |
| GET | `/repairs/{id}/files/{fileId}` | `incident.view` | Serve file **inline** (verify file thuộc đúng phiếu — chống IDOR) |
| POST | `/molds/{id}/repairs` | `incident.create` | **multipart** — tạo phiếu + upload ảnh lỗi |
| PUT | `/repairs/{id}` | `incident.create` | Sửa nội dung phiếu (JSON) — chỉ khi `status ≠ done` |
| POST | `/repairs/{id}/start` | `incident.fix` | `open` → `in_progress`, set `start_date` |
| POST | `/repairs/{id}/complete` | `incident.fix` | → `done`, set `end_date` + `trial_result` |

### `POST /molds/{id}/repairs` (multipart, `@ModelAttribute`)

Field: `defectCategoryId` (bắt buộc), `issue` (bắt buộc), `cause`, `solution`, `plan`, `canRun` (bắt buộc, boolean), `reportedDate` (`yyyy-MM-dd`, mặc định hôm nay nếu trống), `files[]` (0..n).

Luồng (`@Transactional`):
1. Khuôn tồn tại? → 404.
2. `molds.stage = 'production'`? → nếu không: **409** "Chỉ khuôn đang sản xuất mới ghi nhận sửa chữa".
3. Khuôn đã có phiếu `status ≠ done`? → **409** "Khuôn đang có phiếu sửa chữa chưa hoàn thành".
4. `defectCategoryId` tồn tại và thuộc category `defectType`? → nếu không: **400**.
5. **Validate toàn bộ file trước** (ext + size) → 400 / 413, rồi mới store (tránh file mồ côi khi rollback).
6. Insert `repairs` (`status='open'`), store file + insert `repair_files`.
7. `molds.status = 'repair'`.
8. `activity_log`: action `CREATE`, entityType `MOLD_REPAIR`, summary `"Ghi nhận lỗi khuôn {code}: {labelLoạiLỗi}"`, detail JSON `{defectType, canRun, fileCount}`.

Response: `{ repairId, moldId, status, moldStatus }`.

### `POST /repairs/{id}/start`

Body JSON: `startDate` (`yyyy-MM-dd`, optional — mặc định hôm nay).
- Phiếu tồn tại → 404. `status ≠ open` → **409** "Phiếu không ở trạng thái Mở".
- Set `status='in_progress'`, `start_date`.
- `activity_log`: `UPDATE` / `"Bắt đầu sửa chữa khuôn {code}"`.

### `POST /repairs/{id}/complete`

Body JSON: `endDate` (`yyyy-MM-dd`, optional — mặc định hôm nay), `trialResult` (bắt buộc, ≤2000 ký tự).
- Phiếu tồn tại → 404. `status = done` → **409** "Phiếu đã hoàn thành".
- Set `status='done'`, `end_date`, `trial_result`; `molds.status = 'active'`.
- `activity_log`: `UPDATE` / `"Hoàn tất sửa chữa khuôn {code}"`, detail JSON `{endDate, trialResult}`.

> Cho phép `complete` thẳng từ `open` (không bắt buộc qua `in_progress`) — thực tế có ca sửa xong mới nhập. Khi đó `start_date` giữ NULL.

### `PUT /repairs/{id}`

Body JSON: `defectCategoryId`, `issue`, `cause`, `solution`, `plan`, `canRun`. `status = done` → **409**. Không đổi file (xem "Ngoài phạm vi"). `activity_log`: `UPDATE` / `"Cập nhật phiếu sửa chữa khuôn {code}"`.

### `GET /repairs` — item trả về

`{ repairId, moldId, moldCode, moldName, defectCategoryId, defectCategoryLabel, issue, canRun, status, reportedDate, startDate, endDate, fileCount }` (JOIN `molds` + `master_data`, đếm ảnh). Sort: `status` (chưa done trước) rồi `reported_date DESC`.

### `GET /repairs/{id}` — chi tiết

Như item trên + `cause`, `solution`, `plan`, `trialResult`, `files: [{fileId, name, contentType, isImage}]`.

## Frontend

```
entities/repair/model/repair.ts        # types khớp response BE
entities/repair/model/repairStatus.ts  # label + badge: Mở=danger · Đang sửa=warning · Hoàn thành=success
entities/masterData/model/masterData.ts# { id, label }

features/repair/
  api/repairApi.ts                     # list/detail/create(FormData)/update/start/complete/defectTypes/fileUrl
  model/useRepairs.ts                  # useQuery ['repairs', filters]
  model/useRepair.ts                   # useQuery ['repair', id] + mutations (invalidate ['repairs'], ['molds'], ['mold-activities', moldId])
  model/useDefectTypes.ts              # useQuery ['defect-types'] (staleTime dài — master data)
  ui/RepairListPage.vue                # bảng phiếu + filter trạng thái + ô tìm kiếm + nút "Ghi nhận lỗi"
  ui/RepairFormModal.vue               # tạo/sửa phiếu (chọn khuôn MP, loại lỗi, các ô text, cờ chạy được, upload nhiều ảnh)
  ui/RepairDetailModal.vue             # chi tiết + gallery ảnh + nút "Bắt đầu sửa" / "Hoàn tất"
  ui/RepairReportForm.vue              # form báo cáo (ngày hoàn thành + kết quả thử khuôn) nằm trong DetailModal
```

- Route `/repair` (đang là `PlaceholderPage`) → `RepairListPage`.
- `MoldListTable`: thêm action **"Ghi nhận lỗi"** trên dòng khuôn, chỉ hiện khi `stage === 'production'` (cạnh nút "Ghi nhận shot") → mở `RepairFormModal` với khuôn đã chọn sẵn.
- `RepairFormModal` khi mở từ màn `/repair`: dropdown chọn khuôn dùng `GET /molds?stage=production` (API danh sách khuôn đã có).
- Trạng thái hiển thị theo quy tắc UI dự án: **màu + icon + nhãn** (không chỉ dựa vào màu); số liệu dùng `tabular-nums`; icon lấy từ `AppIcon` (Material Symbols).
- `MoldHistoryTimeline` render event `MOLD_REPAIR` (icon + summary) như đã làm với shot/bảo dưỡng.

## Test

**BE** (`RepairControllerTest`, integration, H2 + `data.sql`):
- Tạo phiếu 201 + `molds.status` = `repair` (đọc lại DB).
- 409 khi `stage ≠ production`; 409 khi khuôn đã có phiếu chưa `done`; 400 khi `defectCategoryId` sai category; 404 khi khuôn không tồn tại.
- Upload ảnh: file OK → `repair_files` có dòng; ext lạ → 400; >25MB → 413.
- `start` 200 → `in_progress` + `start_date`; `start` lần 2 → 409.
- `complete` 200 → `done` + `end_date` + `trial_result` + `molds.status` = `active`; `complete` lần 2 → 409; thiếu `trialResult` → 400.
- `PUT` khi `done` → 409.
- `GET /repairs` lọc theo `status`; `GET /repairs/{id}` trả đủ file.
- Serve file: file không thuộc phiếu → 404.
- 403 với token thiếu quyền `incident.*`.

**FE**: unit test (Vitest) cho `repairStatus`, `RepairListPage` (render + filter), `RepairFormModal` (validate bắt buộc + build FormData), `RepairDetailModal` (nút theo trạng thái). `npm run typecheck` + `npm run test`.

## Ngoài phạm vi (v1)

- Xoá phiếu sửa chữa (soft delete).
- Thêm/xoá ảnh **sau khi** tạo phiếu (ảnh chỉ upload lúc tạo).
- Màn quản trị master data `defectType` (chỉ seed + đọc).
- **Dashboard NG** (#60) — KPI + top 10 lỗi/khuôn, aggregate từ `repairs`.
- Nhiều phiếu mở song song trên cùng khuôn.

## Tài liệu cần cập nhật trước khi mở PR

- `mold-profile-be/docs/DATABASE.md` — bảng `repairs`, `repair_files`, category `defectType`, route seed mới.
- `mold-profile-be/CLAUDE.md` — domain "Sửa chữa khuôn" + quyền `incident.*`.
- `mold-profile-fe/CLAUDE.md` — feature `repair` + entities mới.
- `docs/ROADMAP.md` — đóng slice 2 (#58).
