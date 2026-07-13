# Dashboard NG (#60) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development.

**Goal:** Lấp khối "Khuôn MP" trên màn Tổng hợp bằng số liệu NG thật (5 KPI + 2 bar chart Top 10), aggregate từ bảng `repairs`.

**Architecture:** BE thêm 1 endpoint aggregate `GET /molds/ng-kpi` (3 query GROUP BY trong `CustomRepairMapper`, tỉ lệ tính ở Java), migration chỉ seed route. FE thay 3 StatCard placeholder + 2 ChartPlaceholder trong `DashboardPage.vue` bằng dữ liệu từ composable `useNgKpi`, và cho ô "Khuôn NG" bấm sang `/repair?status=open`.

**Tech Stack:** Spring Boot 3 · Java 21 · MyBatis · PostgreSQL 16 (H2 test) · Vue 3 + Vite + TanStack Query + TS.

**Spec:** `mold-profile-be/docs/superpowers/specs/2026-07-12-dashboard-ng-design.md`

## Global Constraints

- **Định nghĩa NG:** khuôn MP (`molds.stage='production'`, `del_flag=0`) đang có phiếu `repairs.status <> 'done'` (`del_flag=0`). `canRun`/`cannotRun` = phiếu chưa done theo `can_run` 1/0. Vì #58 chốt 1 phiếu chưa done/khuôn → `canRun + cannotRun = ngMolds`.
- **Top 10 = TOÀN BỘ lịch sử phiếu** (kể cả `done`), khác KPI (chỉ phiếu chưa done). Đừng nhầm.
- **`ngRate` tính ở Java** (`ngMolds * 100.0 / total`, làm tròn 1 chữ số, `total=0` → `0.0`) — KHÔNG chia trong SQL (H2/Postgres integer division lệch nhau).
- **SQL lọc `del_flag = 0` ở MỌI bảng** tham gia (`repairs`, `molds`, `master_data`).
- **Quyền `mold.view`** (giống `/molds/summary`, `/molds/new-mold-kpi`). Route phải seed CẢ migration Postgres LẪN `application/api/src/test/resources/data.sql` — chưa seed → 403 kể cả dev. `path_pattern` theo servletPath (KHÔNG có `/api/v1`).
- **UI:** bám prototype — 2 bar chart dùng `BarChart` **cột đứng** (không truyền `horizontal`) màu **`#7a9e6e`**; KHÔNG tái dùng `NgTrialBarList` (horizontal + đỏ, thuộc khối Khuôn mới). Trạng thái/phân loại hiển thị **màu + icon + nhãn**; số dùng `tabular-nums`; icon qua `AppIcon` — KHÔNG emoji.
- **KHÔNG đụng khối "Khuôn mới"** trên `DashboardPage.vue` (đã xong ở slice trước).
- **KHÔNG commit `mold-profile-fe/components.d.ts`.**
- Build/test BE: cwd = `mold-profile-be`. FE: cwd = `mold-profile-fe`. Commit conventional, subject tiếng Việt KHÔNG dấu.

---

### Task 1: BE — endpoint `GET /molds/ng-kpi`

**Files:**
- Create: `mold-profile-be/mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260712100000_route_ng_kpi.sql`
- Create: projection cho 2 query top (đặt cạnh `entity/.../projection/NgTrialRow.java` — đọc file đó làm mẫu)
- Create: `dto/.../repair/response/NgKpiResponse.java` (hoặc đúng chỗ DTO dashboard hiện có — đọc `NewMoldKpiResponse` rồi đặt cùng convention)
- Modify: `persistence/.../dao/custom/CustomRepairMapper.java` + `CustomRepairMapper.xml`
- Modify: `business-interface/.../service/repair/RepairService.java` + `business-implementation/.../service/impl/repair/RepairServiceImpl.java`
- Modify: `application/api/src/main/java/.../controller/repair/RepairController.java` (hoặc `MoldController` nếu convention đặt endpoint `/molds/*` ở đó — **đọc `MoldController.getNewMoldKpi()` rồi theo đúng chỗ đó**)
- Modify: `application/api/src/main/resources/endpoint.yml`
- Modify: `application/api/src/test/resources/data.sql`
- Test: `application/api/src/test/java/.../RepairNgKpiControllerTest.java` (hoặc thêm case vào test của controller được chọn)

**Interfaces:**
- Produces: `GET /molds/ng-kpi` → `{data: {total, ngMolds, ngRate, canRun, cannotRun, topDefects: [{label,count}], topMolds: [{moldId,code,name,count}]}}`.

