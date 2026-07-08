# Kế hoạch mốc thử khuôn (Trial Milestone Plan) — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-08.

## 0. Bối cảnh & mục tiêu

Thay cách tính "khuôn mới bị chậm" **từ 2 ngày đơn** (`plan_inspect_date` = Hạn kiểm tra, `plan_mp_date` = Hạn bàn giao/chạy MP — thêm ở slice 2) **sang lịch mốc cấu hình được**: mỗi khuôn có N mốc thử (T0, T1, T2, T3, LPP, EVT, …), mỗi mốc có **ngày kế hoạch** và **ngày thực tế**. So actual vs plan từng mốc → biết mốc/khuôn bị chậm. Màn Thử khuôn hiển thị **timeline ngang** (như `nghiep_vu/Nhom_khuon_moi/timelinengang.png`) + timeline dọc chi tiết hiện có.

**Quan hệ với công việc khác:**
- **Slice 2** (đã merge): 2 cột `plan_inspect_date`/`plan_mp_date` + section form "Kế hoạch" → **GỠ BỎ hoàn toàn** (DROP cột + gỡ wiring).
- **Slice 4 Dashboard KPI** (đang **tạm dừng** ở nhánh `feat/new-mold-kpi`, 2 task BE xong: filter `delayed` + endpoint `new-mold-kpi`, đều dùng `plan_mp_date`): **resume trên nền feature này** — đổi delay từ `plan_mp_date` → mốc đỏ.

## 1. Quyết định thiết kế (đã chốt với user)

| # | Quyết định |
|---|---|
| Data model | Bảng mới `mold_milestones` + cột link `mold_trials.milestone_id` (**KHÔNG** JSON, KHÔNG nhồi vào mold_trials) |
| Bộ mốc | **Cấu hình per-khuôn** — mỗi khuôn tự thêm/xóa mốc (code tự nhập) |
| Ghi actual | **Tự động từ ghi nhận thử**: ghi nhận 1 lần thử + chọn mốc → ngày event thành `actual_date` của mốc |
| Mốc đỏ (chậm) | `(actual_date IS NOT NULL AND actual_date > plan_date)` **OR** `(actual_date IS NULL AND plan_date < CURRENT_DATE)` |
| Khuôn "bị chậm" | Có **≥1 mốc đỏ** |
| Plan dates cũ | **DROP cả `plan_inspect_date` + `plan_mp_date`** + gỡ hết wiring slice 2 |
| Template mặc định | **KHÔNG** pre-fill — editor bắt đầu trống, user tự thêm dòng |

## 2. Data model

### 2.1 Bảng mới `mold_milestones`
```
id          BIGINT PK identity
mold_id     BIGINT NOT NULL FK molds(mold_id)
code        VARCHAR(30) NOT NULL     -- 'T0','T1','LPP','EVT'… (user tự nhập)
label       VARCHAR(100)             -- tên hiển thị tùy chọn
seq         INT NOT NULL             -- thứ tự trên timeline
plan_date   DATE                     -- ngày kế hoạch (có thể null nếu chưa định)
actual_date DATE                     -- ngày thực tế (null = chưa làm)
trial_id    BIGINT FK mold_trials(id)-- trial nào hoàn thành mốc (null)
note        VARCHAR(255)
audit (created_by/at, updated_by/at) + del_flag SMALLINT
```
Index `mold_milestones_mold_idx (mold_id) WHERE del_flag=0`.

### 2.2 `mold_trials` thêm cột
```
ALTER TABLE mold_trials ADD COLUMN milestone_id BIGINT;  -- FK mold_milestones(id), null
```
Khi ghi nhận thử + chọn mốc: set `mold_trials.milestone_id` + cập nhật mốc `actual_date = <event_date>`, `trial_id = <trial mới>`.

