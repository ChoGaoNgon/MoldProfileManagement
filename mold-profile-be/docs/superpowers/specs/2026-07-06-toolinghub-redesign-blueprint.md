# ToolingHub — Blueprint redesign toàn hệ thống (2026-07-06)

> **Trạng thái:** chốt qua brainstorm 2026-07-06. Đây là **spec tổng (blueprint)** cho đợt thay đổi yêu cầu toàn diện; mỗi slice sẽ có plan riêng khi đến lượt. Nguồn thiết kế: `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` (prototype React standalone, ~778KB — code app nằm ở dòng 183, xem mục "Đọc prototype").

## 1. Bối cảnh & quyết định chiến lược

Yêu cầu nghiệp vụ đổi hoàn toàn trọng tâm: từ "hồ sơ/tài liệu khuôn" sang **vận hành khuôn** (bảo dưỡng, sửa chữa, vị trí, thống kê NG) với 2 nhóm khuôn: **Khuôn MP** (mass production) và **Khuôn mới** (development).

Các quyết định đã chốt (KHÔNG hỏi lại):

| # | Quyết định |
|---|---|
| 1 | **Không tạo project mới.** Redesign ngay trên `main` của monorepo hiện tại. |
| 2 | Trước khi bắt đầu: **merge PR của issue #50** (prefactor RBAC — branch `feat/rbac-prefactor-50`, đã xong + test 124/124) vào main làm nền; tạo branch **`legacy/mold-profile-v1`** chốt trạng thái cũ để tham chiếu, không bao giờ commit thêm. |
| 3 | **FE giữ Vue 3 + Vite + Nuxt UI + TS** — prototype React chỉ là bản vẽ. Giữ nguyên auth SSO store, httpClient, router guard. |
| 4 | **BE giữ gần như toàn bộ**: Spring Boot multi-module, SSO/RBAC, `molds`, `documents`/`document_versions`, `mold_cad_files` + `files` + `FileStorageService`, `master_data`, `activity_log`. Backend các phần này SỐNG; chỉ **màn hình** của chúng bị gỡ khỏi UI, sắp xếp lại sau. |
| 5 | Dev stage, **chưa có dữ liệu thật** → được phép đổi schema mạnh tay (thêm cột/bảng trực tiếp, không cần lộ trình migrate dữ liệu). |
| 6 | Issues #51–#53 (màn UI cấu hình quyền) **đóng/gác backlog**. EPIC P2–P5 cũ (#20–#23) + backlog #24 rà lại: nghiệp vụ thử khuôn/bàn giao/shot không còn trong thiết kế → đóng kèm ghi chú. Tạo **EPIC mới "ToolingHub redesign"**. |
| 7 | v1 gồm **5 màn nhóm Khuôn MP** + **khung nhóm Khuôn mới** (2 tab placeholder). |
| 8 | `CONTEXT.md` + `docs/ROADMAP.md` viết lại theo nghiệp vụ mới (giữ phần auth/RBAC/hạ tầng còn đúng). |

## 2. Phạm vi màn hình v1 (theo prototype)

**Nhóm "Khuôn MP – Mass production tooling":**

| Màn | Route | Nội dung chính |
|---|---|---|
| Màn hình tổng (Dashboard) | `/dashboard` | Cột trái: 5 KPI (Tổng khuôn / Khuôn NG / Tỉ lệ NG / NG chạy được / NG không chạy được) + 2 bar chart: **Top 10 lỗi hay xảy ra** (theo danh mục lỗi) và **Top 10 khuôn hay lỗi**. Cột phải: KPI khuôn mới (Tổng / One-time / Delay) + list tiến độ — v1 hiển thị placeholder số liệu dev. |
| Danh sách | `/molds` | Bảng: Mã khuôn, Mã sản phẩm, Vật liệu, Số cavity, Runner, Vòng ring, Kích thước, Tình trạng (badge). Nút **Thêm mới** (modal) + **Xuất Excel** (FE xuất từ dữ liệu bảng, không cần endpoint). |
| Bảo dưỡng | `/maintenance` | List "khuôn đến hạn bảo dưỡng" (mã khuôn, mã SP, thời gian, số shot, quá hạn) + đếm. Chi tiết: **Hướng dẫn bảo dưỡng**, **Lưu ý đặc biệt**, **Check sheet** (hạng mục / nội dung / kết quả Đạt|Theo dõi) — làm xong lưu thành bản ghi. |
| Sửa chữa | `/repair` | List: mã khuôn, mã SP, nội dung lỗi, hình ảnh, nguyên nhân, phương án sửa, kế hoạch. Chi tiết + **Báo cáo sửa chữa**: ngày bắt đầu, ngày hoàn thành, trạng thái, **kết quả thử khuôn**. Upload ảnh lỗi. |
| Vị trí | `/location` | Bảng: mã khuôn, mã SP, vị trí hiện tại (Kho / Máy IM-xx / Xưởng sửa), trạng thái. |

