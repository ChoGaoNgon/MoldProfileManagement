# CONTEXT — ToolingHub (Quản lý vận hành khuôn HTMP)

> Thay thế CONTEXT cũ ("Webapp Quản lý Hồ sơ Khuôn") kể từ 2026-07-06. Bản cũ (nghiệp vụ thử khuôn/bàn giao/nhập shot SX) được chốt tại branch `legacy/mold-profile-v1`, KHÔNG còn commit thêm. Nguồn thiết kế: `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md` (blueprint).
>
> **Theo dõi tiến độ:** EPIC GitHub #55 "ToolingHub redesign", chia 5 slice #56 (khung app) → #57 (danh sách+vị trí) → #58 (sửa chữa) → #59 (bảo dưỡng) → #60 (dashboard NG). Lộ trình chi tiết: [`docs/ROADMAP.md`](docs/ROADMAP.md).

## 1. Tổng quan sản phẩm

**Tên dự án:** ToolingHub — Quản lý vận hành khuôn, công ty **HTMP**.

Yêu cầu nghiệp vụ đã đổi hoàn toàn trọng tâm: từ "hồ sơ/tài liệu khuôn" (nhận khuôn → thử khuôn → bàn giao → sản xuất) sang **vận hành khuôn hàng ngày** — bảo dưỡng định kỳ, sửa chữa khi lỗi (NG), theo dõi vị trí, thống kê NG. Có 2 nhóm khuôn:

- **Khuôn MP (Mass Production)** — khuôn đang chạy sản xuất, trọng tâm v1: 5 màn hình đầy đủ.
- **Khuôn mới (Development)** — khuôn đang phát triển, v1 chỉ có khung/placeholder, chờ thiết kế chi tiết ở slice sau.

Phân nhóm 2 loại khuôn dùng chung 1 bảng `molds`, phân biệt bằng cột `stage` (`develop` = khuôn mới, `production` = khuôn MP) — **không tạo entity riêng**.

Quyết định nền đã chốt (không hỏi lại):
- Redesign ngay trên `main` của monorepo hiện tại, không tạo project mới.
- FE giữ nguyên Vue 3 + Vite + Nuxt UI + TypeScript; giữ nguyên auth SSO store, `httpClient`, router guard. Prototype React (`mold-profile-fe/design/Quan Ly Khuon - Standalone.html`) chỉ là bản vẽ tham khảo, không phải code chạy thật.
- Backend giữ gần như toàn bộ hạ tầng hiện có (Spring Boot multi-module, SSO/RBAC, `molds`, `documents`, `mold_cad_files`, `master_data`, `activity_log`) — chỉ **màn hình** của các domain "sống nhưng chưa có UI" bị gỡ khỏi FE, sắp xếp lại sau (xem §8).
- Đang giai đoạn dev, chưa có dữ liệu thật → được phép đổi schema mạnh tay khi cần (thêm cột/bảng trực tiếp, không cần lộ trình migrate dữ liệu).

## 2. Màn hình & nghiệp vụ

**Nhóm "Khuôn MP – Mass production tooling"** (v1 đầy đủ 5 màn):

| Màn | Route | Nội dung chính |
|---|---|---|
| Màn hình tổng (Dashboard) | `/` | Cột trái: 5 KPI (Tổng khuôn / Khuôn NG / Tỉ lệ NG / NG chạy được / NG không chạy được) + 2 bar chart: **Top 10 lỗi hay xảy ra** (theo danh mục lỗi) và **Top 10 khuôn hay lỗi**. Cột phải: KPI khuôn mới (Tổng / One-time / Delay) + list tiến độ — v1 hiển thị placeholder số liệu dev. |
| Danh sách | `/molds` | Bảng: Mã khuôn, Mã sản phẩm, Vật liệu, Số cavity, Runner, Vòng ring, Kích thước, Tình trạng (badge). Nút **Thêm mới** (modal) + **Xuất Excel** (FE xuất trực tiếp từ dữ liệu bảng, không cần endpoint riêng). |
| Bảo dưỡng | `/maintenance` | List "khuôn đến hạn bảo dưỡng" (mã khuôn, mã SP, thời gian, số shot, quá hạn) + đếm. Chi tiết: **Hướng dẫn bảo dưỡng**, **Lưu ý đặc biệt**, **Check sheet** (hạng mục / nội dung / kết quả Đạt|Theo dõi) — làm xong lưu thành bản ghi. |
| Sửa chữa | `/repair` | List: mã khuôn, mã SP, nội dung lỗi, hình ảnh, nguyên nhân, phương án sửa, kế hoạch. Chi tiết + **Báo cáo sửa chữa**: ngày bắt đầu, ngày hoàn thành, trạng thái, **kết quả thử khuôn**. Upload ảnh lỗi. |
| Vị trí | `/location` | Bảng: mã khuôn, mã SP, vị trí hiện tại (Kho / Máy IM-xx / Xưởng sửa), trạng thái. |

