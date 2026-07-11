# ROADMAP — ToolingHub (Quản lý vận hành khuôn HTMP)

> **Mục đích:** tài liệu tổng nối các spec/plan rời rạc thành một lộ trình có thứ tự — trả lời "làm xong cái này thì mở khóa cái gì, cái nào chặn cái nào, còn thiếu plan ở đâu".
>
> **Trạng thái:** sống — cập nhật khi đóng/mở slice hoặc đổi ưu tiên. Cập nhật gần nhất: 2026-07-06 (redesign ToolingHub, thay toàn bộ nội dung ROADMAP cũ theo P0–P6+).

---

## 1. Bối cảnh

Sản phẩm redesign hoàn toàn theo blueprint `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md`: đổi trọng tâm từ "hồ sơ/tài liệu khuôn" sang **vận hành khuôn** (bảo dưỡng, sửa chữa, vị trí, thống kê NG). Roadmap cũ (P0–P6, nghiệp vụ thử khuôn/bàn giao/nhập shot) đã đóng — xem §4 "Đã đóng". Toàn bộ tiến độ mới theo dõi qua **EPIC #55 "ToolingHub redesign"**, chia **5 slice**, mỗi slice = 1 issue/branch/PR riêng theo quy ước tracer-bullet trong [CLAUDE.md](../CLAUDE.md).

---

## 2. Sơ đồ phụ thuộc

```
Slice 0 — Khung app (#56)
        │
        ▼
Slice 1 — Danh sách + Vị trí (#57)
        │
        ├──────────────┐
        ▼              ▼
Slice 2 — Sửa chữa   Slice 3 — Bảo dưỡng
     (#58)                 (#59)
        │              │
        └──────┬───────┘
               ▼
     Slice 4 — Dashboard NG (#60)
```

---

## 3. Bảng giai đoạn (slice)