**Nhóm "Khuôn mới – New tooling"** (highlight, bên phải header): `/dev/molds` (Danh sách) + `/dev/problems` (Vấn đề) — **placeholder "đang phát triển"**, chờ thiết kế chi tiết. Phân nhóm dữ liệu bằng `molds.stage` (`develop` vs `production`) — không entity mới.

**Điểm lệch đã chốt:** prototype coi "Mã sản phẩm" là 1 field của khuôn; BE giữ quan hệ 1–N (`mold_products`), FE hiển thị gộp (vd `SP-001, SP-002`).

## 3. Kiến trúc Frontend

**Layout:** bỏ sidebar — **header 2 nhóm tab** như prototype (trái: 5 tab Khuôn MP; phải: 2 tab Khuôn mới highlight vàng). Route thật qua vue-router, guard `requiresAuth` giữ nguyên.

**Gỡ khỏi main** (còn nguyên ở `legacy/mold-profile-v1`):
- Pages: `DocumentsPage`, `ActivityPage`, `PermissionsPage`, `MasterDataPage`, `MoldDetailPage`, `BatchPage`, `DesignReferencePage`.
- Features: `documents`, `master-data`, `mold-activity`, `mold-cad`, `mold-detail`.
- `widgets/app-sidebar` + `NAV_ITEMS` cũ trong `tokens.ts`.

**Giữ & sửa:**
- `features/auth`, `app/stores/auth.ts`, `shared/api/httpClient.ts` — nguyên vẹn.
- `features/mold-list`: viết lại cột theo thiết kế + Xuất Excel.
- `features/mold-form`: thành modal "Thêm khuôn mới" theo field mới.
- Shared components tái dùng: `DataTable`, `StatusBadge`, `KpiCard`, `TablePagination`, `ModalShell`, `GaugeBar`.

**Dựng mới:** `features/dashboard-ng`, `features/maintenance`, `features/repair`, `features/location` (+ 2 page placeholder nhóm dev). Mỗi feature theo khuôn FSD sẵn có: `api/` (axios module) + `model/` (TanStack Query composable) + `ui/`.

## 4. Backend: domain & data model (phác thảo — chốt field ở plan từng slice)

### 4.1 `molds` — giữ + mở rộng
Đã có: `code, name, customer, model, stage, total_shots, shots_after_maint, maint_shot_threshold, max_maint_days`, audit, del_flag. Thêm:
- `material` (vật liệu), `cavity` (int), `runner` (loại runner), `ring` (vòng ring), `size` (kích thước, text).
- `status` — enum mới `EMoldStatus`: `Hoạt động | Bảo dưỡng | Sửa chữa | Dừng` (trạng thái vận hành, KHÁC `stage` vòng đời dev/production).
- `location_id` — FK → `master_data` (category mới `moldLocation`: Kho, Máy IM-xx, Xưởng sửa).
- Regenerate entity `Mold` qua mybatis-generator (xóa `MoldMapper.xml` trước khi generate — rule sẵn).

Màn "Danh sách" và "Vị trí" là 2 view của cùng bảng `molds`.

### 4.2 Bảo dưỡng
- **List đến hạn = query tính toán** từ field sẵn có: `shots_after_maint ≥ maint_shot_threshold` hoặc số ngày từ lần bảo dưỡng cuối ≥ `max_maint_days` (cột "quá hạn" âm/dương).
- Bảng mới `maintenance_records` (mold_id, ngày thực hiện, người thực hiện, ghi chú, kết quả tổng) + `maintenance_check_results` (record_id, hạng mục, nội dung, kết quả Đạt|Theo dõi). Hoàn tất bảo dưỡng → reset `shots_after_maint`, cập nhật ngày bảo dưỡng cuối.
- Bảng `maintenance_references` (type `GUIDE|CHECK_ITEM|NOTE`, title, content, sort_order) — hướng dẫn/lưu ý/template check sheet dùng chung toàn nhà máy (như prototype).