**Nhóm "Khuôn mới – New tooling"** (highlight màu vàng bên phải header): `/dev/molds` (Danh sách) + `/dev/problems` (Vấn đề) — **v1 chỉ có placeholder "đang phát triển"**, chờ thiết kế chi tiết (xem §9).

**Điểm lệch đã chốt so với prototype:** prototype coi "Mã sản phẩm" là 1 field text của khuôn; backend giữ nguyên quan hệ 1–N (bảng `mold_products`), FE hiển thị gộp thành chuỗi (vd `SP-001, SP-002`).

**Layout FE:** không có sidebar — header chia **2 nhóm tab** (trái: 5 tab Khuôn MP; phải: 2 tab Khuôn mới, highlight màu vàng). Route thật qua vue-router (7 route + `access-denied`), guard `requiresAuth` giữ nguyên như hệ cũ.

## 3. Vòng đời & trạng thái khuôn

Mold có **2 trục trạng thái độc lập**, không nhầm lẫn:

- **`stage`** (vòng đời phát triển) — `develop` (khuôn mới, NMD) vs `production` (khuôn MP, đang chạy SX). Dùng để phân nhóm 2 tab header.
- **`status`** (trạng thái vận hành, enum mới `EMoldStatus`) — 4 giá trị:

  | Status | Ý nghĩa |
  |---|---|
  | Hoạt động | Khuôn đang chạy sản xuất bình thường |
  | Bảo dưỡng | Đang trong quá trình bảo dưỡng định kỳ |
  | Sửa chữa | Đang có phiếu sửa chữa mở (NG) |
  | Dừng | Không sử dụng |

  Đổi tự động theo nghiệp vụ: mở phiếu sửa chữa → `status = Sửa chữa`; đóng phiếu → `status = Hoạt động` (xem §5).

**Vị trí khuôn** (`location_id`, FK → `master_data` category mới `moldLocation`): **Kho / Máy IM-xx / Xưởng sửa**. Màn "Danh sách" và "Vị trí" là 2 view khác nhau trên cùng bảng `molds` (không phải 2 bảng riêng).

Field khuôn v1 (kế thừa `molds` hiện có + mở rộng theo blueprint §4.1):
- Đã có: `code, name, customer, model, stage, total_shots, shots_after_maint, maint_shot_threshold, max_maint_days`, audit, `del_flag`.
- Thêm mới: `material` (vật liệu), `cavity` (int, số lòng khuôn), `runner` (loại runner), `ring` (vòng ring), `size` (kích thước, text), `status` (`EMoldStatus`), `location_id`.
- Khi đổi field trên entity `Mold`: regenerate qua mybatis-generator, **xóa `MoldMapper.xml` trước khi generate** (rule sẵn — tránh generator append trùng `BaseResultMap`).

## 4. Nghiệp vụ bảo dưỡng

- **List "đến hạn bảo dưỡng" là query tính toán**, không lưu cờ riêng — điều kiện đến hạn có **2 vế** (thoả 1 trong 2 là coi như đến hạn):
  - Số shot: `shots_after_maint ≥ maint_shot_threshold`.
  - Thời gian: số ngày kể từ lần bảo dưỡng cuối ≥ `max_maint_days`.
  - Cột "quá hạn" hiển thị chênh lệch âm/dương so với ngưỡng.
- **Bảng mới `maintenance_records`** (mold_id, ngày thực hiện, người thực hiện, ghi chú, kết quả tổng) + **`maintenance_check_results`** (record_id, hạng mục, nội dung, kết quả Đạt|Theo dõi) — 1 record cha có nhiều dòng check sheet con.
  - Hoàn tất bảo dưỡng → reset `shots_after_maint = 0`, cập nhật ngày bảo dưỡng cuối trên `molds`.
- **Bảng `maintenance_references`** (type `GUIDE|CHECK_ITEM|NOTE`, title, content, sort_order) — nội dung **dùng chung toàn nhà máy** (không theo từng khuôn): Hướng dẫn bảo dưỡng, Lưu ý đặc biệt, template Check sheet — giống nội dung tĩnh trong prototype.

## 5. Nghiệp vụ sửa chữa

**Bảng mới `repairs`** — mỗi dòng là 1 phiếu sửa chữa gắn với 1 khuôn:

| Field | Mô tả |
|---|---|
| `mold_id` | FK khuôn |
| `defect_category_id` | FK → `master_data` category mới **`defectType`** (Kẹt SP, Bavia, Thiếu nhựa, Xước, Cong, Bọt khí, Vết flow, Khác…) — cũng là nguồn dữ liệu "Top 10 lỗi" của Dashboard NG |
| `issue`, `cause`, `solution`, `plan` | Nội dung lỗi, nguyên nhân, phương án sửa, kế hoạch |
| `status` | Enum: mở / đang sửa / hoàn thành |
| `can_run` | NG có chạy được (dùng tiếp) hay không |
| `start_date`, `end_date` | Ngày bắt đầu / hoàn thành báo cáo sửa chữa |
| `trial_result` | Kết quả thử khuôn sau sửa |
| audit, `del_flag` | Chuẩn chung |