- [ ] **Step 1: Viết test thất bại**

Test (H2, tự seed bằng `JdbcTemplate` như `RepairControllerTest` đang làm — dùng `defectType` id 4-11 đã seed sẵn trong `data.sql`, dọn dữ liệu ở `@AfterEach`):

```java
@Test void ngKpi_200_emptyWhenNoRepairs()          // ngMolds=0, ngRate=0.0, topDefects=[], topMolds=[]
@Test void ngKpi_200_countsOnlyUnfinishedRepairs() // 1 phiếu open (can_run=1) + 1 phiếu done → ngMolds=1, canRun=1, cannotRun=0
@Test void ngKpi_200_inProgressCountsAsNg()        // phiếu in_progress → vẫn tính NG
@Test void ngKpi_200_ngRateRoundedOneDecimal()     // 1/3 khuôn MP NG → ngRate = 33.3
@Test void ngKpi_200_ignoresDeletedRows()          // repairs.del_flag=1 và molds.del_flag=1 KHÔNG được đếm
@Test void ngKpi_200_topDefectsCoversAllHistory()  // phiếu done vẫn vào topDefects; sắp xếp giảm dần
@Test void ngKpi_200_topMoldsOrderedDesc()         // khuôn nhiều phiếu nhất đứng đầu
@Test void ngKpi_403_withoutPermission()           // token thiếu mold.view → 403
```

- [ ] **Step 2: Chạy test → đỏ**

Run (cwd = `mold-profile-be`): `mvn -q test -pl application/api -am "-Dtest=RepairNgKpiControllerTest"`
Expected: FAIL (404 / no handler).

- [ ] **Step 3: Migration seed route**

`20260712100000_route_ng_kpi.sql` — copy đúng format khối seed route của `20260711160000_create_repairs.sql`:

```sql
-- // seed route ng-kpi
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT r.m, r.p, perm.permission_id, 'system', 'system'
FROM (VALUES ('GET', '/molds/ng-kpi', 'mold.view')) AS r(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = r.perm_code
WHERE NOT EXISTS (
  SELECT 1 FROM route_permissions rp WHERE rp.http_method = r.m AND rp.path_pattern = r.p
);
-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern = '/molds/ng-kpi';
```

Và thêm dòng route tương ứng vào `application/api/src/test/resources/data.sql` (tra `permission_id` thật của `mold.view` trong file đó — KHÔNG đoán).

- [ ] **Step 4: Mapper aggregate**

`CustomRepairMapper.xml` — 3 select mới (mẫu: `CustomMoldMapper.xml` `topNgTrials` + `countByStage`):

```xml
<!-- KPI hiện trạng: đếm phiếu chưa done theo can_run, chỉ khuôn MP còn sống -->
<select id="countNgByCanRun" resultType="...">
  SELECT r.can_run AS grp, COUNT(1) AS cnt
  FROM repairs r
  JOIN molds m ON m.mold_id = r.mold_id AND m.del_flag = 0 AND m.stage = 'production'
  WHERE r.del_flag = 0 AND r.status &lt;&gt; 'done'
  GROUP BY r.can_run
</select>

<!-- Top 10 danh mục lỗi — TOÀN BỘ lịch sử phiếu -->
<select id="topDefects" resultType="...">
  SELECT md.label AS label, COUNT(1) AS cnt
  FROM repairs r
  JOIN molds m ON m.mold_id = r.mold_id AND m.del_flag = 0
  JOIN master_data md ON md.id = r.defect_category_id AND md.del_flag = 0
  WHERE r.del_flag = 0
  GROUP BY md.label
  ORDER BY cnt DESC, md.label
  LIMIT 10
</select>

<!-- Top 10 khuôn hay lỗi — TOÀN BỘ lịch sử phiếu -->
<select id="topMolds" resultType="...">
  SELECT m.mold_id AS mold_id, m.code AS code, m.name AS name, COUNT(1) AS cnt
  FROM repairs r
  JOIN molds m ON m.mold_id = r.mold_id AND m.del_flag = 0
  WHERE r.del_flag = 0
  GROUP BY m.mold_id, m.code, m.name
  ORDER BY cnt DESC, m.code
  LIMIT 10
</select>
```

Dùng `resultMap` + projection class (như `NgTrialRow`) thay `resultType` map ngầm nếu đó là convention của repo — đọc `CustomMoldMapper.xml` rồi làm theo. Tổng khuôn MP: tái dùng query đếm theo stage đã có (`CustomMoldMapper.countByStage()`), KHÔNG viết query đếm mới trùng lặp.

