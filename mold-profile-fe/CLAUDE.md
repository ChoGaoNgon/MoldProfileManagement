# AI Development Standards

> Chi tiết mở rộng (Development Workflow, Reactivity, Composable/Adaptable, UI/UX, Design System, Enterprise/Table UX, Performance, Naming Conventions) đã tách sang [`docs/frontend-standards.md`](docs/frontend-standards.md). File này giữ luật cứng + checklist.

## Required Skills

For every frontend task, automatically evaluate and apply:

* ui-ux-pro-max
* vue-best-practices
* create-adaptable-composable
* vue-testing-best-practices
* vue-debug-guides

Before implementation:

1. Evaluate relevant skills.
2. Explain architecture decisions.
3. Design before coding.
4. Generate production-ready code.

Do not ignore installed skills.

---

# Tech Stack

Frontend:

* Vue 3
* TypeScript
* Vite
* Vue Router
* Pinia
* Nuxt UI
* Axios
* TanStack Query
* VeeValidate

Always generate code compatible with this stack.

---

# Vue Standards

Always use:

```vue
<script setup lang="ts">
```

Always use:

* Composition API
* TypeScript
* Composables

Never generate:

```ts
export default {}
```

unless explicitly requested.

Prefer:

* ref
* computed
* composables

Avoid unnecessary watch().

Prefer computed() whenever possible.

---

# Feature-Sliced Architecture

Use Feature-Sliced Design.

Structure:

```text
src/
├── app/
│   ├── router/
│   ├── providers/
│   └── layouts/
│
├── pages/
│
├── widgets/
│
├── features/
│
├── entities/
│
├── shared/
│   ├── api/
│   ├── components/
│   ├── composables/
│   ├── constants/
│   ├── types/
│   ├── validation/
│   └── utils/
│
└── assets/
```

Rules:

* Pages orchestrate features
* Widgets compose features
* Features contain business functionality
* Entities contain domain models
* Shared contains reusable code

---

# Cấu trúc hiện tại (ToolingHub, kể từ redesign 2026-07-06)