Ảnh lỗi: tái dùng hạ tầng `files` sẵn có + bảng nối mới `repair_files(repair_id, file_id)`, theo đúng pattern đã dùng cho `mold_cad_files`.

**Đồng bộ trạng thái:** tạo phiếu sửa chữa (mở) → `molds.status = Sửa chữa`; đóng phiếu (hoàn thành) → `molds.status = Hoạt động`.

## 6. Dashboard NG

**Không có bảng riêng** — API tổng hợp (aggregate) trực tiếp từ `repairs` + `molds`:

- 5 KPI: Tổng khuôn / Khuôn NG (đếm khuôn đang có phiếu sửa chữa mở) / Tỉ lệ NG / NG chạy được / NG không chạy được (theo `can_run`).
- 2 bar chart top-10: **Top 10 lỗi hay xảy ra** (group theo `defect_category_id`) và **Top 10 khuôn hay lỗi** (group theo `mold_id`, đếm số phiếu sửa chữa).
- Cột khuôn mới: đếm `molds.stage = 'develop'`. KPI One-time/Delay chờ field kế hoạch riêng — **ngoài phạm vi v1** (xem §9).

## 7. Xác thực & phân quyền

Giữ nguyên toàn bộ hạ tầng auth/RBAC từ hệ cũ, không đổi trong đợt redesign này:

- **Không có màn đăng nhập riêng.** Danh tính đến từ **portal SSO khác cùng domain**: portal xác thực, đặt cookie `access_token` (JWT chứa `sub`=mã NV, `uid`, `role`) rồi redirect sang ToolingHub. Backend đọc cookie qua `GET /auth/session` (`SsoBootstrapController`), **chỉ decode JWT (không verify chữ ký)** — rào chắn thật là HR-check + quyền `MOLD_PROFILE` phía server, rồi backend tự cấp JWT admin riêng để bảo vệ API. Role `SUPERADMIN` (decode được từ cookie) có full quyền. Fail-closed: service quyền lỗi/timeout → không cấp quyền. Chi tiết: `mold-profile-fe/docs/LUONG_XAC_THUC.md`.
- **RBAC hiệu lực (effective authorities)** = `(role ∪ grant) − deny` — permission trực tiếp gán cho user (`grant`) hợp với permission theo role, rồi trừ đi permission bị deny riêng. Cache qua Spring Cache (Caffeine, `CacheNames.EFFECTIVE_AUTHORITIES`), TTL ngắn + evict chủ động khi cần tức thì.
- **Method security bật thật**: `@PreAuthorize("hasAuthority('permission.code')")`, `DynamicAuthorizationFilter` nạp effective permission codes vào `Authentication` sau khi route qua kiểm tra `route_permissions` (whitelist theo `servletPath`, fail-fast ở prod nếu route mới chưa seed).
- **Permission codes** (map nghiệp vụ mới → code tái dùng, KHÔNG thêm code mới trong v1): `mold.*` (danh sách/vị trí khuôn), `maintenance.view|record|config` (bảo dưỡng), `incident.view|create|fix` (**dùng cho nghiệp vụ sửa chữa** — tên code giữ nguyên lịch sử "incident"), `dashboard.view`, `master.manage`, `permission.manage`.

## 8. Nền tảng còn sống chưa có UI

Backend giữ nguyên, **chỉ màn hình FE bị gỡ** khỏi `main` (code cũ vẫn còn ở branch `legacy/mold-profile-v1`), sắp xếp lại UI sau khi có nhu cầu:

- **`documents` / `document_versions`** — thư viện tài liệu + versioning.
- **`mold_cad_files` + `files` + `FileStorageService`** — upload/lưu file CAD 3D.
- **`master_data`** — danh mục generic theo `category_code` (đã có `documentCategory`; sẽ thêm `moldLocation`, `defectType` cho v1 mới).
- **`activity_log`** — nhật ký hoạt động event-driven (ghi log CRUD khuôn/sản phẩm), tiếp tục ghi nhận khi thêm nghiệp vụ mới; màn xem log gác lại.

## 9. Ngoài phạm vi

- Chi tiết nhóm "Khuôn mới" (dev-list, dev-problem, KPI one-time/delay) — chờ thiết kế riêng.
- Màn hình cho documents / CAD / master data / activity log / cấu hình quyền — backend sống, UI sắp xếp sau (§8).
- Nghiệp vụ thử khuôn riêng, bàn giao, nhập shot sản xuất (thuộc CONTEXT cũ) — **không còn trong thiết kế mới**, chỉ còn tham chiếu ở branch `legacy/mold-profile-v1`.
- Đa ngôn ngữ, mobile.
