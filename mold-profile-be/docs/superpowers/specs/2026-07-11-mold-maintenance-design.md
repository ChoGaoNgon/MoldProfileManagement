# Bảo dưỡng khuôn (Maintenance) — Design (#59, EPIC #55 slice 3)

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-11.
> Nền: main `658e908`. Blueprint §4.2, issue #59. Quyền `maintenance.view/record/config` **đã seed**; molds đã có `total_shots/shots_after_maint/maint_shot_threshold/max_maint_days/last_maint_date/shots_at_last_maint/status`.

## 0. Bối cảnh & mục tiêu
Màn **Bảo dưỡng** (route `/maintenance`, nhóm Khuôn MP): danh sách khuôn **đến hạn bảo dưỡng** (tính từ shot/ngày) + chi tiết **Hướng dẫn / Lưu ý / Check sheet**. Luồng **2 bước**: Bắt đầu (khuôn → Bảo dưỡng) → Hoàn tất (lưu bản ghi + reset shot + khuôn về Hoạt động).

## 1. Quyết định thiết kế (đã chốt với user)
| # | Quyết định |
|---|---|
| Đến hạn (ngày) | Mốc = **`COALESCE(last_maint_date, created_at)`**; `(CURRENT_DATE − mốc) ≥ max_maint_days` HOẶC `shots_after_maint ≥ maint_shot_threshold` |
| Phạm vi | Chỉ khuôn **MP** (`stage='production'`) |
| References | **Chỉ seed + đọc** (read-only); màn cấu hình (`maintenance.config`) để sau |
| Luồng | **2 bước**: Bắt đầu → `status='maintenance'`; Hoàn tất → lưu record+check + reset + `status='active'` |
| Check sheet | Kết quả mỗi dòng **Đạt \| Theo dõi**; copy từ CHECK_ITEM template lúc điền |
| overall_result | **Auto** = 'Theo dõi' nếu có ≥1 dòng Theo dõi, ngược lại 'Đạt' (lưu trên record, không nhập tay) |

## 2. Data model (3 bảng mới; molds KHÔNG thêm cột)
### 2.1 `maintenance_records`
```
id            BIGINT PK identity
mold_id       BIGINT NOT NULL FK molds(mold_id)
status        VARCHAR(20) NOT NULL   -- 'in_progress' | 'completed'
started_at    DATE NOT NULL
started_by    VARCHAR(50)
completed_at  DATE                   -- null tới khi hoàn tất
note          TEXT
overall_result VARCHAR(20)           -- 'Đạt' | 'Theo dõi' (auto lúc hoàn tất)
audit + del_flag
```
Index `(mold_id) WHERE del_flag=0`; chặn 2 record `in_progress`/khuôn (service check, không unique cứng vì completed nhiều).

### 2.2 `maintenance_check_results`
```
id        BIGINT PK identity
record_id BIGINT NOT NULL FK maintenance_records(id)
category  VARCHAR(255)   -- Hạng mục
content   TEXT           -- Nội dung
result    VARCHAR(20)    -- 'pass'(Đạt) | 'monitor'(Theo dõi)
seq       INT
audit + del_flag
```
Điền lúc Hoàn tất (copy từ CHECK_ITEM template + kết quả người dùng chọn).

### 2.3 `maintenance_references` (seed dùng chung, read-only)
```
id         BIGINT PK identity
type       VARCHAR(20)   -- 'GUIDE' | 'CHECK_ITEM' | 'NOTE'
category   VARCHAR(255)  -- (CHECK_ITEM) Hạng mục; null cho GUIDE/NOTE
title      VARCHAR(255)
content    TEXT
sort_order INT
audit + del_flag
```
Seed từ prototype (`nghiep_vu/4 - checksheet.xlsx` + `Các nội dung công việc BD.pptx`) — **trích lúc implement**; nếu không trích được dùng **sample tối thiểu** + user bổ sung sau. Seed qua migration (INSERT `WHERE NOT EXISTS`).

## 3. API (Feature CRUD pattern; quyền đã seed; route seed migration + test data.sql)
### 3.1 `GET /molds/maintenance/due` (`maintenance.view`)
Query tính toán (CustomMoldMapper, H2-safe, không N+1): khuôn `stage='production'`, del_flag=0, thỏa điều kiện đến hạn. Trả list `{moldId, code, name, productCodes?, totalShots, shotsAfterMaint, maintShotThreshold, maxMaintDays, lastMaintDate, overdueDays (số ngày quá hạn: dương=quá, âm=còn lại), dueByShot(bool), dueByDays(bool), inProgress(bool)}` + `count`. `inProgress` = có record `in_progress`. (Sắp xếp overdueDays desc.)

### 3.2 `GET /maintenance/references` (`maintenance.view`)
Trả `{guides:[{title,content}], notes:[{title,content}], checkItems:[{category,content,seq}]}` (nhóm theo type, order sort_order).

### 3.3 `POST /molds/{id}/maintenance/start` (`maintenance.record`)
`ensureMoldExists`; nếu đã có record `in_progress` cho khuôn → 409 "Khuôn đang bảo dưỡng". Tạo `maintenance_records` (status=in_progress, started_at=hôm nay, started_by). Set `molds.status='maintenance'`. Activity log `MoldActivityEvent.forMold` UPDATE. Trả record.