| Slice | Issue | Nội dung | Blocked by | Trạng thái |
|---|---|---|---|---|
| 0 | [#56](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/56) | Khung app mới: merge #50 → main, tạo `legacy/mold-profile-v1`, FE layout header 2 nhóm tab + router 7 route placeholder + gỡ pages/features cũ, viết lại `CONTEXT.md`/`ROADMAP.md` | — | 🟡 Đang làm (branch `feat/toolinghub-shell-56`) |
| 1 | [#57](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/57) | Danh sách + Vị trí: migration mở rộng `molds` (`material/cavity/runner/ring/size/status/location_id`) + regenerate entity + API + FE 2 màn + modal thêm mới + Xuất Excel | 0 | 🟡 Đang làm (branch `feat/toolinghub-slice1-57`, 10/10 task xong — chờ mở PR) |
| 2 | [#58](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/58) | Sửa chữa: bảng `repairs` + `repair_files` + master_data `defectType` + API + FE list/detail/báo cáo/ảnh + đồng bộ `molds.status` | 1 | ✅ Xong (branch `feat/mold-repair-58`) |
| 3 | [#59](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/59) | Bảo dưỡng: bảng `maintenance_records`/`maintenance_check_results`/`maintenance_references` + query đến hạn (2 vế) + API + FE list/detail check sheet | 1 | ✅ Xong (branch `feat/mold-maintenance`) |
| 4 | [#60](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/60) | Dashboard NG: API aggregate (5 KPI + 2 top-10) từ `repairs`+`molds` + FE KPI/charts + cột khuôn mới placeholder | 2, 3 | ⬜ |

> Slice 0 đang triển khai theo plan [`2026-07-06-toolinghub-shell.md`](../mold-profile-be/docs/superpowers/plans/2026-07-06-toolinghub-shell.md) — Task 1–3 (router/header/gỡ feature cũ) đã xong, Task 4 (docs — file này) đang chạy.
>
> Slice 1 triển khai theo plan [`2026-07-06-toolinghub-slice1-molds-list-location.md`](../mold-profile-be/docs/superpowers/plans/2026-07-06-toolinghub-slice1-molds-list-location.md) — Task 1–10 (BE: `runner_type`+`EMoldStatus`+list `productCodes` gộp+create/update+xuất Excel POI; FE: `MoldListPage`/`LocationPage`/form field mới/lịch sử khuôn) đã xong; đang cập nhật tài liệu (bước cuối trước khi mở PR).
>
> **Dashboard v1** (branch `feat/dashboard-summary`, ngoài chu kỳ slice đánh số) đã làm trước phần đếm khuôn: BE `GET /molds/summary` (quyền `mold.view`, `{total, byStage, byStatus}` qua 2 query `GROUP BY`) + FE route `dashboard` (`/`) có `DashboardPage` thật (2 khối Khuôn MP/Khuôn mới, hiển thị Tổng khuôn MP/khuôn mới từ `byStage`). Khối "Khuôn mới" sau đó được bổ sung **data thật đầy đủ** qua feature "Kế hoạch mốc thử khuôn" (xem callout ngay dưới). **Dashboard NG đầy đủ** (khối "Khuôn MP": 5 KPI + 2 top-10 NG từ `repairs`+`molds`, slice 4 #60) **vẫn ⬜** — #58 và #59 (nguồn dữ liệu) nay đã Xong, #60 sẵn sàng bắt đầu — các ô NG/lỗi trên `DashboardPage` (khối "Khuôn MP") hiện để "Chưa có dữ liệu".
>
> **Kế hoạch mốc thử khuôn** (branch `feat/trial-milestone-s1`…`s4`, ngoài chu kỳ slice đánh số EPIC #55) — feature 4 slice, **XONG cả 4**: S1 bảng `mold_milestones` cấu hình mốc per-khuôn (T0/T1/T2/LPP/EVT…, thay 2 cột `plan_inspect_date`/`plan_mp_date` đã DROP) + API `GET/PUT /molds/{id}/milestones` + FE `MilestonePlanEditor`; S2 link `mold_trials.milestone_id` — ghi nhận thử khuôn set luôn `actual_date`/`trial_id` của mốc tương ứng, FE dropdown "Ứng với mốc"; S3 FE `MilestoneTimeline` — timeline ngang các mốc trong tab Thử khuôn, tô đỏ mốc `late`; S4 **Dashboard KPI Khuôn mới có data thật (delay theo mốc)** — BE `GET /molds/new-mold-kpi` trả `{total, onTime, delayed, topNgTrials}` (`delayed` = đếm khuôn mới có ≥1 mốc đỏ trong `mold_milestones`, KHÔNG dùng `plan_mp_date` cũ) + filter `delayed` cho `GET /molds`; FE `DashboardPage` khối "Khuôn mới" đổ đủ 4 ô KPI + `MoldListPage` thêm toggle "Chỉ hiện bị chậm". Chi tiết: [`mold-profile-be/CLAUDE.md`](../mold-profile-be/CLAUDE.md) · [`mold-profile-fe/CLAUDE.md`](../mold-profile-fe/CLAUDE.md).
>
> **Bàn giao khuôn mới → MP** (branch `feat/mold-handover`, ngoài chu kỳ slice đánh số EPIC #55) — **XONG**: bảng `mold_handovers`/`mold_handover_files` (tái dùng `files`) ghi hồ sơ bàn giao khuôn NMD (`stage='develop'`) sang sản xuất qua `POST/GET /molds/{id}/handover` (`mold.edit`/`mold.view`) — validate khuôn đang chờ bàn giao (409 nếu khác), upload đồng bộ hồ sơ đính kèm, rồi **đặt `molds.stage='production'`** (khuôn chuyển hẳn sang nhóm Khuôn MP) + ghi nhật ký hoạt động. FE: nút "Bàn giao" trong tab Thử khuôn (NMD) của modal Sửa khuôn (`features/mold-handover`). Đây là **tiền đề nghiệp vụ cho slice 2 — Sửa chữa (#58)**: khuôn phải ở `stage='production'` (qua bàn giao) mới thuộc nhóm Khuôn MP mà #58 thao tác. Chi tiết: [`mold-profile-be/CLAUDE.md`](../mold-profile-be/CLAUDE.md) · [`mold-profile-fe/CLAUDE.md`](../mold-profile-fe/CLAUDE.md).
>
> **Slice 3 — Bảo dưỡng (#59)** (branch `feat/mold-maintenance`) — **XONG**: 3 bảng `maintenance_records`/`maintenance_check_results`/`maintenance_references` (migration `20260711100000`, `maintenance_references` seed sẵn read-only) cho luồng bảo dưỡng khuôn MP 2 bước **Bắt đầu → Hoàn tất**. "Đến hạn" (`GET /molds/maintenance/due`) tính **ở tầng Java** (`shots_after_maint ≥ maint_shot_threshold` HOẶC quá `max_maint_days` kể từ `last_maint_date`/`created_at`), KHÔNG date-diff SQL — tránh lệch H2/Postgres. `POST /molds/{id}/maintenance/start` tạo record `in_progress` + `molds.status='maintenance'` (409 nếu đang bảo dưỡng); `POST /maintenance-records/{id}/complete` lưu check sheet + tự tính `overall_result` (Đạt/Theo dõi) + **reset chu kỳ khuôn** (`shots_after_maint=0`, `last_maint_date`, `shots_at_last_maint`, `status='active'`) cùng transaction + ghi nhật ký hoạt động. FE: route `maintenance` có `MaintenanceListPage` (list khuôn đến hạn) + `MaintenanceDetailModal` (Hướng dẫn/Lưu ý + check sheet). Chi tiết: [`mold-profile-be/CLAUDE.md`](../mold-profile-be/CLAUDE.md) · [`mold-profile-fe/CLAUDE.md`](../mold-profile-fe/CLAUDE.md).
>
> **Slice 2 — Sửa chữa (#58)** (branch `feat/mold-repair-58`) — **XONG**: bảng `repairs`/`repair_files` (migration `20260711160000`, tái dùng `files`) + seed `master_data` category `defectType` (8 nhãn) cho phiếu ghi nhận lỗi (NG) khuôn MP, luồng **3 trạng thái** `open`→`in_progress`→`done` (cho phép hoàn tất thẳng từ `open`). `POST /molds/{id}/repairs` (409 nếu khuôn không ở `stage='production'` hoặc đã có phiếu chưa `done`) tạo phiếu + set `molds.status='repair'`; `POST /repairs/{id}/complete` đóng phiếu + trả `molds.status='active'`. API còn `GET /defect-types`, `GET /repairs` (phân trang/filter), `GET /repairs/{id}`, `GET /repairs/{id}/files/{fileId}` (inline, chống IDOR), `PUT /repairs/{id}`, `POST /repairs/{id}/start` — quyền `incident.view/create/fix` (seed sẵn từ SSO refactor, migration này gán route + role ADMIN). FE: route `repair` có `RepairListPage` (list + filter) + `RepairFormModal` (dùng chung tạo/sửa) + `RepairDetailModal` (chi tiết + gallery ảnh + Bắt đầu/Hoàn tất); nút "Ghi nhận lỗi" trên bảng danh sách khuôn MP (`mold-list`), gate theo `stage='production'`; `MoldHistoryTimeline` render riêng event `MOLD_REPAIR`. Chi tiết: [`mold-profile-be/CLAUDE.md`](../mold-profile-be/CLAUDE.md) · [`mold-profile-fe/CLAUDE.md`](../mold-profile-fe/CLAUDE.md).

---

## 4. Backlog & Đã đóng

### Backlog (#24 — thu hẹp theo blueprint)

Sau redesign, backlog #24 chỉ còn các mục **UI cho domain backend đang sống nhưng chưa có màn hình** (xem [CONTEXT.md §8](../CONTEXT.md)), sắp xếp khi có nhu cầu:

- Màn hình `documents`/`document_versions` (thư viện tài liệu + versioning).
- Màn hình `mold_cad_files` (upload/xem file CAD 3D, kể cả 3D Viewer).
- Màn hình `master_data` (quản lý danh mục generic).
- Màn hình `activity_log` (nhật ký hoạt động toàn hệ thống).
- Màn hình cấu hình quyền (UI phân quyền — issue #51–53 cũ, xem "Đã đóng").
- Spring Batch monitoring UI + tích hợp MES/S3.
- Email/notification (SMTP cảnh báo bảo dưỡng/sự cố).

### Đã đóng

EPIC P2–P5 cũ (#20–#23) + issue #49 + #51–#53 (màn UI cấu hình quyền) — đóng kèm ghi chú trong từng issue: nghiệp vụ thử khuôn/bàn giao/nhập shot SX không còn trong thiết kế mới (thay bằng blueprint ToolingHub). Chi tiết xem comment đóng issue trên GitHub, không lặp lại ở đây.

---

## 5. Pipeline spec → plan

Quy trình chuẩn: **brainstorm → spec → plan → issues → implement** ([CLAUDE.md](../CLAUDE.md)).

| Bước | Trạng thái |
|---|---|
| Blueprint tổng (spec) | ✅ [`2026-07-06-toolinghub-redesign-blueprint.md`](../mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md) |
| Plan slice 0 (#56) | ✅ [`2026-07-06-toolinghub-shell.md`](../mold-profile-be/docs/superpowers/plans/2026-07-06-toolinghub-shell.md) — đang thực thi |
| Plan slice 1 (#57) | ✅ [`2026-07-06-toolinghub-slice1-molds-list-location.md`](../mold-profile-be/docs/superpowers/plans/2026-07-06-toolinghub-slice1-molds-list-location.md) — Task 1–10 đã thực thi |
| Plan slice 2 (#58) | ✅ [`2026-07-11-mold-repair.md`](../mold-profile-be/docs/superpowers/plans/2026-07-11-mold-repair.md) (spec [`2026-07-11-mold-repair-design.md`](../mold-profile-be/docs/superpowers/specs/2026-07-11-mold-repair-design.md)) — đã thực thi |
| Plan slice 3 (#59) | ✅ [`2026-07-11-mold-maintenance.md`](../mold-profile-be/docs/superpowers/plans/2026-07-11-mold-maintenance.md) (spec [`2026-07-11-mold-maintenance-design.md`](../mold-profile-be/docs/superpowers/specs/2026-07-11-mold-maintenance-design.md)) — đã thực thi |
| Plan slice 4 (#60) | ❌ chưa viết |

---

## 6. Tham chiếu

- Spec nghiệp vụ đầy đủ: [CONTEXT.md](../CONTEXT.md)
- Quy ước & workflow: [CLAUDE.md](../CLAUDE.md) · [BE](../mold-profile-be/CLAUDE.md) · [FE](../mold-profile-fe/CLAUDE.md)
- Specs: [`mold-profile-be/docs/superpowers/specs/`](../mold-profile-be/docs/superpowers/specs/)
- Plans: [`mold-profile-be/docs/superpowers/plans/`](../mold-profile-be/docs/superpowers/plans/) (BE) · [`mold-profile-fe/docs/superpowers/plans/`](../mold-profile-fe/docs/superpowers/plans/) (FE)
- Roadmap/CONTEXT cũ (nghiệp vụ thử khuôn/bàn giao/shot): branch `legacy/mold-profile-v1`.
