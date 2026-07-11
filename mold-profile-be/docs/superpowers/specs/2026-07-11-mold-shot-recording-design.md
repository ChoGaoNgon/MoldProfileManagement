# Ghi nhận shot khuôn (Shot Recording) — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-11.
> Nền: main `007c8e8` (bảo dưỡng #59 đã merge). **Mảnh còn thiếu để cảnh báo "đến hạn theo shot" (#59) sống được trong thực tế.**

## 0. Bối cảnh & mục tiêu
`molds.total_shots` / `molds.shots_after_maint` hiện **không có chỗ nhập** (form khuôn + API create/update đều không nhận) — hệ thống chỉ **reset** `shots_after_maint=0` khi hoàn tất bảo dưỡng (#59). Feature này bổ sung:
1. **Số shot ban đầu** lúc tạo khuôn.
2. **Ghi nhận shot hàng ngày** (cộng dồn) khi khuôn chạy MP.
→ `shots_after_maint` tăng dần chạm `maint_shot_threshold` → khuôn tự vào danh sách **Bảo dưỡng** (badge "Quá shot") → hoàn tất bảo dưỡng reset về 0. **Vòng đời khép kín.**

## 1. Quyết định thiết kế (đã chốt với user)
| # | Quyết định |
|---|---|
| Init lúc tạo | Nhập **"Số shot ban đầu" = X** → `total_shots = X` **VÀ** `shots_after_maint = X` (coi như chưa bảo dưỡng) |
| Con số nhập hàng ngày | **Delta** — số shot **chạy trong ngày** (cộng dồn), KHÔNG phải chỉ số lũy kế |
| Cách nhập | **Từng khuôn** — action "Ghi nhận shot" trên danh sách Khuôn MP |
| Nhật ký | **KHÔNG bảng mới** — ghi hết vào `activity_log` (tab "Lịch sử thay đổi" của khuôn) |
| Sửa form | Modal Sửa **KHÔNG cho sửa** shot; chỉ hiện **read-only** (Tổng shot · Shot sau BD / ngưỡng) |
| Sửa sai | Cho **shots âm** (điều chỉnh giảm); validate kết quả `total_shots ≥ 0` và `shots_after_maint ≥ 0` (400 nếu âm) |
| Nhập trùng ngày | **Không chặn** (không có bảng log riêng để check rẻ); người dùng tự kiểm qua lịch sử |

## 2. Data model
**KHÔNG migration, KHÔNG bảng mới, KHÔNG cột mới.** Dùng cột sẵn có `molds.total_shots` (BIGINT NOT NULL DEFAULT 0) + `molds.shots_after_maint` (BIGINT nullable). Nhật ký qua `activity_log` sẵn có.

## 3. API
### 3.1 Tạo khuôn — `POST /molds` (mở rộng)
`MoldCreateRequest` thêm `initialShots` (Long, `@PositiveOrZero`, default 0). `MoldServiceImpl.create`: set `total_shots = initialShots`, `shots_after_maint = initialShots`. (Update request **KHÔNG** nhận 2 field này.)

### 3.2 Ghi nhận shot — `POST /molds/{id}/shots` (`mold.edit`) **[mới]**
REQUEST `RecordShotRequest` (@RequestBody JSON): `shotDate` (Date, `@JsonFormat("yyyy-MM-dd")`, null → hôm nay), `shots` (Long, `@NotNull`, **cho âm**), `note` (String, optional). Path `{id}` → `moldId`.
Service `recordShot(dxo)` (`@Transactional`):
1. `ensureMoldExists` → 404. Load mold.
2. `newTotal = (total_shots ?? 0) + shots`; `newAfterMaint = (shots_after_maint ?? 0) + shots`.
3. Nếu `newTotal < 0` hoặc `newAfterMaint < 0` → `ServiceException(400, "Số shot sau điều chỉnh không được âm")`.
4. `moldMapper.updateByPrimaryKeySelective` set `total_shots=newTotal`, `shots_after_maint=newAfterMaint`.
5. **Activity log** `MoldActivityEvent.forMold(...)` action UPDATE, detail JSON: `{shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note}` (qua `JsonUtil.toJsonOrNull`).
6. Trả `{moldId, totalShots, shotsAfterMaint, maintShotThreshold, dueByShot(bool)}` để FE hiện ngay trạng thái.
Seed route migration (`POST /molds/{id}/shots` → `mold.edit`) + test `data.sql`.

### 3.3 Đọc (không đổi)
`MoldResponse`/`MoldDetail` đã có `totalShots`/`shotsAfterMaint`? → **kiểm**; nếu chưa trả thì bổ sung 2 field vào response detail (để FE hiện read-only).

## 4. Frontend
### 4.1 Form khuôn (`mold-form`)
- **Modal Thêm**: field **"Số shot ban đầu"** (`number`, ≥0, mặc định `0`) trong nhóm bảo trì (cạnh "Ngưỡng shot bảo trì") → gửi `initialShots` khi create. Schema `moldSchema` thêm `initialShots: z.coerce.number().int().nonnegative()`.
- **Modal Sửa**: KHÔNG có field shot. Thay vào đó hiện **dòng read-only**: `Tổng shot: {totalShots} · Shot sau bảo dưỡng: {shotsAfterMaint} / {maintShotThreshold}` (tô đỏ nếu ≥ ngưỡng).

### 4.2 Action "Ghi nhận shot" (`features/mold-shots` hoặc trong `mold-list`)
- Danh sách **Khuôn MP** (`MoldListPage` stage=production): mỗi dòng thêm action/nút **"Ghi nhận shot"** (icon) → mở `ShotRecordModal`.
- `ShotRecordModal`: **Ngày** (`AppInput type=date`, mặc định hôm nay) · **Số shot** (`AppInput number`, cho âm — helper text "Nhập số âm để điều chỉnh giảm") · **Ghi chú** (textarea). Nút Lưu.
- Submit → `POST /molds/{id}/shots` → toast "Đã ghi nhận shot" + invalidate `['molds']` + `['maintenance-due']` + `['mold-activities', moldId]`; nếu response `dueByShot=true` → toast phụ "Khuôn đã đến hạn bảo dưỡng".

### 4.3 Lịch sử (`mold-history`)
`MoldHistoryTimeline` (đọc `activity_log`) — bổ sung render detail cho event shot: hiển thị "Ghi nhận shot: +N (ngày dd/MM) · Tổng: A→B · Sau BD: C→D".

### 4.4 api/model
`moldShotApi.ts`: `recordShot(moldId, {shotDate, shots, note})`. `useMoldShots(moldId)` mutation + invalidate. `entities/mold` bổ sung type nếu cần (`ShotRecordResult`).

## 5. Chẻ slice (cho writing-plans)
1 slice (~3 task):
1. **BE**: `initialShots` ở create + `POST /molds/{id}/shots` (cộng dồn + validate âm + activity log) + seed route + test.
2. **FE**: field "Số shot ban đầu" (Thêm) + read-only shot (Sửa) + `ShotRecordModal` + action trên danh sách MP + api/model + test.
3. **FE**: render detail shot trong `MoldHistoryTimeline` + verify cuối.

## 6. Testing
- **BE**: create với `initialShots=5000` → total=5000 & afterMaint=5000; record shot +3000 → total=8000, afterMaint=8000, activity log có detail; record âm -1000 → giảm đúng; record âm quá lớn → 400; RBAC 403; sau khi afterMaint ≥ threshold → khuôn xuất hiện ở `GET /molds/maintenance/due`.
- **FE**: form Thêm gửi `initialShots`; Sửa hiện read-only đúng; ShotRecordModal build body + invalidate; timeline render event shot.

## 7. Ngoài phạm vi
- Nhập hàng loạt / import Excel (chốt: từng khuôn). Bảng `mold_shot_logs` riêng (chốt: activity_log). Chặn nhập trùng ngày. Sửa/xóa bản ghi shot (dùng shots âm). Tự động lấy shot từ MES/máy.

## 8. File đụng tới (dự kiến)
**BE:** migration (chỉ seed route) · `dto/.../mold/request/MoldCreateRequest` (+initialShots) · `dto/.../mold/shot/{request,dxo,response}` (mới) · `MoldServiceImpl` (create set 2 cột) + `MoldShotService`+impl (hoặc thêm method vào `MoldService`) · `MoldController` (+POST shots) · `endpoint.yml` · test.
**FE:** `features/mold-form` (field + read-only) · `shared/validation/moldSchema` · `features/mold-shots` (api/model/`ShotRecordModal`) hoặc gộp `mold-list` · `MoldListPage`/`MoldListTable` (action) · `features/mold-history/MoldHistoryTimeline` (render detail shot).