### 2.3 DROP plan dates cũ
Migration: `ALTER TABLE molds DROP COLUMN plan_mp_date; DROP COLUMN plan_inspect_date;` (UNDO: add lại). Gỡ 2 field khỏi `Mold` entity + `MoldMapper.xml` + `MoldCreate/UpdateRequest`+Dxo + `MoldResponse.MoldData` + test schema/data + FE `moldSchema`/`mapMoldToForm`/section "Kế hoạch" trong `MoldFormModal`.

### 2.4 Mốc đỏ (suy runtime, KHÔNG lưu cột)
```sql
CASE WHEN (actual_date IS NOT NULL AND actual_date > plan_date)
       OR (actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE)
     THEN 1 ELSE 0 END  -- 1 = đỏ
```

## 3. API

- `GET /molds/{id}/milestones` (`mold.view`) → `MilestoneListResponse` `[{id,code,label,seq,planDate,actualDate,trialId,late}]` (order seq), `late` suy runtime.
- `PUT /molds/{id}/milestones` (`mold.edit`) — **bulk upsert theo `code`** (KHÔNG replace mù để tránh mất actual): nhận `[{code,label,seq,planDate}]` →
  - code đã có (cùng mold): UPDATE `label/seq/plan_date`, **GIỮ `actual_date`/`trial_id`**;
  - code mới: INSERT (actual null);
  - code không còn trong payload: **soft-delete** (mốc đó cùng các trial link → set `mold_trials.milestone_id=null`).
  Trả danh sách sau lưu. (Đổi tên `code` = coi như xóa cũ + thêm mới → mất link, chấp nhận v1.)
- `POST /molds/{id}/trials` — thêm field optional `milestoneId`. Nếu có: set `trial.milestone_id` + cập nhật mốc (`actual_date`=eventDate, `trial_id`=trial mới). Validate mốc thuộc đúng khuôn.
- endpoint.yml: block `mold.milestones.{list,save}` + thêm `milestoneId` vào `RecordTrialRequest`. Seed `route_permissions` (migration prod + data.sql test).

## 4. Frontend

### 4.1 Editor mốc trong form tạo/sửa khuôn (`features/mold-milestone`)
- Component `MilestonePlanEditor.vue`: danh sách động, mỗi dòng `{code, label, ngày kế hoạch}` + nút xóa dòng + nút "Thêm mốc". Bắt đầu **trống**. Kéo/nhập seq theo thứ tự dòng.
- `MoldFormModal`: thay section "Kế hoạch" (2 date cũ) bằng `MilestonePlanEditor`. Create → gom local, sau khi tạo khuôn gọi `PUT /molds/{id}/milestones` (mẫu `ProductChips`). Edit → load `GET` + sửa + `PUT`.
- `api/moldMilestoneApi.ts` (`fetchMilestones`, `saveMilestones(moldId, list)`), `model/useMoldMilestones.ts` (query key `['mold-milestones', moldId]`).

### 4.2 Ghi nhận thử chọn mốc
- `TrialRecordModal` thêm `AppSelect` **"Ứng với mốc"** (optional) — items = mốc của khuôn (code + label). Chọn → gửi `milestoneId` trong FormData `recordTrial`.
- `useMoldTrials` mutation invalidate thêm `['mold-milestones', moldId]` (actual mốc đổi sau ghi nhận).

### 4.3 Timeline ngang (`MilestoneTimeline.vue`)
- Đặt TRÊN `TrialTimeline` (dọc) trong tab Thử khuôn. Vẽ theo `seq`: hàng chấm nối bằng đường ngang; dưới mỗi chấm: `code` + `Kế hoạch: dd-mm` + `Thực tế: dd-mm` (nếu có). **Mốc đỏ** (`late=true`) → chấm + text đỏ (`#c0392b`). Giống `timelinengang.png`. Responsive: cuộn ngang `overflow-x-auto` khi nhiều mốc.
- Rỗng (khuôn chưa cấu hình mốc) → "Chưa có kế hoạch mốc".

## 5. Delay + tích hợp Slice 4

