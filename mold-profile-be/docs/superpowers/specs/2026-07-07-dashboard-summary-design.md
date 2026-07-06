# Dashboard v1 — Thống kê đếm khuôn (Màn Tổng hợp) — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-07. Task incremental thuộc EPIC #55 (màn Tổng hợp / route `dashboard`). Fullstack nhẹ. Là **bản v1** của Dashboard: dựng khung 2 khối bám prototype + endpoint đếm khuôn; phần NG/lỗi/thử khuôn để placeholder "Chưa có dữ liệu", sẽ bồi khi có data (slice #60 Dashboard NG đầy đủ).

## 1. Bối cảnh & phát hiện

Route `/` (name `dashboard`, "Màn hình tổng") đang là `PlaceholderPage`. Prototype `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` (blob dòng 183) có màn Tổng hợp gồm **2 khối** (Khuôn MP + Khuôn mới), mỗi khối = 1 hàng KPI (3 thẻ) + 1 hàng biểu đồ (2 chart top-10). **Phần lớn số liệu prototype là NG/lỗi/thử khuôn** — domain đã gỡ khi redesign, **chưa có data**. Chỉ **số đếm khuôn** (theo `stage`) là tính được ngay từ slice 1 (`molds.stage` + `EMoldStatus`).

## 2. Quyết định đã chốt (KHÔNG hỏi lại)