App đã redesign theo blueprint `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md` (EPIC GitHub #55, 5 slice #56–#60; xem [`docs/ROADMAP.md`](../docs/ROADMAP.md) ở root repo). Chi tiết nghiệp vụ: [`CONTEXT.md`](../CONTEXT.md).

**Layout:** không có sidebar. `widgets/app-header/AppHeader.vue` render **header 2 nhóm tab** (trái "Khuôn MP" 5 tab, phải "Khuôn mới" 2 tab — highlight vàng) dựa trên `TAB_GROUPS` (`shared/config/tokens.ts`, thay cho `NavItem`/`NAV_ITEMS` cũ). `app/layouts/DefaultLayout.vue` chỉ còn `AppHeader` + `<main>`, không còn `app-sidebar` (đã xóa thư mục).

**Responsive:** app đã responsive, ngưỡng desktop là `lg` (≥1024px) — dưới ngưỡng này là mobile. `shared/components/DataTable.vue` reflow sang card dưới `lg` (nhánh desktop `hidden lg:block` giữ nguyên code cũ); `AppHeader` đổi sang menu hamburger (dropdown từ `TAB_GROUPS`, có a11y) dưới `lg`, tab bar ngang giữ nguyên từ `lg` trở lên; `DashboardPage` (grid KPI `sm:grid-cols-3`, grid chart `lg:grid-cols-2`) và `MoldListPage` (toolbar `flex-wrap`, search `sm:w-64`) reflow 1 cột/full-width dưới các breakpoint tương ứng.

**Route (`app/router/index.ts`, 7 route nghiệp vụ + `access-denied`, guard `requiresAuth` giữ nguyên từ hệ cũ):**

| Name | Path | Nhóm | Trạng thái |
|---|---|---|---|
| `dashboard` | `/` | Khuôn MP | ✅ Dashboard v1 — `DashboardPage`; khối "Khuôn mới" đã có KPI thật (milestone plan slice 4: Tổng số/Đúng kế hoạch/Bị chậm + top NG + link danh sách chậm); khối "Khuôn MP" **đã có data thật** (Dashboard NG, EPIC #55 slice 4 #60 — khác "slice 4" của milestone plan): 3 `StatCard` (Tổng số/Khuôn NG/canRun-cannotRun) + 2 `NgBarChart` (Top 10 lỗi/khuôn), ô "Khuôn NG" bấm sang `/repair?status=open` |
| `mold-list` | `/molds` | Khuôn MP | ✅ Slice 1 (#57) — `MoldListPage` (`stage='production'`, title "Danh mục khuôn MP") |
| `maintenance` | `/maintenance` | Khuôn MP | ✅ Slice 3 (#59) — `MaintenanceListPage` (danh sách khuôn `stage='production'` đến hạn + modal chi tiết) |
| `repair` | `/repair` | Khuôn MP | ✅ Slice 2 (#58) — `RepairListPage` (`stage='production'`) |
| `location` | `/location` | Khuôn MP | ✅ Slice 1 (#57) — `LocationPage` |
| `dev-molds` | `/dev/molds` | Khuôn mới | ✅ Slice 1 (#57) — `MoldListPage` (`stage='develop'`, title "Danh mục khuôn mới"), dùng chung component với `mold-list` |
| `dev-problems` | `/dev/problems` | Khuôn mới | Placeholder — chờ thiết kế riêng (ngoài phạm vi v1) |

Không khai catch-all route — URL cũ (`/documents`, `/master`, `/molds/1`…) không match route nào (hành vi hiện tại giữ nguyên; cân nhắc thêm catch-all ở slice sau nếu cần).

**Features hiện còn** (feature khác đã gỡ khỏi `main`, xem bên dưới):

* `features/auth` — session SSO (`useAuthSession`), giữ nguyên vẹn cùng `app/stores/auth.ts` + `shared/api/httpClient.ts`.
* `features/mold-list` — bảng danh sách khuôn, dùng chung cho tab Khuôn MP + Khuôn mới (slice 1 #57). UI = `MoldListTable` (dựng trên `DataTable` design-system, `shared/components/DataTable.vue`), prop `variant: 'list' | 'location'` chọn bộ cột (8 cột danh sách cấu trúc — KHÔNG có cột trạng thái/giai đoạn; **giai đoạn (`stage`) hiển thị 1 lần dạng badge ở tiêu đề `MoldListPage`** vì danh sách đã lọc theo stage — hay 5 cột vị trí có `status` "Trạng thái"). Xuất Excel gọi thẳng endpoint BE `GET /molds/export` (cột cuối "Giai đoạn" = stage, khớp UI). Nhãn giai đoạn dùng chung `STAGE_LABEL` (FE) / `EMoldStage.getLabel()` (BE). **Ghi nhận shot khuôn (mới):** `MoldListTable` thêm cột hành động, nút **"Ghi nhận shot"** mỗi dòng, chỉ hiện khi `variant==='list' && stage==='production'` (Khuôn MP — KHÔNG hiện ở tab Khuôn mới); click emit `record-shot(moldId)` lên `MoldListPage`, KHÔNG tự gọi API (xem bullet `mold-shots` bên dưới). **Sửa chữa khuôn (mới #58):** cột hành động thêm nút thứ 2 **"Ghi nhận lỗi"**, gate riêng theo `row.stage==='production'` (KHÔNG qua prop `variant` như nút shot); click emit `record-repair(moldId, moldCode)` lên `MoldListPage` (xem bullet `repair` bên dưới), KHÔNG tự gọi API.
* `features/mold-form` — modal "Thêm khuôn mới"/"Sửa khuôn" (đã bỏ phần CAD). Slice 1: thêm field **Runner** + **Trạng thái** (`AppSelect`, map theo `EMoldStatus`/`entities/mold/model/moldStatus.ts`). **Thử khuôn NMD slice 1 (prefactor):** modal Sửa đã tab hóa qua `PageTabs` (`shared/components`) — 3 tab **Thông tin** (form gốc, `v-show` để giữ state), **Lịch sử thay đổi** (nhúng `MoldHistoryTimeline`/`mold-history`, dời từ trong form ra tab riêng), **Thử khuôn (NMD)** (placeholder, nghiệp vụ thật dựng ở slice 2/3); footer chỉ có nút Lưu ở tab Thông tin, tab khác chỉ có Đóng. Modal Thêm (create) vẫn giữ form 1 mạch, không có tab bar. **Thử khuôn NMD slice 2 (nghiệp vụ thật):** tab **Thử khuôn (NMD)** nay nhúng `MoldTrialTab`/`mold-trial` (xem bullet bên dưới) thay placeholder; modal nhận thêm prop `stage?: string` (truyền từ `MoldListPage` khi mở Sửa) để `MoldTrialTab` gate hiển thị 4 nút ghi nhận theo giai đoạn (`develop`/`handover`). **Milestone plan slice 1 (mới):** section "Kế hoạch" 2-field cũ (`planInspectDate`/`planMpDate`) đã **gỡ bỏ hoàn toàn** khỏi form + schema (`shared/validation/moldSchema.ts`) + `MoldDetail` — thay bằng section "Kế hoạch mốc thử khuôn" nhúng `MilestonePlanEditor`/`mold-milestone` (xem bullet bên dưới), hiện ở CẢ modal Thêm lẫn Sửa. **Ghi nhận shot khuôn (mới):** modal **Thêm** có thêm field "Số shot ban đầu" (`v-model="values.initialShots"`, cạnh field "Ngưỡng shot bảo trì"); modal **Sửa** hiện khối shot **read-only** (Tổng shot · Shot sau bảo dưỡng/ngưỡng, tô đỏ — `border-error`/`text-error` — khi `shotsAfterMaint ≥ maintShotThreshold`), đọc trực tiếp từ `moldDetail` (BE) vì `totalShots`/`shotsAfterMaint` không có key tương ứng trong `MoldFormState`/schema, KHÔNG sửa tay được. `initialShots` chỉ có ý nghĩa lúc TẠO — `moldFormApi.updateMold` nhận `Omit<MoldFormValues, 'initialShots'>` và `useMoldForm` tự strip field này khỏi payload Sửa (`MoldUpdateRequest` BE không có field shot).
* `features/mold-history` — **(mới, slice 1 #57)** xem lịch sử thay đổi khuôn (`MoldHistoryTimeline`), gọi `GET /molds/{id}/activities`; dùng `entities/activity` (kiểu `ActivityLogItem` + parse `detail` JSON) cho model timeline. Hiện chỉ nhúng trong modal Sửa của `mold-form`. **Ghi nhận shot khuôn (mới):** `MoldHistoryTimeline` nhận diện event shot qua key `shots` (number) trong `detail` JSON — field không tồn tại ở diff khuôn thường (`MoldDiff.TRACKED`) — và render **riêng dòng** "Ghi nhận shot: ±N (ngày dd-mm)" + Tổng/Sau BD trước→sau + ghi chú, thay vì liệt kê field-by-field như UPDATE thường. **Sửa chữa khuôn (mới #58):** nhận diện qua `a.entityType==='MOLD_REPAIR'` (khác `entityType` `'MOLD'`/`'MOLD_PRODUCT'`/`'MOLD_TRIAL'` hiện có) — marker đổi từ dot trơn sang icon riêng (`AppIcon name="build"`, viền tím `#6b6fbf`), phần nội dung chỉ hiện icon + `summary` (KHÔNG liệt kê field-by-field vì `detail` của MOLD_REPAIR là JSON tay, không phải dạng diff `{field:{from,to}}`).
* `features/mold-trial` — **(mới, slice 2, thử khuôn NMD)** ghi nhận + xem lịch sử thử khuôn trong tab "Thử khuôn (NMD)" của modal Sửa. `api/moldTrialApi.ts`: `fetchTrials(moldId)`, `recordTrial(moldId, FormData)` (multipart nhiều file — truyền thẳng `FormData`; **`httpClient` interceptor GỠ header `Content-Type: application/json` mặc định khi body là `FormData`** để trình duyệt tự set `multipart/form-data; boundary=...`. KHÔNG tự set Content-Type ở API module. Bài học: axios KHÔNG tự override default json Content-Type cho FormData → nếu giữ, request multipart bị gửi dưới dạng json → BE `consumes=multipart/form-data` trả 500 "Content-Type not supported"), `fetchTrialFileBlob(fileId)`. `model/useMoldTrials.ts` (TanStack Query, key `['mold-trials', moldId]`; mutation ghi nhận invalidate cả `mold-trials` lẫn `mold-activities`). UI: `MoldTrialTab` (4 nút loại bước — nhận bàn giao/thử khuôn/gửi sửa/sửa xong — chỉ hiện khi `stage` develop/handover) + `TrialTimeline` (mốc T{n} + badge OK/NG) + `TrialRecordModal` (multi-upload có preview) + `TrialFileThumb` (ảnh: fetch-blob→objectURL→lightbox; file khác: chip tải). Dùng `entities/trial` (`MoldTrial`/`TrialFile`/`TrialType`/`TrialResult`/`TrialCondition`, `TRIAL_TYPE_LABEL`, `trialResultToBadgeCode`) cho model. **Milestone plan slice 2 (link trial→mốc):** `MoldTrialTab` gọi thêm `useMoldMilestones`/`mold-milestone` để lấy danh sách mốc của khuôn, truyền prop `milestones` xuống `TrialRecordModal`; modal thêm dropdown optional "Ứng với mốc" (`AppSelect`, chỉ hiện khi khuôn có mốc; item đầu `'' = "Không gắn mốc"`) và append `milestoneId` vào `FormData` khi ghi nhận nếu có chọn. `useMoldTrials` mutation `record` invalidate thêm `['mold-milestones', moldId]` (BE set actual mốc khi ghi nhận có `milestoneId` — timeline mốc cần refresh theo). **Milestone plan slice 3 (timeline ngang):** `MoldTrialTab` nhúng thêm `MilestoneTimeline`/`mold-milestone` (đã import sẵn từ slice 2), render NGAY TRÊN `TrialTimeline` trong cùng `<div class="flex flex-col gap-4">` — dùng lại `milestones` đã fetch, KHÔNG gọi thêm API. **Ghi nhận hiện trạng thử khuôn (slice 1 mới):** `TrialRecordModal` nhúng thêm `ConditionEditor` (`ui/ConditionEditor.vue`) ngay dưới field "Ứng với mốc" — bảng động cho nhập nhiều dòng hiện trạng (Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + nhiều ảnh/dòng, preview cục bộ qua `objectURL`), nút "＋ Thêm hiện trạng" append 1 dòng rỗng vào `defineModel<ConditionRow[]>`. Khi submit, modal tự build `FormData`: `conditions` = `JSON.stringify` mảng `{category,description,errorCode,cause,fileCount}` (`fileCount` = số ảnh của dòng đó), `conditionFiles` append **phẳng** toàn bộ ảnh theo đúng thứ tự dòng (BE dựa `fileCount` để chia lại — xem `mold-profile-be/CLAUDE.md`). `TrialTimeline` render thêm `ConditionTable` (`ui/ConditionTable.vue` — Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + `TrialCondFileThumb` cho từng ảnh, cùng cơ chế fetch-blob→objectURL→lightbox như `TrialFileThumb` cũ, gọi `fetchTrialCondFileBlob(fileId)` mới thêm trong `api/moldTrialApi.ts`). Model đọc dùng thêm `TrialCondition` (`entities/trial`: `id/seq/category/description/errorCode/cause/resolved/files`). **Toggle "đã giải quyết" (slice 2):** cột cuối `ConditionTable` đổi từ badge text sang `AppCheckbox` (đọc `c.resolved`, KHÔNG `v-model` lên prop read-only — dùng `:model-value` + `@update:model-value` để emit) theo pattern **Events Up**: `ConditionTable` emit `toggle-resolved({conditionId, resolved, resolvedAt})` (component thuần UI, không tự gọi API) → `TrialTimeline` re-emit nguyên văn lên `MoldTrialTab` → `MoldTrialTab.onToggleResolved` gọi `useMoldTrials().toggleResolved(conditionId, resolved, resolvedAt)` (try/catch, lỗi chỉ toast "Cập nhật thất bại", KHÔNG chặn UI). `api/moldTrialApi.ts` thêm `patchConditionResolved(conditionId, resolved, resolvedAt)` (PATCH `/mold-trial-conditions/{id}` body `{resolved, resolvedAt}`); `useMoldTrials` thêm mutation `resolveCondition` (`onSuccess` invalidate `['mold-trials', moldId]` — bảng phản ánh giá trị mới ngay, không optimistic update) trả thêm `toggleResolved`/`isResolving`. **Cải tiến bảng hiện trạng (mới, HOÀN TẤT feature):** bảng hiện trạng nay khác nhau **theo type** — `ConditionEditor` (modal ghi nhận) và `ConditionTable` (hiển thị timeline) cùng thêm prop `mode?: 'basic' | 'ng'` (default `'ng'`): **basic** (`receive`) chỉ 4 cột/field Hạng mục·Mô tả·(Mô tả thực tế)·Hình ảnh — ẩn Mã lỗi/Nguyên nhân; **ng** (`trial`) đủ 7 cột + checkbox "Tình hình giải quyết" + ngày xử lý; **send**/**fixed** không hiện `ConditionEditor` (`TrialRecordModal` bọc `v-if="isReceive || isTrial"`, `:mode="isTrial && result === 'NG' ? 'ng' : 'basic'"` — mode `ng` chỉ khi trial **và** kết quả NG; trial OK dùng `basic` như receive, không có vấn đề NG cần theo dõi). **Bỏ hẳn** ô "Các lỗi NG" (`defects` textarea + `fd.append('defects',...)`) khỏi `TrialRecordModal` khi ghi nhận trial — thay bằng bảng hiện trạng NG qua `ConditionEditor mode="ng"`; cột `mold_trials.defects` DB **giữ nguyên** nên `TrialTimeline` vẫn hiện `defects` của các trial ghi nhận trước đây (dữ liệu cũ). `ConditionTable` cột cuối (mode `ng`, khi `c.resolved`) hiện thêm `AppInput type="date"` chọn/sửa ngày xử lý (`c.resolvedAt`, mặc định hôm nay nếu chưa có) — đổi ngày cũng emit `toggle-resolved` với `resolved:true` + `resolvedAt` mới. `TrialTimeline` với mỗi trial `type='trial'` **và** `result==='NG'` có `conditions` hiện thêm `NgStat` (`ui/NgStat.vue`, 3 ô số Vấn đề/Đã đóng/Chờ xử lý tính từ `conditions` ngay trên FE, KHÔNG gọi API riêng — thay cho dòng "% giải quyết" trước đây) phía trên `ConditionTable`; `ConditionTable` ở đây cũng chỉ nhận `mode="ng"` khi `t.type==='trial' && t.result==='NG'` (trial OK → `mode="basic"`, 4 cột, không cột "Tình hình giải quyết"). Nút chọn tệp per-dòng của `ConditionEditor` (và khối đính kèm chung của `TrialRecordModal`) ẩn `<input type=file>` trần, bọc trong `<label>` nút viền có `AppIcon name="upload_file"` + text "Thêm ảnh/tài liệu" (input thật `class="hidden"`, click `<label>` kích hoạt file picker mặc định của trình duyệt). **Bàn giao khuôn mới → MP (mới):** `MoldTrialTab` thêm nút **"Bàn giao"** (hiện khi `stage==='develop' && !hasHandover`, nằm cùng dải nút ghi nhận vì `canHandover ⟹ canRecord`) mở `HandoverModal`/`mold-handover` (xem bullet riêng bên dưới); bàn giao xong BE đổi `stage` sang `production` nên nút tự ẩn sau khi `['molds']` invalidate.
* `features/mold-milestone` — **(mới, milestone plan slice 1)** editor lịch mốc kế hoạch thử khuôn (T0/T1/T2/LPP/EVT… — mốc cấu hình tùy khuôn, KHÔNG cố định), nhúng trong `mold-form` thay section "Kế hoạch" 2-field cũ. `api/moldMilestoneApi.ts`: `fetchMilestones(moldId)` (GET), `saveMilestones(moldId, list)` (PUT bulk upsert theo `code`, ghi đè toàn bộ). `model/useMoldMilestones.ts` (TanStack Query, key `['mold-milestones', moldId]`, nhận `moldId` dạng `MaybeRefOrGetter`; mutation save invalidate lại key). UI `MilestonePlanEditor` — danh sách dòng động (mã/tên/ngày kế hoạch) + nút thêm/xóa dòng, `v-model` mảng `MilestoneInput` cục bộ trong form (KHÔNG gọi API mỗi lần sửa dòng). `MoldFormModal` preload mốc hiện có khi mở Sửa (`onMounted` gọi `fetchMilestones`), rồi `saveMilestones` **sau khi** lưu khuôn thành công (áp dụng cả create lẫn edit) — lỗi lưu mốc chỉ toast warning, KHÔNG chặn luồng lưu khuôn. Model `entities/milestone`: `Milestone` (đọc, có `actualDate`/`trialId`/`late` — 2 cột đầu **chưa dùng ở S1**, luôn null; `late` suy runtime từ BE) và `MilestoneInput` (ghi, chỉ `code`/`label`/`planDate`). **Milestone plan slice 3 (timeline ngang):** thêm UI `MilestoneTimeline` — timeline ngang hiển thị từng mốc (mã, chấm nối đường ngang, ngày Kế hoạch/Thực tế `dd-mm` local giờ VN, cuộn ngang khi nhiều mốc), **3 màu theo trạng thái** (helper `dotColor(m)`, ưu tiên): **xanh lá `#27ae60`** khi `m.actualDate` có (đã ghi nhận thực tế → đúng tiến độ, dù trễ hơn plan) → **đỏ `#c0392b`** khi `m.late` (BE = chưa ghi nhận + quá hạn) → **xanh dương `bg-brand-500`** còn lại (kế hoạch); có **legend** 3 màu (Đúng tiến độ/Chậm/Kế hoạch). `late` đọc thẳng từ BE (KHÔNG tính lại), riêng nhánh xanh lá suy từ `actualDate` ở FE. empty state "Chưa có kế hoạch mốc.", loading state "Đang tải…". Nhúng trong `MoldTrialTab`/`mold-trial` (xem bullet bên dưới), NGAY TRÊN `TrialTimeline`.
* `features/mold-handover` — **(mới, bàn giao khuôn mới → MP)** ghi nhận bàn giao khuôn từ giai đoạn `develop` sang sản xuất, dùng trong tab "Thử khuôn (NMD)" của modal Sửa (xem nút "Bàn giao" ở bullet `mold-trial` trên). `api/moldHandoverApi.ts`: `fetchHandover(moldId)` (GET, trả `MoldHandover | null`), `postHandover(moldId, FormData)` (multipart `handoverDate`/`receiver`/`note`/`files`, cùng pattern gỡ `Content-Type` như `mold-trial`), `fetchHandoverFileBlob(fileId)`. `model/useMoldHandover.ts` (TanStack Query, key `['mold-handover', moldId]`; mutation `submit` `onSuccess` invalidate `mold-handover`, `molds` (BE đổi `stage` → danh sách khuôn phải refresh ngay) và `mold-trials` (hồ sơ bàn giao hiển thị cùng tab lịch sử thử khuôn)). UI: `HandoverModal` (form ngày/người nhận/ghi chú/đính kèm file có icon, cùng pattern khối đính kèm với `TrialRecordModal`) + `HandoverCard` (thẻ "Đã bàn giao" hiển thị khi đã có hồ sơ, render `HandoverFileThumb` cho từng file — cùng cơ chế fetch-blob→objectURL→lightbox với `TrialFileThumb`). Model `entities/handover`: `MoldHandover` (`id/handoverDate/receiver/note/files`, tái dùng kiểu `TrialFile` cho file đính kèm).
* `features/maintenance` — **(mới, ToolingHub slice 3 #59, HOÀN TẤT feature)** màn Bảo dưỡng cho route `maintenance`, đứng độc lập (KHÔNG nhúng trong `mold-form` như `mold-trial`/`mold-milestone`). `api/maintenanceApi.ts`: `fetchDue()` (GET `/molds/maintenance/due` → `{due, count}`), `fetchReferences()` (GET `/maintenance/references`), `startMaintenance(moldId)`/`completeMaintenance(recordId, body)` (POST), `fetchMoldMaintenance(moldId)` (GET `/molds/{id}/maintenance`). `model/useMaintenanceDue.ts` (TanStack Query, key `['maintenance-due']`, trả `{due, count, isLoading}`), `model/useMaintenanceReferences.ts` (key `['maintenance-references']`), `model/useMaintenance.ts` (nhận `moldId` dạng `MaybeRefOrGetter`, query `record` qua `fetchMoldMaintenance` + mutation `start`/`complete`, `onSuccess` invalidate `['maintenance-due']` và `['mold-maintenance', moldId]`). UI: `MaintenanceListPage.vue` (`DataTable` — cột Mã/Tên/Tổng shot/Shot sau BD/Ngày BD cuối/Quá hạn (đỏ khi `overdueDays>0`, nhãn "Quá N ngày"/"Còn N ngày")/badge lý do (`StatusBadge` "Quá shot"/"Quá ngày")/badge "Đang bảo dưỡng" khi `inProgress`; click dòng mở `MaintenanceDetailModal`) + `MaintenanceDetailModal.vue` (`ModalShell` — mục Hướng dẫn/Lưu ý đọc từ `references.guides`/`references.notes` (read-only), **Check sheet** dựng từ `references.checkItems` (mỗi dòng Hạng mục/Nội dung cố định + `AppSelect` chọn Đạt\|Theo dõi, mặc định Đạt, reset lại mỗi lần mở modal qua `watch([open, checkItems])`) + textarea ghi chú; nút **"Bắt đầu bảo dưỡng"** hiện khi chưa có record `in_progress`/`completed` đang xem, nút **"Hoàn tất"** hiện khi `record.status==='in_progress'`; record `completed` → check sheet chuyển read-only hiện `overallResult`/`note` đã lưu, KHÔNG cho sửa lại lịch sử). Model `entities/maintenance`: `DueMold`/`CheckResult`/`MaintenanceRecord`/`MaintenanceReferenceItem`/`MaintenanceReferences` (khớp camelCase response BE).
* `features/mold-shots` — **(mới, ghi nhận shot khuôn, HOÀN TẤT feature)** ghi nhận shot chạy sản xuất cho khuôn MP (`stage==='production'`), gọi trực tiếp từ bảng danh sách (`mold-list`), KHÔNG nhúng trong `mold-form` như `mold-trial`/`mold-milestone`. `api/moldShotApi.ts`: `recordShot(moldId, body)` (POST `/molds/{id}/shots`, body `{shotDate, shots, note}` — `shots` **cho phép ÂM** để điều chỉnh giảm, khớp BE `RecordShotRequest`). `model/useMoldShots.ts` (TanStack Query mutation, nhận `moldId` dạng `MaybeRefOrGetter`; `onSuccess` invalidate `['molds']` + `['maintenance-due']` (danh sách khuôn + màn Bảo dưỡng đọc `totalShots`/`shotsAfterMaint`) + `['mold-activities', moldId]` (ghi nhận shot cũng publish `MoldActivityEvent`, cần refresh nhật ký trong modal Sửa)). UI `ShotRecordModal` (form Ngày/Số shot — placeholder "Nhập số âm để điều chỉnh giảm"/Ghi chú). Wiring ở `pages/MoldListPage.vue`: bắt `record-shot` emit từ `MoldListTable` → mở `ShotRecordModal` → submit gọi `useMoldShots().record` → toast "Đã ghi nhận shot" + đóng modal.
* `features/repair` — **(mới, ToolingHub slice 2 #58, HOÀN TẤT feature)** màn Sửa chữa cho route `repair`, đứng độc lập (KHÔNG nhúng trong `mold-form`), + modal "Ghi nhận lỗi" mở thẳng từ `mold-list`. `api/repairApi.ts`: `fetchRepairs(params)` (GET `/repairs`, phân trang + filter `status`/`keyword`), `fetchRepair(id)` (GET `/repairs/{id}`), `fetchDefectTypes()` (GET `/defect-types`), `createRepair(moldId, FormData)` (POST `/molds/{id}/repairs`, multipart — cùng pattern gỡ `Content-Type` như `mold-trial`/`mold-handover`), `updateRepair(id, body)` (PUT, **selective ở BE** — gửi `null` GIỮ giá trị cũ, muốn xoá `cause`/`solution`/`plan` phải gửi chuỗi rỗng), `startRepair(id, body)`/`completeRepair(id, body)` (POST), `repairFileUrl(id, fileId)`/`fetchRepairFileBlob(id, fileId)` (GET `/repairs/{id}/files/{fileId}`, cùng cơ chế fetch-blob→objectURL với `mold-trial`). `model/useRepairs.ts` (TanStack Query, key `['repairs', params]`, nhận filter dạng `MaybeRefOrGetter`, `placeholderData: keepPreviousData`), `model/useRepair.ts` (key `['repair', id]`, `id` optional; 4 mutation tạo/sửa/bắt đầu/hoàn tất — mọi mutation invalidate `['repairs']` + `['molds']` (tạo/hoàn tất đổi `molds.status`), thao tác trên phiếu cụ thể invalidate thêm `['repair', id]` + `['mold-activities', moldId]`), `model/useDefectTypes.ts` (key `['defect-types']`, `staleTime` dài — danh mục gần như không đổi). UI: `RepairListPage.vue` (route `/repair`, `DataTable` — cột mã/tên khuôn, loại lỗi, `issue`, badge trạng thái, ngày ghi nhận; filter status/keyword; click dòng mở `RepairDetailModal`) + `RepairFormModal.vue` (form ghi nhận lỗi mới — dùng chung cho modal mở từ `mold-list` **và** sửa phiếu từ `RepairListPage`, ẩn field "Ngày ghi nhận" khi ở chế độ sửa) + `RepairDetailModal.vue` (chi tiết phiếu + gallery ảnh lỗi (`RepairFileThumb`, fetch-blob→objectURL→lightbox) + nút Bắt đầu/Hoàn tất theo `status`). Model `entities/repair`: `Repair`/`RepairDetail`/`RepairFileItem`/`DefectType`/`RepairStatus` (`'open'|'in_progress'|'done'`, khớp DB-code `repairs.status`). Wiring nút **"Ghi nhận lỗi"** ở `pages/MoldListPage.vue`: bắt `record-repair` emit từ `MoldListTable` → mở `RepairFormModal` → submit gọi `useRepair().createRepair` → toast + đóng modal (xem bullet `mold-list` ở trên). **Drill-down từ Dashboard NG (mới, #60):** `RepairListPage` đọc `useRoute().query.status` lúc khởi tạo `statusFilter` — whitelist `['open','in_progress','done']`, giá trị lạ/không có → filter "Tất cả" (`''`, hành vi cũ) — phục vụ ô "Khuôn NG" trên `DashboardPage` bọc `router-link` sang `{name:'repair', query:{status:'open'}}`.
* `features/mold-products` — chip mã sản phẩm (`ProductChips`), dùng trong `mold-form`.
* `features/mold-summary` — **(mới, Dashboard v1, HOÀN TẤT — Dashboard NG #60 đã lấp đủ 2 khối)** đếm khuôn cho route `dashboard`. `api/moldSummaryApi.ts` gọi `GET /molds/summary` (khối "Khuôn mới") **và** `GET /molds/ng-kpi` (khối "Khuôn MP", mới #60); `model/useMoldSummary.ts` (TanStack Query, key `['mold-summary']`) trả `{total, byStage, byStatus}`. **Milestone plan slice 4 (khối "Khuôn mới" hết placeholder):** thêm `api/newMoldKpiApi.ts` (`fetchNewMoldKpi()` → `GET /molds/new-mold-kpi`) + `model/useNewMoldKpi.ts` (TanStack Query, key `['new-mold-kpi']`) trả `NewMoldKpi` (`entities/mold/model/newMoldKpi.ts`: `{total, onTime, delayed, topNgTrials}`, `delayed` = số khuôn mới có mốc đỏ — xem BE); 2 UI `ui/NgTrialBarList.vue` (top khuôn hay NG, chart CSS tái dùng `shared/components/BarChart.vue` `horizontal` màu đỏ `#c0392b`) và `ui/DelayListLink.vue` (số khuôn bị chậm + `router-link` sang route `dev-molds` kèm query `delayed=1`). **Dashboard NG (mới, #60 — khối "Khuôn MP" hết placeholder):** thêm `model/useNgKpi.ts` (TanStack Query, key `['ng-kpi']`, gọi `fetchNgKpi`) trả `NgKpi` (`entities/mold/model/ngKpi.ts`: `{total, ngMolds, ngRate, canRun, cannotRun, topDefects, topMolds}`) + UI `ui/NgBarChart.vue` (khung trắng viền `#d4d6ce` + title/sub, cột đứng — **khác** `NgTrialBarList` là horizontal/đỏ — `items.length ? BarChart màu #7a9e6e : "Chưa có dữ liệu"`). `ui/ChartPlaceholder.vue` placeholder cũ của khối "Khuôn MP" **đã bị xoá** (thay hẳn bằng `NgBarChart`, không còn nơi nào import).

**Trang** (slice 1 #57, dùng chung 1 component cho 2 route): `pages/MoldListPage.vue` nhận prop `stage`/`title`, được route `mold-list` (`stage='production'`, "Danh mục khuôn MP") và `dev-molds` (`stage='develop'`, "Danh mục khuôn mới") tái sử dụng. **Milestone plan slice 4 (mới):** thêm toggle `AppCheckbox` "Chỉ hiện bị chậm" (biến `delayedOnly`, khởi tạo từ `route.query.delayed === '1'`) — bật/tắt ghi `delayed=1`/xóa vào query string qua `router.replace`, truyền xuống `GET /molds?delayed=1` (lọc theo mốc đỏ, xem BE); component dùng chung nên toggle hiện ở CẢ 2 route (`mold-list` lẫn `dev-molds`), dù nghiệp vụ mốc chỉ có ý nghĩa với khuôn mới. `pages/LocationPage.vue` cho route `location` (dùng `MoldListTable variant='location'`). `pages/DashboardPage.vue` **(Dashboard v1, HOÀN TẤT — cả 2 khối đã có data thật)** cho route `dashboard` — 2 khối "Khuôn MP"/"Khuôn mới" theo prototype, dùng `StatCard` (`shared/components`, thêm prop `sub` = nhãn phụ tiếng Anh). Khối **"Khuôn mới"** **(milestone plan slice 4)** đổ 4 ô thật từ `useNewMoldKpi`/`mold-summary`: `StatCard` Tổng số/Đúng kế hoạch/Bị chậm (`total`/`onTime`/`delayed`) + `NgTrialBarList` (top khuôn NG) + `DelayListLink` (số bị chậm, link sang `dev-molds?delayed=1`). Khối **"Khuôn MP"** **(mới, Dashboard NG #60)** đổ 3 `StatCard` (Tổng số/Khuôn NG/canRun-cannotRun) từ `useNgKpi`/`mold-summary` + 2 `NgBarChart` (Top 10 danh mục lỗi/khuôn hay lỗi); ô "Khuôn NG" bọc `router-link` tới `{name:'repair', query:{status:'open'}}` (xem `RepairListPage` ở bullet `repair` trên). `WarningBox` lỗi top-level hiện khi **`useMoldSummary().isError` HOẶC `useNgKpi().isError`** (đặt tên `isNgError` để phân biệt) — lỗi API nào cũng phải thấy banner.

**Đã gỡ khỏi `main`** (slice 0, còn nguyên ở branch `legacy/mold-profile-v1`, KHÔNG import lại):

* Pages: `DashboardPage`, `MoldListPage`, `MoldDetailPage`, `MaintenancePage`, `DocumentsPage`, `ActivityPage`, `PermissionsPage`, `MasterDataPage`, `BatchPage`, `DesignReferencePage` (giữ `AccessDeniedPage`, thêm `PlaceholderPage` dùng chung cho 7 route trên).
* Features: `documents`, `master-data`, `mold-activity`, `mold-cad`, `mold-detail`.
* `widgets/app-sidebar` + `NavItem`/`NAV_ITEMS` cũ trong `tokens.ts`.
* `shared/mocks/` + `shared/types/{document.ts,activity.ts}` (mồ côi sau khi gỡ mocks/DesignReferencePage).

---

# Component Architecture

One component = one responsibility.

Design component boundaries before coding.

Target:

* Components < 300 lines
* Functions < 50 lines
* Composables < 150 lines

Avoid God Components.

If complexity grows:

* Extract composables
* Extract child components

---

# Data Flow

Follow:

Props Down
Events Up

Prefer explicit props and emits.

Avoid deep prop drilling.

Use provide/inject only for shared context.

---

# TypeScript Standards

Assume:

```json
{
  "strict": true
}
```

Rules:

* Never use any
* Never disable TypeScript checks
* Explicit return types for exported functions
* Strongly typed props
* Strongly typed emits
* Strongly typed API responses

Prefer `interface` for DTOs; `type` for unions.

```ts
// Bad
const data: any = response.data
// Good
const data: MoldDto = response.data
```

---

# API Layer

Never call Axios directly in components.

Create dedicated API modules.

Example:

```text
features/mold/api/moldApi.ts
```

Pattern:

```ts
export const moldApi = {
  getList,
  getDetail,
  create,
  update,
  delete
}
```

Components must never import Axios.

---

# Server State

Use TanStack Query.

Use `useQuery()` / `useMutation()` for all server data (Mold List, Mold Detail, Maintenance History, Reports…).

Use `queryClient.invalidateQueries()` after mutations.

Do not store server state in Pinia.

---

# Client State

Use Pinia only for:

* Authentication
* Current User
* Permissions
* Theme
* Application Settings

Do not use Pinia for API data (no `moldStore.ts`/`maintenanceStore.ts` chứa data fetch về).

---

# Forms

Use VeeValidate; prefer Zod or Yup for schema.

Validation rules must be reusable. Avoid manual validation logic inside components.

Requirements: inline validation · submit loading state · clear error messages.

> **Lưu ý (zod v4):** `@vee-validate/zod` hiện **xung đột peer-dep với zod v4** (chưa cài được). Pattern đang dùng: giữ schema Zod tái dùng ở `shared/validation/`, validate bằng `schema.safeParse()` trong **composable** (vd `features/mold-form/model/useMoldForm.ts`) — KHÔNG để logic validate trong component. Khi adapter hỗ trợ zod v4, có thể chuyển sang `toTypedSchema` của VeeValidate.

---

# Routing

Use Vue Router. Requirements: named routes · lazy-loaded pages · route meta.

```ts
meta: { requiresAuth: true }
```

---

# Nuxt UI

Prefer Nuxt UI components first. Do not reinvent components already available in Nuxt UI.

Requirements: responsive · accessible · consistent spacing · consistent sizing. Avoid custom components unless necessary.

---

# Accessibility

All UI must support: keyboard navigation · semantic HTML · form labels · loading states · empty states · error states.

Accessibility is mandatory.

---

# Error Handling

Never ignore errors. Always: handle API errors · provide user feedback · log unexpected failures.

```ts
// Bad
catch (e) {}
```

---

# Testing

Follow vue-testing-best-practices. Use Vitest + Vue Test Utils.

Test: composables · business logic · form validation · component contracts. Avoid implementation-detail testing.

---

# Decision Priority

When multiple skills provide guidance:

1. Project Architecture Rules
2. Vue Best Practices
3. Adaptable Composables
4. UI/UX Standards
5. Personal Preferences

If conflicts occur:

* Maintainability over cleverness
* Accessibility over visual aesthetics
* Architecture over convenience

---

# Code Generation Requirements

Every generated solution must:

1. Use Vue 3 Composition API.
2. Use script setup.
3. Use strict TypeScript.
4. Follow Feature-Sliced Design.
5. Use composables for business logic.
6. Use Axios API layer.
7. Use TanStack Query for server state.
8. Use Pinia only for client state.
9. Use VeeValidate for forms.
10. Prefer Nuxt UI components.
11. Follow vuejs-ai skills.
12. Apply ui-ux-pro-max recommendations.
13. Be production-ready.
14. Never use any.
15. Never call Axios in components.
16. Never store server state in Pinia.

---

# Logging

Dùng logger có sẵn: `import { createLogger } from '@/shared/utils/logger'` → `const log = createLogger('<scope>')`. KHÔNG gọi `console.*` trực tiếp. Mức log gated theo `VITE_LOG_LEVEL` (dev=debug, prod=warn). Tuân thủ "Nguyên tắc chung" + "Correlation" + "Review Checklist" ở root CLAUDE.md (gồm cả luật KHÔNG log dữ liệu nhạy cảm).

## Log bắt buộc

- API request thất bại (đã có sẵn ở interceptor `httpClient`, scope `http`).
- Runtime exception (đã có `app.config.errorHandler` + Vue Query `onError`, scope `app`).
- Hành động người dùng quan trọng: submit form, checkout, upload file, login/logout.

## Cấu trúc log sự kiện

Khi log user action / business event, kèm context: `timestamp` (logger tự thêm), `page/screen`, `userId` (nếu có), `eventName`, `metadata`.

```ts
const log = createLogger('mold-list')
log.info('submitFilter', { page: 'MoldListPage', userId, filters })
```

## Error tracking

- Mọi uncaught exception nên được gửi về hệ thống monitoring (Sentry hoặc tương đương); log kèm: route hiện tại, browser/device, `requestId` nếu có.

> **Trạng thái hiện tại:** `X-Request-Id` **đã wire** — `shared/api/httpClient.ts` sinh id mỗi request (`crypto.randomUUID()`), gắn header (BE đọc vào MDC `x-trace-id`) và log kèm `[req=...]`. **Chưa wire:** transport **Sentry/remote** và **structured fields** chuẩn hóa (page/userId/eventName/metadata) — bổ sung sau trong `shared/utils/logger.ts`.