- [ ] **Step 5: Service + controller**

Service: gọi 3 query + đếm tổng khuôn MP; ghép:
```java
long ngMolds = canRun + cannotRun;                       // vì 1 phiếu chưa done / khuôn
double ngRate = total == 0 ? 0.0
        : Math.round(ngMolds * 1000.0 / total) / 10.0;   // 1 chữ số thập phân
```
Controller: `@GetMapping("${endpoint...ng_kpi}")` + `@PreAuthorize("hasAuthority('mold.view')")`, trả envelope như `getNewMoldKpi()`. `endpoint.yml`: thêm key trỏ `/molds/ng-kpi`.

- [ ] **Step 6: Chạy test → xanh**

Run: `mvn -q clean test -pl application/api -am`
Expected: BUILD SUCCESS, test mới pass, test cũ không đỏ.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat(be): API ng-kpi cho dashboard NG"
```

---

### Task 2: FE — khối Khuôn MP trên Dashboard

**Files:**
- Modify: `mold-profile-fe/src/features/mold-summary/api/moldSummaryApi.ts` (thêm `fetchNgKpi`)
- Create: `mold-profile-fe/src/features/mold-summary/model/useNgKpi.ts`
- Create: `mold-profile-fe/src/features/mold-summary/ui/NgBarChart.vue` (+ `.spec.ts`)
- Create/Modify: type `NgKpi` (đặt cùng chỗ type summary hiện có — đọc rồi theo)
- Modify: `mold-profile-fe/src/pages/DashboardPage.vue` (+ `DashboardPage.spec.ts`)
- Modify: `mold-profile-fe/src/features/mold-summary/index.ts` (barrel)

**Interfaces:**
- Consumes (Task 1): `GET /molds/ng-kpi` → `{total, ngMolds, ngRate, canRun, cannotRun, topDefects:[{label,count}], topMolds:[{moldId,code,name,count}]}` (unwrap `data.data`).
- Produces: `useNgKpi()` → `{ ngKpi, isLoading, isError }` (queryKey `['ng-kpi']`); component `NgBarChart` props `{ title: string, sub: string, items: {label:string; value:number}[] }`.

- [ ] **Step 1: Test thất bại**

`NgBarChart.spec.ts`: `items=[]` → render "Chưa có dữ liệu", không render `BarChart`; có item → render `BarChart` (query `[data-testid="bar-fill"]`).
`DashboardPage.spec.ts` (bổ sung case): mock `useNgKpi` trả `ref()` THẬT với `{total:187, ngMolds:23, ngRate:12.3, canRun:8, cannotRun:15, topDefects:[...], topMolds:[...]}` → assert hiển thị `187`, `23`, `12.3%`, `8`, `15` và 2 chart có bar. Mock `useMoldSummary`/`useNewMoldKpi` như test hiện có (KHÔNG phá case cũ).

- [ ] **Step 2: Chạy → đỏ**

Run (cwd = `mold-profile-fe`): `npm run test -- --run`

- [ ] **Step 3: api + composable + NgBarChart**

`fetchNgKpi()` — axios qua `httpClient`, unwrap `data.data` (copy `fetchMoldSummary` trong cùng file).
`useNgKpi.ts` — `useQuery({ queryKey: ['ng-kpi'], queryFn: fetchNgKpi })` (copy `useNewMoldKpi.ts`).
`NgBarChart.vue` — khung trắng viền `#d4d6ce` + title/sub (copy `ChartPlaceholder.vue` cho phần khung), bên trong: `items.length ? <BarChart :data="items" color="#7a9e6e" /> : <div>Chưa có dữ liệu</div>`. **Không truyền `horizontal`** (cột đứng, đúng prototype).

- [ ] **Step 4: DashboardPage — khối Khuôn MP**

- "Tổng số khuôn": `ngKpi?.total` (thay `stageCount('production')`).
- "Khuôn NG": `ngKpi?.ngMolds`, `value-color="#c0392b"`, nhãn phụ tỉ lệ `"{ngRate}% khuôn MP"`; **bọc `router-link` tới `/repair?status=open`** (con trỏ pointer, có `aria-label`).
- "NG chạy được / không chạy được": hiển thị `canRun / cannotRun` — mỗi số kèm `AppIcon` + nhãn ("Chạy được" / "Không chạy được"), `tabular-nums`, KHÔNG chỉ phân biệt bằng màu.
- 2 `ChartPlaceholder` → `NgBarChart`:
  - `title="Danh mục 10 lỗi hay xảy ra"`, `sub="Top 10 NG by category"`, `items = topDefects.map(d => ({label: d.label, value: d.count}))`
  - `title="Danh mục 10 khuôn hay lỗi"`, `sub="Top 10 NG by tooling"`, `items = topMolds.map(m => ({label: m.code, value: m.count}))`