- **Định nghĩa delay MỚI**: khuôn "bị chậm" = **EXISTS ≥1 mốc đỏ** (§2.4). Không còn `plan_mp_date` ở bất kỳ đâu.
- **Slice 4 resume** (nhánh `feat/new-mold-kpi`): `CustomMoldMapper` đổi:
  - `countNewMold` / filter `delayed`: thay `plan_mp_date < CURRENT_DATE` bằng `EXISTS (SELECT 1 FROM mold_milestones ms WHERE ms.mold_id=m.mold_id AND ms.del_flag=0 AND <điều kiện đỏ>)`.
  - "khuôn mới" vẫn = `stage IN ('develop','handover')`.
- `topNgTrials` (slice 4) không đổi (đếm NG độc lập với mốc).

## 6. Chẻ slice (cho writing-plans)

Feature lớn → plan chẻ 4 slice, mỗi slice tự verify/demo:
1. **S1 — Model + config**: bảng `mold_milestones`, DROP plan dates cũ (+gỡ wiring), API `GET/PUT milestones`, editor form. Demo: tạo/sửa khuôn có mốc.
2. **S2 — Link trial→actual**: `mold_trials.milestone_id`, selector mốc trong record modal, set actual khi ghi nhận. Demo: ghi nhận thử → actual mốc cập nhật.
3. **S3 — Timeline ngang**: `MilestoneTimeline` + quy tắc đỏ. Demo: xem timeline ngang báo đỏ.
4. **S4 — Delay dashboard**: resume `feat/new-mold-kpi`, đổi delay sang mốc đỏ + hoàn tất FE slice 4. Demo: dashboard "bị chậm" theo mốc.

## 7. Testing

- **BE**: `mold_milestones` CRUD (bulk PUT replace); record trial kèm `milestoneId` → mốc actual cập nhật; query mốc đỏ (đã làm trễ + chưa làm quá hạn); delay KPI EXISTS mốc đỏ; RBAC. H2-safe (`CURRENT_DATE`).
- **FE**: `MilestonePlanEditor` thêm/xóa dòng + save payload; `TrialRecordModal` gửi milestoneId; `MilestoneTimeline` render + mốc đỏ đúng 2 nhánh (trễ / quá hạn chưa làm) + empty; api unwrap.

## 8. Ngoài phạm vi / tương lai

- 1 mốc ↔ nhiều trial (v1: mốc giữ trial gần nhất/1 trial ghi đè `actual_date`).
- Đổi tên `code` mốc đang giữ actual → mất link actual (v1 chấp nhận; nếu cần giữ, thêm id ổn định phía FE editor).
- Kéo-thả sắp xếp seq (v1: theo thứ tự dòng + nút lên/xuống nếu cần).
- Cảnh báo "sắp tới hạn"; export timeline; template bộ mốc dùng lại.
- Số hóa checksheet (ngoài phạm vi — vẫn đính kèm file như hiện tại).

## 9. File đụng tới (dự kiến)

**BE:** migration (DROP plan dates + create mold_milestones + alter mold_trials + seed route) · `generatorConfig` (+mold_milestones) + generate entity · `entity/projection` (milestone view/late) · `CustomMoldMapper` (milestones + delay) · `dto/mold/milestone/*` + `RecordTrialRequest`(+milestoneId) · `MoldMilestoneService`+impl · `MoldMilestoneController` + `MoldTrialServiceImpl`(link) · `Mold` entity/DTO/response (gỡ plan dates) · `endpoint.yml` · test schema/data.
**FE:** `features/mold-milestone` (api/model/ui `MilestonePlanEditor`,`MilestoneTimeline`) · `MoldFormModal` (thay section) · `TrialRecordModal`(+selector) · `useMoldTrials`(invalidate) · `moldSchema`/`mapMoldToForm` (gỡ plan dates) · DashboardPage/CustomMoldMapper (S4 delay).
