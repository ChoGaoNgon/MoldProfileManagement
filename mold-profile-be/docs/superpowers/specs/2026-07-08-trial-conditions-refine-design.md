# Cải tiến bảng hiện trạng thử khuôn (theo type + ngày xử lý + % NG) — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-08.
> **Phụ thuộc:** cần feature "Ghi nhận hiện trạng thử khuôn" S1 (#95, đã merge) + S2 (#97, resolve toggle) **merge trước** khi implement — spec này sửa trực tiếp `ConditionEditor`/`ConditionTable`/PATCH resolve của S1/S2.

## 0. Bối cảnh & mục tiêu

Tinh chỉnh bảng "Ghi nhận hiện trạng" (S1/S2) cho khớp nghiệp vụ từng loại ghi nhận:
1. **receive** (nhận bàn giao): bảng rút gọn 4 cột (không NG/giải quyết).
2. **trial** (thử NG/OK): **thay hẳn** ô free-text "Các lỗi NG" bằng bảng hiện trạng NG 7 cột; tick giải quyết → chọn **ngày xử lý**.
3. **timeline dọc**: mỗi lần thử hiển thị **tiến độ % giải quyết NG** của riêng nó.

## 1. Quyết định thiết kế (đã chốt với user)

| # | Quyết định |
|---|---|
| Bảng theo type | **receive** = 4 cột (STT/Hạng mục/Mô tả thực tế/Hình ảnh); **trial** = 7 cột (+Mã lỗi/Nguyên nhân/Tình hình giải quyết); **send/fixed** = KHÔNG bảng |
| Bỏ defects | **Bỏ hẳn** ô "Các lỗi NG (mỗi dòng một lỗi)" khỏi UI modal trial; cột `mold_trials.defects` DB **giữ lại** (dữ liệu cũ), không nhập mới |
| Ngày xử lý | Cột mới `resolved_at DATE` (nullable); **người dùng tự chọn** (mặc định hôm nay, sửa được) khi tick giải quyết |
| Toggle | tick → PATCH ngay (`resolved=true, resolvedAt=<hôm nay>`) rồi cho sửa ngày (đổi ngày → PATCH lại `resolvedAt`); bỏ tick → `resolved=false, resolvedAt=null` |
| % NG | **Riêng từng lần thử**: mỗi trial event trên timeline dọc hiện "Đã giải quyết X/Y NG · Z%", FE tự tính từ `t.conditions` (KHÔNG API mới) |

## 2. Data model

### 2.1 `mold_trial_conditions` — thêm cột
```
resolved_at DATE   -- ngày xử lý (nullable); set khi resolved=1, null khi resolved=0
```
Migration mới `ALTER TABLE mold_trial_conditions ADD COLUMN resolved_at DATE` + regenerate `MoldTrialCondition` entity (xóa `MoldTrialConditionMapper.xml` trước khi generate). Test `schema.sql` thêm cột. **KHÔNG** đổi/bỏ cột `mold_trials.defects` (giữ nguyên).

### 2.2 Ngữ nghĩa theo type (không phân biệt ở tầng DB)
Bảng `mold_trial_conditions` **dùng chung** cho receive + trial; phân biệt chỉ ở UI:
- Dòng receive: `error_code`/`cause`/`resolved`/`resolved_at` = null/0 (không nhập).
- Dòng trial: đủ field; `resolved`/`resolved_at` toggle sau.

## 3. API

### 3.1 Ghi nhận — `POST /molds/{id}/trials` (không đổi cấu trúc)
- FE **bỏ** append `defects` cho trial (không gửi nữa). `conditions`/`conditionFiles` giữ nguyên (S1). receive cũng gửi `conditions` (chỉ có category/description + files, `errorCode`/`cause` để trống → `fileCount` như cũ).
- BE `record()` giữ nguyên: parse `conditions`, các field null bỏ qua. KHÔNG cần đổi (chỉ nhận thêm dòng receive với field NG rỗng — vốn đã cho phép null).

### 3.2 Resolve — `PATCH /mold-trial-conditions/{conditionId}` (mở rộng, S2)
- Body: `{ resolved: boolean, resolvedAt: string|null }` (`resolvedAt` = `yyyy-MM-dd`, cho phép null).
- `ResolveConditionRequest`/`Dxo` thêm `resolvedAt` (java.util.Date, `@DateTimeFormat`/`@JsonFormat` "yyyy-MM-dd" — **@RequestBody JSON** nên dùng `@JsonFormat`).
- Service `resolveCondition`: `resolved=true` → set `resolved=1` + `resolved_at=resolvedAt` (nếu null → hôm nay? **KHÔNG** — trust client gửi ngày; nếu client gửi null lúc resolved=true thì set hôm nay tại BE cho an toàn). `resolved=false` → `resolved=0` + `resolved_at=null`. **Set null cần custom mapper** hoặc `updateByPrimaryKey` (selective bỏ qua null) — dùng custom mapper `UPDATE ... SET resolved=?, resolved_at=? WHERE id=?` (set cả 2, kể cả null) để 1 câu xử lý cả 2 chiều.
- `ConditionData` thêm `resolvedAt` (String yyyy-MM-dd hoặc Date, khớp format các response ngày khác).

### 3.3 Response list — `GET /molds/{id}/trials`
`ConditionData` trả thêm `resolvedAt`. Batch query S1 thêm cột `resolved_at` vào projection `TrialConditionRow`.

## 4. Frontend

### 4.1 `ConditionEditor` — mode theo type
- Prop `mode: 'basic' | 'ng'` (default `'ng'`). `basic` (receive): chỉ Hạng mục/Mô tả/ảnh (ẩn cột Mã lỗi/Nguyên nhân). `ng` (trial): đủ.
- `TrialRecordModal`: **bỏ** block `defects` textarea + bỏ append `fd.append('defects', ...)`. Hiện `ConditionEditor` cho **receive** (`mode="basic"`) và **trial** (`mode="ng"`); **ẩn** cho send/fixed. Nhãn section: receive → "Ghi nhận hiện trạng", trial → "Ghi nhận hiện trạng NG".
- `ConditionRow` giữ nguyên (basic để `errorCode`/`cause` = '').

### 4.2 `ConditionTable` — hiển thị theo type + ngày xử lý
- Prop `mode: 'basic' | 'ng'` (suy từ `trial.type`): basic → 4 cột read-only; ng → 7 cột + checkbox + ngày xử lý.
- Cột "Tình hình giải quyết" (chỉ ng): `AppCheckbox` (S2) + khi `resolved` → `AppInput type="date"` hiện `resolvedAt` (mặc định hôm nay khi vừa tick, sửa được).
- Events Up mở rộng: emit `toggle-resolved({ conditionId, resolved, resolvedAt })`. tick → emit `{resolved:true, resolvedAt: today}`; đổi ngày → emit `{resolved:true, resolvedAt: newDate}`; bỏ tick → emit `{resolved:false, resolvedAt:null}`.
- `TrialTimeline` render `ConditionTable` với `:mode` suy từ `t.type` (`receive`→basic, `trial`→ng). (send/fixed không có conditions nên không render.)

### 4.3 Tiến độ % NG — mỗi trial event
- `TrialTimeline`: với trial `type==='trial'` có conditions, hiện dòng nhỏ **"Đã giải quyết X/Y NG · Z%"** + thanh progress (CSS): `Y = t.conditions.length`, `X = t.conditions.filter(c => c.resolved).length`, `Z = round(X/Y*100)`. Tính inline FE.

### 4.4 api/model
- `moldTrialApi.patchConditionResolved(conditionId, resolved, resolvedAt)` — thêm tham số `resolvedAt: string|null` vào body.
- `useMoldTrials.toggleResolved(conditionId, resolved, resolvedAt)` — thêm tham số; invalidate `['mold-trials', moldId]` như S2.
- `entities/trial` `TrialCondition` thêm `resolvedAt: string | null`.

## 5. Chẻ slice (cho writing-plans)
1 slice (~4 task):
1. **BE**: cột `resolved_at` + regenerate + PATCH mở rộng (`resolvedAt`, custom mapper set-null 2 chiều) + `ConditionData.resolvedAt` + list projection + test.
2. **FE**: `ConditionEditor` mode-aware + bỏ defects khỏi modal + wire (receive basic / trial ng, ẩn send/fixed) + test.
3. **FE**: `ConditionTable` mode-aware + date-picker ngày xử lý + Events Up mở rộng `resolvedAt` + api/model + test.
4. **FE**: % NG progress mỗi trial event + verify cuối (typecheck+test+build).

## 6. Testing
- **BE**: PATCH resolved=true kèm resolvedAt → set đúng; resolved=false → resolved_at=null (custom mapper); resolvedAt null lúc resolved=true → BE set hôm nay; list trả resolvedAt. RBAC/404 giữ (S2).
- **FE**: `ConditionEditor mode=basic` ẩn Mã lỗi/Nguyên nhân; modal trial KHÔNG còn "Các lỗi NG"; `ConditionTable` ng hiện checkbox + date khi resolved, basic không; emit `toggle-resolved` kèm `resolvedAt`; % NG progress tính đúng (X/Y).

## 7. Ngoài phạm vi
- Sửa/xóa dòng hiện trạng đã ghi (vẫn append-only + toggle resolve/ngày).
- Danh mục Hạng mục/Mã lỗi cố định (vẫn free text).
- Xóa cột `mold_trials.defects` khỏi DB (giữ cho dữ liệu cũ).
- % NG tổng hợp toàn khuôn (chỉ per-trial).

## 8. File đụng tới (dự kiến)
**BE:** migration ALTER + generate `MoldTrialCondition*` · `dto/.../mold/trial/{request,dxo,response}` (ResolveConditionRequest/Dxo +resolvedAt, ConditionData +resolvedAt) · `MoldTrialServiceImpl.resolveCondition` (custom mapper set-null) + projection `TrialConditionRow` +resolvedAt · `CustomTrialConditionMapper` (update set resolved+resolved_at) · test.
**FE:** `entities/trial` (+resolvedAt) · `features/mold-trial` (`ConditionEditor`(+mode), `ConditionTable`(+mode/date), `TrialRecordModal`(bỏ defects, mode theo type), `TrialTimeline`(+mode+progress), `moldTrialApi`/`useMoldTrials`(+resolvedAt)).