### 4.3 Sửa chữa — bảng mới `repairs`
`mold_id`, `defect_category_id` (FK → `master_data` category mới **`defectType`** — nguồn dữ liệu "Top 10 lỗi" của dashboard: Kẹt SP, Bavia, Thiếu nhựa, Xước, Cong, Bọt khí, Vết flow, Khác…), `issue`, `cause`, `solution`, `plan`, `status` (enum: mở / đang sửa / hoàn thành), `can_run` (NG chạy được hay không), `start_date`, `end_date`, `trial_result` (kết quả thử khuôn), audit, del_flag. Ảnh lỗi: tái dùng `files` + bảng nối `repair_files(repair_id, file_id)` theo pattern `mold_cad_files`. Khi tạo/đóng repair → đồng bộ `molds.status` (Sửa chữa ↔ Hoạt động).

### 4.4 Dashboard NG
Không bảng riêng — API aggregate từ `repairs` + `molds`: đếm khuôn NG (có repair mở), tỉ lệ NG, phân theo `can_run`, top 10 theo defect category, top 10 khuôn theo số lần lỗi. KPI khuôn mới: đếm `molds.stage='develop'`; one-time/delay chờ field kế hoạch (ngoài scope v1).

### 4.5 Quyền & API
- Tái dùng permission codes đã seed: `mold.*` (danh sách/vị trí), `maintenance.view|record|config` (bảo dưỡng), `incident.view|create|fix` (sửa chữa), `dashboard.view`, `master.manage`. KHÔNG thêm code mới trong v1.
- Mọi endpoint mới theo **Feature CRUD pattern 10 mục** + seed `route_permissions` (servletPath, prod fail-fast) + seed test `data.sql`.
- `activity_log` tiếp tục ghi event cho khuôn/bảo dưỡng/sửa chữa (mở rộng `EActivityEntityType`); màn xem log gác lại.

## 5. Thứ tự triển khai (5 slice — mỗi slice 1 issue/branch/PR, plan riêng)

| # | Slice | Nội dung | Blocked by |
|---|---|---|---|
| 0 | Khung app mới + dọn dẹp | Merge #50 → main; tạo `legacy/mold-profile-v1`; FE layout header 2 nhóm tab + router mới + gỡ pages/features cũ + placeholder các màn; đóng #51–#53 + dọn EPIC cũ + EPIC mới; viết lại `CONTEXT.md`, `ROADMAP.md` | — |
| 1 | Danh sách + Vị trí | Migration mở rộng `molds` + regenerate entity + API + FE 2 màn + modal thêm mới + Xuất Excel | 0 |
| 2 | Sửa chữa | `repairs` + `repair_files` + master_data `defectType` + API + FE list/detail/báo cáo/ảnh | 1 |
| 3 | Bảo dưỡng | `maintenance_records`/`check_results`/`references` + query đến hạn + API + FE list/detail check sheet | 1 |
| 4 | Dashboard NG | API aggregate + FE KPI/charts + cột khuôn mới placeholder | 2, 3 |

## 6. Testing & error handling

- BE: integration test H2 mỗi endpoint (happy · 400 validation · 403 RBAC · 404 · 409), MockMvc `.servletPath()`; test batch context khi đụng bean business.
- FE: `vue-tsc --noEmit` 0 lỗi; vitest cho composable logic (tính đến hạn bảo dưỡng, tổng hợp NG dashboard).
- Error: `ServiceException(HttpStatus, msg)` + advice sẵn; FE `getApiErrorMessage` + `UAlert`.

## 7. Ngoài phạm vi v1

- Chi tiết nhóm "Khuôn mới" (dev-list, dev-problem, KPI one-time/delay) — chờ thiết kế.
- Màn hình cho documents / CAD / master data / activity log / cấu hình quyền (backend sống, UI sắp xếp sau).
- Nghiệp vụ thử khuôn riêng, bàn giao, nhập shot SX (CONTEXT cũ) — không còn trong thiết kế mới.
- Đa ngôn ngữ, mobile.

## Đọc prototype (cho agent sau)

File `mold-profile-fe/design/Quan Ly Khuon - Standalone.html`: code app thật nằm **dòng 183** (block `__bundler/template`, React không JSX, `e = React.createElement`); dòng 37–163 là loader, dòng 174–175 là manifest lib nén — bỏ qua. Truy xuất bằng grep các neo: `function App|Dashboard|ToolingList|Maintenance|Repair|Location|AddModal`, mock data `TOOLING_DATA|MAINT_DATA|REPAIR_DATA|LOC_DATA|GUIDE|CHECKLIST|FORM_FIELDS`.