- Loading/error: theo đúng cách `stageCount`/`kpiVal` hiện có (`'…'` khi loading, `'—'` khi lỗi).
- **KHÔNG sửa khối "Khuôn mới".**

- [ ] **Step 5: Verify**

Run: `npm run typecheck` rồi `npm run test -- --run`
Expected: cả 2 pass, test cũ không đỏ.

- [ ] **Step 6: Commit** (KHÔNG add `components.d.ts`)

```bash
git add src/features/mold-summary src/pages/DashboardPage.vue src/entities
git commit -m "feat(fe): khoi Khuon MP tren dashboard NG"
```

---

### Task 3: FE drill-down + tài liệu

**Files:**
- Modify: `mold-profile-fe/src/features/repair/ui/RepairListPage.vue` (+ `.spec.ts`)
- Modify: `mold-profile-be/docs/DATABASE.md`, `mold-profile-be/CLAUDE.md`, `mold-profile-fe/CLAUDE.md`, `docs/ROADMAP.md`
- Modify: `mold-profile-be/docs/superpowers/plans/2026-07-12-dashboard-ng.md` (dòng trạng thái thực thi)

- [ ] **Step 1: Test thất bại — RepairListPage đọc `?status=`**

`RepairListPage.spec.ts`: mount với route query `{ status: 'open' }` → filter trạng thái khởi tạo = `open` (assert `useRepairs` được gọi với `status: 'open'`). Mount với `{ status: 'xxx' }` (giá trị lạ) → filter = tất cả (`undefined`).

- [ ] **Step 2: Chạy → đỏ, rồi implement → xanh**

Đọc `useRoute()` khi khởi tạo state filter; whitelist `['open','in_progress','done']`, giá trị ngoài whitelist → bỏ qua.
Run: `npm run test -- --run` (xanh) + `npm run typecheck`.

- [ ] **Step 3: Tài liệu**

- `mold-profile-be/docs/DATABASE.md`: thêm route `GET /molds/ng-kpi` → `mold.view` vào danh sách `route_permissions` + lịch sử migration.
- `mold-profile-be/CLAUDE.md`: bổ sung endpoint `/molds/ng-kpi` vào mục Dashboard.
- `mold-profile-fe/CLAUDE.md`: query key `['ng-kpi']` + `NgBarChart`; ghi rõ Dashboard khối Khuôn MP đã có data thật.
- `docs/ROADMAP.md`: đóng slice 4 (#60) + ghi **EPIC #55 hoàn tất**; pipeline spec→plan (`2026-07-12-dashboard-ng-design.md` / `2026-07-12-dashboard-ng.md` → ✅).

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat(fe): drill-down Khuon NG sang man Sua chua + docs (#60)"
```

---

## Verify cuối (trước khi mở PR)

```bash
# BE (cwd = mold-profile-be)
mvn -q clean test -pl application/api -am     # BUILD SUCCESS

# FE (cwd = mold-profile-fe)
npm run typecheck && npm run test -- --run    # cả 2 pass

git status --short                            # KHÔNG có components.d.ts
```

---

## Trạng thái thực thi

✅ **Đã thực thi đầy đủ 3 task** (2026-07-12/13, branch `feat/dashboard-ng-60`):
- Task 1 (BE `GET /molds/ng-kpi`) + Task 2 (FE khối "Khuôn MP" trên Dashboard) — xem commit trước trên branch.
- Task 3 (FE drill-down + dọn dead code + tài liệu): `RepairListPage` đọc `route.query.status` lúc mount (whitelist `open`/`in_progress`/`done`); dọn 2 finding Minor từ review Task 2 (`isLoading` không dùng ở `DashboardPage.vue`, `WarningBox` top-level nay theo cả `isError` lẫn `isNgError`); xoá `ChartPlaceholder.vue`/gỡ export barrel (không còn nơi nào import); cập nhật `DATABASE.md`/BE `CLAUDE.md`/FE `CLAUDE.md`/`ROADMAP.md`. FE `npm run typecheck` + `npm run test -- --run` xanh (241 test, tăng từ baseline 237 + 4 test mới).
- **EPIC #55 "ToolingHub redesign" HOÀN TẤT cả 5/5 slice** sau khi Task 3 merge.