| # | Quyết định |
|---|---|
| 1 | **Layout B — dựng đủ khung 2 khối như prototype** (3 KPI + 2 chart mỗi khối). Thẻ/chart chưa có data hiển thị **"—"** (KPI) / **"Chưa có dữ liệu"** (chart). KHÔNG bịa số. |
| 2 | Số đếm lấy từ **endpoint BE `GET /molds/summary`** (không dùng mẹo list `pageSize=1`). Trả gộp `total` + `byStage` + `byStatus` trong 1 call (mở rộng cho #60). |
| 3 | Chart chưa dùng `BarChart` — để **box placeholder**; khi #60 có data lỗi/thử khuôn thì thay placeholder bằng `BarChart` thật. |
| 4 | Thẻ ghép 2 số của prototype (NG chạy/không chạy, Tổng+Tỉ lệ) — v1 giữ đúng **lưới 3 thẻ/khối** nhưng thẻ no-data chỉ "—"; cấu trúc 2 số dựng ở #60 khi có data. |
| 5 | `StatCard` mở rộng thêm prop **`sub?: string`** (nhãn tiếng Anh nhỏ, khớp prototype "Total tooling"...) — additive, không phá consumer cũ. |

## 3. Backend — endpoint `GET /molds/summary`

### 3.1 Response `MoldSummaryResponse`
`dto/.../mold/response/MoldSummaryResponse.java` (extends `RESPONSE`), field `data`:
```json
{ "data": {
    "total": 280,
    "byStage":  { "develop": 32, "handover": 0, "production": 248, "maintenance": 0, "storage": 0 },
    "byStatus": { "active": 250, "maintenance": 12, "repair": 10, "stopped": 8 }
}}
```
- `total` = tổng khuôn active (`del_flag=0`).
- `byStage` = map đếm theo `molds.stage` — **đủ 5 key `EMoldStage`** (key thiếu trong DB điền 0).
- `byStatus` = map đếm theo `molds.status` — **đủ 4 key `EMoldStatus`** (key thiếu điền 0; giá trị status lạ/không thuộc enum bỏ qua khỏi map để không sinh key rác).
- Dashboard v1 dùng `byStage.production` (Khuôn MP) + `byStage.develop` (Khuôn mới). `total`/`byStatus` để sẵn cho #60.

### 3.2 Query (không N+1)
`CustomMoldMapper` (đã có, extends generated `MoldMapper`) thêm 2 method GROUP BY, trả projection `MoldCountByKey{ String key; Long count }` (mới, ở `entity/projection/`):
- `countByStage()` → `SELECT stage AS key, COUNT(*) AS count FROM molds WHERE del_flag=0 GROUP BY stage`.
- `countByStatus()` → `SELECT status AS key, COUNT(*) AS count FROM molds WHERE del_flag=0 AND status IS NOT NULL GROUP BY status`.
- `del_flag=0` literal trong SQL XML — nhất quán `CustomMoldMapper.xml` sẵn có.

### 3.3 Service `MoldService.getSummary()`
- `getSummary()` → `MoldSummaryResponse`. Gọi 2 query, gộp `List<MoldCountByKey>` thành map; enum-fill: khởi tạo map với mọi key enum = 0 rồi ghi đè theo kết quả; `byStatus` chỉ nhận key ∈ `EMoldStatus` (dùng `EMoldStatus.isValid`); **`total` = tổng các count của `byStage`** (mọi khuôn active đều có stage NOT NULL DEFAULT 'develop' → sum theo stage = tổng active, không cần query thêm).
- Log: `log.info("MoldSummary total={} production={} develop={}", ...)`.

### 3.4 Controller + endpoint + RBAC
- `MoldController.summary()` — `@GetMapping("${endpoint.mold.summary}")`, `@PreAuthorize("hasAuthority('mold.view')")`, trả `ResponseEntity<MoldSummaryResponse>`. `@Operation(summary=...)`.
- `endpoint.yml`: `mold.summary: /molds/summary`.
- Route seed `/molds/summary` → `mold.view` ở **migration prod mới** (timestamp > `20260706120000`) + **`data.sql` test** (permission_id 4).

## 4. Frontend — `DashboardPage`

### 4.1 Type + api + composable
- `entities/mold/model/moldSummary.ts`: `interface MoldSummary { total: number; byStage: Record<string, number>; byStatus: Record<string, number> }` + export từ `entities/mold/index.ts`.
- `features/mold-summary/api/moldSummaryApi.ts`: `fetchMoldSummary(): Promise<MoldSummary>` → `GET /molds/summary` unwrap `.data`.
- `features/mold-summary/model/useMoldSummary.ts`: `useQuery({ queryKey: ['mold-summary'], queryFn: fetchMoldSummary })` → `{ summary, isLoading, isError }`.
- `features/mold-summary/index.ts` barrel.

### 4.2 `pages/DashboardPage.vue`
Bố cục 2 khối (mỗi khối 1 panel), khớp prototype:

**Khối 1 — "Khuôn MP – Mass production tooling"** (heading 14px đậm):
- Hàng KPI `grid grid-cols-3 gap-3`:
  1. `StatCard` label="Tổng số khuôn" sub="Total tooling" :value=`summary.byStage.production ?? 0` big valueColor="#2d2d2d".
  2. `StatCard` label="Khuôn NG" sub="NG tooling" value="—" valueColor="#999999".
  3. `StatCard` label="NG chạy được / không chạy được" sub="NG can / cannot run" value="—" valueColor="#999999".
- Hàng chart `grid grid-cols-2 gap-3`: 2 `ChartPlaceholder` — ("Danh mục 10 lỗi hay xảy ra" / "Top 10 NG by category") + ("Danh mục 10 khuôn hay lỗi" / "Top 10 NG by tooling").

**Khối 2 — "Khuôn mới – Development tooling"**:
- Hàng KPI `grid grid-cols-3 gap-3`:
  1. `StatCard` label="Tổng số" sub="Total tooling" :value=`summary.byStage.develop ?? 0` big valueColor="#2d2d2d".
  2. `StatCard` label="Đúng kế hoạch" sub="One time" value="—" valueColor="#999999".
  3. `StatCard` label="Bị chậm" sub="Delay" value="—" valueColor="#999999".
- Hàng chart `grid grid-cols-2 gap-3`: 2 `ChartPlaceholder` — ("Thử nhiều lần nhất" / "Top 10 NG trial time") + ("Danh mục khuôn bị chậm" / "Delay tooling list").

Loading: khi `isLoading` → 2 số Tổng hiển thị "…" hoặc skeleton nhẹ. Error: WarningBox "Không tải được thống kê".

### 4.3 Component
- **`StatCard.vue` mở rộng:** thêm prop `sub?: string`. Render dưới `label` một dòng `text-[11px] text-[#888888]` khi có `sub`. Giữ nguyên props/hành vi cũ (label/value/valueColor/big) — additive.
- **`ChartPlaceholder.vue`** (mới, `features/mold-summary/ui/`): props `{ title: string; sub: string }`. Hộp `bg-white border border-[#d4d6ce] rounded-md p-3.5` + tiêu đề VN (13px semibold) + sub EN (11px `#888`) + vùng giữa `min-h-[160px] flex items-center justify-center text-[13px] text-muted` chữ "Chưa có dữ liệu".
- Panel khối: `SectionCard`/div `bg-white border border-line rounded-lg p-5` + heading.

### 4.4 Router
`router/index.ts`: route `dashboard` (`/`) đổi `component` → `@/pages/DashboardPage.vue` (giữ `meta.title:'Màn hình tổng'`, `requiresAuth`).

## 5. Testing

- **BE:** integration test `GET /molds/summary` — `byStage.production`/`develop` đếm đúng theo seed (`data.sql` có ≥1 production + ≥1 develop); `total` = tổng; `byStatus` map đúng key enum; 403 khi token thiếu `mold.view`. Seed hiện có: mold 1 production/active, mold 2 develop/active → assert production≥1, develop≥1.
- **FE:** `DashboardPage.spec.ts` (mock `useMoldSummary`) — 2 heading khối ("Khuôn MP", "Khuôn mới") + 2 số Tổng render đúng (production/develop) + ≥1 placeholder "Chưa có dữ liệu" + thẻ no-data hiện "—". Test `StatCard` prop `sub` render đúng chuỗi EN. cwd `mold-profile-fe/`; `typecheck` + `build` xanh.

## 6. Ngoài phạm vi v1 (defer → #60 Dashboard NG)

- Mọi số liệu/biểu đồ NG, lỗi, thử khuôn, đúng-kế-hoạch/bị-chậm (chưa có data/nghiệp vụ).
- Thẻ ghép 2 số (NG can/cannot, Total+Rate).
- `BarChart` thật cho các chart (đang placeholder).
- Filter list theo `status` (summary đã đủ cho đếm; không cần đụng list).

## Đọc lại prototype
`design/Quan Ly Khuon - Standalone.html` dòng 183 — 2 dashboard: heading "Khuôn MP – Mass production tooling" (KPI: Tổng số khuôn/Khuôn NG/NG can-cannot; charts: Top 10 lỗi/khuôn lỗi) + "Khuôn mới – Development tooling" (KPI: Tổng số/Đúng kế hoạch/Bị chậm; charts: Thử nhiều lần/Delay). Style StatCard: hộp olive `#e8ecdf` border `#c8ccbe`; chart box white border `#d4d6ce`.