### 3.4 `POST /maintenance-records/{recordId}/complete` (`maintenance.record`)
Body `CompleteMaintenanceRequest` (@RequestBody JSON): `note`, `checkResults:[{category, content, result('pass'|'monitor')}]`. Verify record tồn tại + `in_progress` (404/409). Trong 1 transaction:
1. Insert `maintenance_check_results` (mỗi dòng + seq).
2. `overall_result` = 'Theo dõi' nếu có `result='monitor'`, else 'Đạt'.
3. Update record: status=completed, completed_at=hôm nay, note, overall_result.
4. **Reset mold** (`MoldMapper.updateByPrimaryKeySelective`): `shots_after_maint=0`, `last_maint_date=hôm nay`, `shots_at_last_maint=total_shots`, `status='active'`.
5. Activity log UPDATE (bảo dưỡng hoàn tất).
Trả record + check results.

### 3.5 `GET /molds/{id}/maintenance` (`maintenance.view`)
Record gần nhất của khuôn (in_progress nếu có, else completed mới nhất) + check results; `data:null` nếu chưa có. Cho FE mở chi tiết (biết đang ở bước nào).

## 4. Frontend `features/maintenance` (route `/maintenance` có placeholder)
### 4.1 `MaintenanceListPage` (thay placeholder route `maintenance`)
- Header: tổng đếm "X khuôn đến hạn". Bảng (DataTable/reuse): Mã khuôn · SP · Tổng shot · Shot sau BD/Ngưỡng · Ngày BD cuối · **Quá hạn** (dương đỏ / âm xanh) · Lý do (shot/ngày) · badge "Đang bảo dưỡng". Click dòng → mở chi tiết.
- `useMaintenanceDue()` (TanStack, key `['maintenance-due']`).
### 4.2 `MaintenanceDetailModal` (hoặc page)
- **Hướng dẫn bảo dưỡng** + **Lưu ý đặc biệt** (từ `useMaintenanceReferences`, read-only).
- **Check sheet**: bảng từ `checkItems` template — mỗi dòng Hạng mục/Nội dung + chọn **Đạt|Theo dõi** (`AppSelect`/radio); ghi chú chung.
- Nút **"Bắt đầu bảo dưỡng"** (khi chưa start) → `POST start` → status khuôn=maintenance, mở form check sheet. Nút **"Hoàn tất"** (khi in_progress) → `POST complete` (checkResults) → toast + invalidate `['maintenance-due']` + đóng.
- `useMaintenance(moldId)` (start/complete mutations + get current record).
### 4.3 api/model
- `maintenanceApi.ts`: `fetchDue()`, `fetchReferences()`, `startMaintenance(moldId)`, `completeMaintenance(recordId, body)`, `fetchMoldMaintenance(moldId)`.
- `entities/maintenance`: `DueMold`, `MaintenanceRecord`, `CheckResult`, `MaintenanceReferences`.

## 5. Chẻ slice (cho writing-plans)
~5–6 task, 1 slice:
1. **BE model**: 3 bảng + generate + seed references (migration) + seed route + test schema.
2. **BE query đến hạn**: `GET /molds/maintenance/due` (CustomMoldMapper) + `GET /maintenance/references` + test.
3. **BE start/complete**: 2 endpoint + reset mold + status sync + activity log + `GET /molds/{id}/maintenance` + test.
4. **FE list**: `MaintenanceListPage` + api/model + due table + count.
5. **FE detail**: `MaintenanceDetailModal` (guide/note/check sheet + start/complete) + wire.
6. **FE verify cuối** (gộp vào task 5 nếu nhẹ).

## 6. Testing
- **BE**: đến hạn 2 điều kiện (shot / ngày qua COALESCE created_at) + không đến hạn; start → status=maintenance + 409 nếu đang mở; complete → check_results + reset shot/last_maint_date/status=active + overall_result auto; references trả đúng nhóm; RBAC 403; H2-safe (CURRENT_DATE, DATEDIFF/khoảng ngày H2-compatible).
- **FE**: due table tô đỏ quá hạn; check sheet chọn Đạt|Theo dõi build body; start/complete gọi đúng + invalidate.

## 7. Ngoài phạm vi
- Màn cấu hình references (maintenance.config). Tăng `shots_after_maint` (nguồn shot sản xuất — chưa có, chỉ reset). Sửa/xóa record đã hoàn tất. Nhắc lịch/thông báo đến hạn. Dùng `total_shots` tự tăng (ngoài scope).

## 8. File đụng tới (dự kiến)
**BE:** migration (3 bảng + seed references + seed route) · generatorConfig (+3 table) + generate · `entity/projection` (DueMold, check/ref rows) · `dto/.../maintenance/{request,dxo,response}` · `persistence/.../dao/custom/{CustomMoldMapper(+due), CustomMaintenanceMapper}` · `business/.../maintenance/MaintenanceService`+impl · `application/api/.../controller/maintenance/MaintenanceController` · `endpoint.yml` · test.
**FE:** `features/maintenance` (api/model/ui: `MaintenanceListPage`, `MaintenanceDetailModal`, `useMaintenanceDue`/`useMaintenanceReferences`/`useMaintenance`) · `entities/maintenance` · `app/router` (map route `maintenance` → page).
