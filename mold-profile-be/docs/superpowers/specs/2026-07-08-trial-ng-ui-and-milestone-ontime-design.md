# Trial NG UI (thống kê/OK/nút tệp) + Mốc 3 màu on-time — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-08.
> **Hai thay đổi độc lập → 2 PR.** Part A = UI ghi nhận thử NG (FE thuần). Part B = mốc 3 màu on-time (BE + FE). Nền: trial-conditions S1/S2/refine (#95/#97/#99) + milestone S1–S4 đều đã merge.

## 0. Bối cảnh & mục tiêu
Tinh chỉnh sau khi dùng thực tế:
- **Part A**: thay dòng "% giải quyết" bằng khối thống kê số to (nhà máy dễ nhìn); thử OK không cần Mã lỗi/Nguyên nhân; nút chọn tệp có icon.
- **Part B**: mốc kế hoạch **đã có ghi nhận thực tế thì coi là đúng tiến độ (xanh lá)** dù trễ so với plan — không còn tính "chậm"; timeline 3 màu; dashboard "khuôn chậm" tính lại theo định nghĩa đỏ mới.

## 1. Quyết định thiết kế (đã chốt với user)
| # | Quyết định |
|---|---|
| A1 thống kê | Thay "Đã giải quyết X/Y NG · Z%" bằng **3 ô số to**: Tổng vấn đề / Đã đóng / Chờ xử lý (per-trial, chỉ lần thử NG) |
| A2 thử OK | `trial + result=OK` → bảng **4 cột** (như receive, bỏ Mã lỗi/Nguyên nhân/Tình hình giải quyết). mode `ng` CHỈ khi `trial + NG` |
| A3 nút tệp | Ẩn `<input type=file>` trần → nút viền có **icon upload** (AppIcon), ≥44px, giữ preview thumbnail |
| B1 rule mốc | **Xanh lá** = `actual_date` có (đã ghi nhận, dù trễ); **Đỏ** = `actual_date IS NULL AND plan_date < today`; **Xanh dương** = còn lại |
| B2 dashboard | "Khuôn chậm" = có ≥1 mốc **đỏ (định nghĩa mới)** — mốc đã ghi nhận trễ KHÔNG còn làm khuôn chậm |

---

# PART A — UI ghi nhận thử NG (FE thuần, 1 PR)

## A.2 Mode bảng theo type + result
`ConditionEditor`/`ConditionTable` mode hiện suy từ `type` (refine). Đổi: mode `ng` ⟺ **`type==='trial' && result==='NG'`**; ngược lại `basic` (receive + trial-OK); send/fixed không bảng.
- `TrialRecordModal`: `ConditionEditor :mode` theo `type==='trial' && result==='NG' ? 'ng' : 'basic'` (result là ref đã có trong modal). Khi đổi result OK↔NG, mode đổi realtime (cột Mã lỗi/Nguyên nhân ẩn/hiện). receive vẫn basic.
- `TrialTimeline`: `ConditionTable :mode` theo `t.type==='trial' && t.result==='NG' ? 'ng' : 'basic'`.

## A.1 Khối thống kê NG per-trial (`NgStat` component)
Thay dòng `ngProgress` text trong `TrialTimeline` (chỉ trial `type==='trial'` + có conditions) bằng component `NgStat.vue`:
- 3 ô ngang (wrap mobile): **Tổng vấn đề** (`total`, màu ink) · **Đã đóng** (`done`, xanh `#27ae60`, AppIcon "check_circle") · **Chờ xử lý** (`pending=total-done`, đỏ `#c0392b`, AppIcon "schedule").
- Số `text-2xl font-bold tabular-nums`; label nhỏ `text-[11px] text-muted`; icon nhỏ. Không chỉ dựa màu (có icon + label). Thanh progress mảnh dưới (`done/total`, xanh).
- Props `{ total: number; done: number }`. Đặt `features/mold-trial/ui/NgStat.vue`.

## A.3 Nút chọn tệp (`ConditionEditor` + `TrialRecordModal` shared upload)
- Ẩn `<input type=file>` (class `sr-only`/`hidden`), bọc trong `<label>` nút viền: `AppIcon "upload_file"` + text "Thêm ảnh/tài liệu"; `cursor-pointer`, padding đủ ≥44px cao. Giữ `@change` + preview thumbnail hiện có.
- Áp cho cả `ConditionEditor` (per-dòng) và khối "Ảnh/file đính kèm" chung của `TrialRecordModal` (đồng bộ style).

## A — File đụng tới
`features/mold-trial`: `ui/NgStat.vue` (tạo), `TrialTimeline.vue` (thay progress → NgStat + mode theo result), `TrialRecordModal.vue` (mode theo result + nút tệp), `ConditionEditor.vue` (nút tệp), specs. KHÔNG đụng BE.

---

# PART B — Mốc 3 màu on-time (BE + FE, 1 PR)

## B.1 BE — đổi định nghĩa `late`
- `CustomMoldMilestoneMapper.findByMold` CASE: **bỏ vế `(actual_date > plan_date)`** → `late = (actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE) THEN 1 ELSE 0`. (`actual` set → late=0.)
- Dashboard (S4): `CustomMoldMapper.countNewMold` (SUM CASE EXISTS) + `findList` (filter delayed EXISTS) — đổi điều kiện EXISTS mốc đỏ **cùng công thức mới** (bỏ vế `actual > plan`). Cân nhắc tách `<sql>` fragment dùng chung (đang copy 3 chỗ: findByMold-ý-nghĩa khác, countNewMold, findList) — tối thiểu sửa đồng bộ countNewMold + findList.
- Test: mốc `actual > plan` (đã ghi nhận trễ) → `late=0` + không tính khuôn chậm; mốc `actual null & plan<today` → `late=1` + tính chậm.

## B.2 FE — `MilestoneTimeline` 3 màu
- `Milestone` type đã có `late:boolean` + `actualDate:string|null`. Suy màu FE: **xanh lá `#27ae60`** khi `actualDate` (đã ghi nhận) · **đỏ `#c0392b`** khi `late` (BE) · **xanh dương** (brand-500) còn lại. (Thứ tự ưu tiên: actualDate → green; else late → red; else blue.)
- `MilestoneTimeline.vue`: helper `color(m)` trả token; áp cho chấm + code + text ngày. Thêm **legend nhỏ** 3 màu (Đúng tiến độ / Chậm / Kế hoạch).
- Test: mốc có actual (dù trễ) → xanh lá; mốc quá hạn chưa làm → đỏ; mốc tương lai → xanh dương.

## B — File đụng tới
BE: `CustomMoldMilestoneMapper.xml` (CASE late), `CustomMoldMapper.xml` (countNewMold + findList EXISTS), test (`MoldMilestoneControllerIntegrationTest`, `MoldControllerIntegrationTest`). FE: `features/mold-milestone/ui/MilestoneTimeline.vue` + spec.

---

## 2. Chẻ slice (cho writing-plans)
- **Plan A** (~3 task FE): NgStat + mode-by-result + nút tệp.
- **Plan B** (~2 task): BE late/dashboard + FE 3 màu timeline.
(2 plan → 2 branch → 2 PR; có thể làm song song vì độc lập.)

## 3. Testing
- **A**: mode `ng` ⟺ trial+NG (OK ẩn Mã lỗi/Nguyên nhân); NgStat total/done/pending đúng; nút tệp click mở input + upload chạy.
- **B**: BE late CASE (actual set→0, quá hạn chưa làm→1) + dashboard delayed đổi theo; FE 3 màu đúng ưu tiên.

## 4. Ngoài phạm vi
- Đổi `resolved_at`/logic condition (đã xong refine). Thống kê NG toàn khuôn (chỉ per-trial). Cột `defects` DB. Sửa/xóa dòng condition đã ghi.

## 5. Phụ thuộc
Cả 2 part dựng trên main đã merge #95/#97/#99 (trial conditions) + milestone S1–S4. Part A độc lập Part B — làm song song được.
