# Kế hoạch mốc thử khuôn — SLICE 4 (Dashboard KPI, delay theo mốc đỏ) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Đổ dữ liệu thật vào khối "Khuôn mới" của Dashboard (Đúng kế hoạch / Bị chậm / Top 10 thử NG / Danh mục khuôn bị chậm) + filter `delayed` trên danh sách — với **"bị chậm" = khuôn mới có ≥1 mốc đỏ** (không dùng plan_mp_date đã bỏ).

**Architecture:** Làm FRESH trên main (nhánh cũ `feat/new-mold-kpi` dùng `plan_mp_date` đã DROP — BỎ, không rebase). BE endpoint `GET /molds/new-mold-kpi` + param `delayed` cho `/molds`; delay suy bằng `EXISTS mốc đỏ` (`mold_milestones`, S1/S2). FE đổ 4 ô Dashboard + chart CSS + toggle filter.

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test)+PostgreSQL(prod). FE Vue 3.5 + Vite + TanStack Query + vitest.

## Global Constraints

- **"Khuôn mới"** = `molds.stage IN ('develop','handover')`.
- **Mốc đỏ** (spec `2026-07-08-trial-milestone-plan-design.md` §2.4): `(actual_date IS NOT NULL AND actual_date > plan_date) OR (actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE)`.
- **Bị chậm (delayed)** = khuôn mới có **EXISTS ≥1 mốc đỏ** (`mold_milestones`, `del_flag=0`). **Đúng kế hoạch (onTime)** = `total − delayed`. **Top NG** = đếm `mold_trials` `type='trial' AND result='NG'` theo khuôn mới, `ORDER BY ng_count DESC LIMIT 10`.
- **SQL H2-safe:** `EXISTS (...)` correlated + `CURRENT_DATE` + `SUM(CASE …)` (KHÔNG `FILTER`) + `LIMIT`. Mapper **resultMap tường minh**.
- **RBAC:** route `/molds/new-mold-kpi` → `mold.view`; seed migration prod (timestamp > `20260708140000`) + test `data.sql` (permission 4).
- **`findList` gọi 2 chỗ** (`listMolds` + `exportMolds`) → đổi chữ ký sửa cả 2.
- **FE:** `delayed` boolean (api) ↔ `?delayed=1` (URL); chart **thanh CSS lib-free** tái dùng `shared/components/BarChart.vue` (`horizontal`); toggle "Chỉ hiện bị chậm" (`AppCheckbox`) + query param. KHÔNG thêm thư viện chart. KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild module hand-edit rồi `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build` (cwd `mold-profile-fe/`).

---

## File Structure

**Backend:** `entity/.../projection/{MoldNewCount,NgTrialRow}.java` (tạo) · `persistence/.../dao/custom/CustomMoldMapper.{java,xml}` (sửa: +delayed vào findList, +countNewMold, +topNgTrials) · `dto/.../mold/request/MoldListRequest.java`+`dxo/MoldListDxo.java` (sửa +delayed) · `dto/.../mold/response/NewMoldKpiResponse.java` (tạo) · `business-interface/.../mold/MoldService.java`+impl (sửa) · `application/api/.../controller/mold/MoldController.java`+`endpoint.yml` (sửa) · migration `.../scripts/20260708150000_route_mold_new_mold_kpi.sql` (tạo) · test `data.sql` + `MoldControllerIntegrationTest.java`.
**Frontend:** `src/entities/mold/model/newMoldKpi.ts`+`index.ts` (tạo/sửa) · `src/features/mold-summary/{api/newMoldKpiApi.ts,model/useNewMoldKpi.ts,ui/{NgTrialBarList,DelayListLink}.vue,index.ts}` (tạo/sửa) · `src/pages/DashboardPage.vue` (sửa) · `src/features/mold-list/{model/useMoldList,api/moldListApi}.ts` (sửa +delayed) · `src/pages/MoldListPage.vue` (sửa +toggle).

---

## Task 1: BE — Filter `delayed` cho danh sách (mốc đỏ)

**Files:**
- Modify: `dto/.../mold/request/MoldListRequest.java`, `dxo/MoldListDxo.java`, `persistence/.../dao/custom/CustomMoldMapper.java`+`.xml`, `business-implementation/.../mold/MoldServiceImpl.java`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Produces: `GET /molds?stage=develop&delayed=true` → khuôn mới có ≥1 mốc đỏ. `CustomMoldMapper.findList(keyword, stage, delayed)`.

- [ ] **Step 1: Test fail** — thêm vào `MoldControllerIntegrationTest.java` (cleanup `K_W%`; thêm dọn `mold_milestones` mold test nếu insert):
```java
@Test
void listFilterDelayedByMilestone() throws Exception {
    // Khuôn develop có mốc đỏ (chưa làm + plan quá hạn) → lọt filter.
    jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
            + "VALUES ('K_W-LATEM','Khuôn trễ mốc','Denso','develop','active',100000,240,'system','system')");
    long mid = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-LATEM'", Long.class);
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
            + "VALUES (?,'T1',0,DATE '2026-07-01',0,'system','system')", mid); // plan quá khứ, chưa actual → đỏ
    // Khuôn develop mốc còn hạn → không lọt.
    jdbc.update("INSERT INTO molds (code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
            + "VALUES ('K_W-OKM','Khuôn đúng hạn','Denso','develop','active',100000,240,'system','system')");
    long mid2 = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_W-OKM'", Long.class);
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
            + "VALUES (?,'T1',0,DATE '2999-01-01',0,'system','system')", mid2);
    mockMvc.perform(get("/molds").servletPath("/molds").param("stage","develop").param("delayed","true")
                    .header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[?(@.code=='K_W-LATEM')]").exists())
            .andExpect(jsonPath("$.data[?(@.code=='K_W-OKM')]").doesNotExist());
}
```
Cập nhật `@AfterEach`: thêm `jdbc.update("DELETE FROM mold_milestones WHERE mold_id IN (SELECT mold_id FROM molds WHERE code LIKE 'K_W%')")` **TRƯỚC** xóa molds `K_W%`.

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#listFilterDelayedByMilestone` → FAIL.

- [ ] **Step 3a: DTO** — `MoldListRequest.java` thêm `@Schema(description="Chỉ khuôn có mốc bị chậm") private Boolean delayed;` + `dxo.setDelayed(delayed);` trong `toDxo()`. `MoldListDxo.java` thêm `private Boolean delayed;`.

- [ ] **Step 3b: Mapper** — `CustomMoldMapper.java` `findList` thêm `@Param("delayed") Boolean delayed`. `CustomMoldMapper.xml` `findList` thêm (trong WHERE):
```xml
        <if test="delayed != null and delayed">
            AND EXISTS (SELECT 1 FROM mold_milestones ms
                        WHERE ms.mold_id = molds.mold_id AND ms.del_flag = 0
                          AND ((ms.actual_date IS NOT NULL AND ms.actual_date &gt; ms.plan_date)
                            OR (ms.actual_date IS NULL AND ms.plan_date IS NOT NULL AND ms.plan_date &lt; CURRENT_DATE)))
        </if>
```

- [ ] **Step 3c: Service** — `MoldServiceImpl.java`: `listMolds` + `exportMolds` đổi cả 2 call-site `findList(dxo.getKeyword(), dxo.getStage(), dxo.getDelayed())`.

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` PASS.
```
mvn install -DskipTests -q -pl dto,persistence,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldControllerIntegrationTest
```

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/dto mold-profile-be/persistence mold-profile-be/business mold-profile-be/application/api/src/test
git commit -m "feat(be): filter delayed cho danh sach khuon (EXISTS moc do)"
```

---

## Task 2: BE — Endpoint `GET /molds/new-mold-kpi`

**Files:**
- Create: `entity/.../projection/MoldNewCount.java`, `NgTrialRow.java`, `dto/.../mold/response/NewMoldKpiResponse.java`, migration `.../scripts/20260708150000_route_mold_new_mold_kpi.sql`
- Modify: `persistence/.../dao/custom/CustomMoldMapper.java`+`.xml`, `business-interface/.../mold/MoldService.java`, impl, `application/api/.../controller/mold/MoldController.java`, `endpoint.yml`, test `data.sql`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Produces: `GET /molds/new-mold-kpi` → `{data:{total,onTime,delayed,topNgTrials:[{moldId,code,name,ngCount}]}}`. `MoldService.getNewMoldKpi()`.

- [ ] **Step 1: Test fail** — thêm:
```java
@Test
void newMoldKpiDelayedByMilestone() throws Exception {
    jdbc.update("INSERT INTO molds (mold_id,code,name,customer,stage,status,maint_shot_threshold,max_maint_days,created_by,updated_by) "
            + "VALUES (9101,'K_W-KPI-D','Trễ','Denso','develop','active',100000,240,'system','system')");
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) VALUES (9101,'T1',0,DATE '2026-07-01',0,'system','system')"); // đỏ
    jdbc.update("INSERT INTO mold_trials (mold_id,seq,type,result,trial_no,event_date,del_flag,created_by,updated_by) VALUES "
            + "(9101,1,'trial','NG',1,CURRENT_DATE,0,'system','system'),(9101,2,'trial','NG',2,CURRENT_DATE,0,'system','system')");
    mockMvc.perform(get("/molds/new-mold-kpi").servletPath("/molds/new-mold-kpi").header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.delayed").value(1))
            .andExpect(jsonPath("$.data.topNgTrials[0].code").value("K_W-KPI-D"))
            .andExpect(jsonPath("$.data.topNgTrials[0].ngCount").value(2));
}
@Test
void newMoldKpiDeniedWithoutPermission() throws Exception {
    mockMvc.perform(get("/molds/new-mold-kpi").servletPath("/molds/new-mold-kpi").header("Authorization","Bearer "+noMoldPermission()))
            .andExpect(status().isForbidden());
}
```
`@AfterEach`: thêm dọn `mold_trials`/`mold_milestones` mold 9101 (trước molds K_W%). Lưu ý seed base: mold 2 = develop không mốc → không delayed. delayed=1 (chỉ 9101).

- [ ] **Step 2: Chạy fail** — route chưa seed/chưa handler → 403/404.

- [ ] **Step 3a: Projection** — `MoldNewCount.java`: `@Data { Long total; Long delayed; }`. `NgTrialRow.java`: `@Data { Long moldId; String code; String name; Long ngCount; }`.

- [ ] **Step 3b: Mapper** — `CustomMoldMapper.java` thêm `MoldNewCount countNewMold();` + `List<NgTrialRow> topNgTrials();`. `CustomMoldMapper.xml`:
```xml
    <resultMap id="NewCountResult" type="vn.htmp.moldprofile.entity.projection.MoldNewCount">
        <result column="total" property="total" jdbcType="BIGINT"/>
        <result column="delayed" property="delayed" jdbcType="BIGINT"/>
    </resultMap>
    <select id="countNewMold" resultMap="NewCountResult">
        SELECT COUNT(*) AS total,
               SUM(CASE WHEN EXISTS (
                     SELECT 1 FROM mold_milestones ms
                     WHERE ms.mold_id = m.mold_id AND ms.del_flag = 0
                       AND ((ms.actual_date IS NOT NULL AND ms.actual_date &gt; ms.plan_date)
                         OR (ms.actual_date IS NULL AND ms.plan_date IS NOT NULL AND ms.plan_date &lt; CURRENT_DATE)))
                   THEN 1 ELSE 0 END) AS delayed
        FROM molds m
        WHERE m.del_flag = 0 AND m.stage IN ('develop','handover')
    </select>

    <resultMap id="NgTrialResult" type="vn.htmp.moldprofile.entity.projection.NgTrialRow">
        <result column="mold_id" property="moldId" jdbcType="BIGINT"/>
        <result column="code" property="code" jdbcType="VARCHAR"/>
        <result column="name" property="name" jdbcType="VARCHAR"/>
        <result column="ng_count" property="ngCount" jdbcType="BIGINT"/>
    </resultMap>
    <select id="topNgTrials" resultMap="NgTrialResult">
        SELECT t.mold_id, m.code, m.name, COUNT(*) AS ng_count
        FROM mold_trials t
        JOIN molds m ON m.mold_id = t.mold_id AND m.del_flag = 0 AND m.stage IN ('develop','handover')
        WHERE t.del_flag = 0 AND t.type = 'trial' AND t.result = 'NG'
        GROUP BY t.mold_id, m.code, m.name
        ORDER BY ng_count DESC
        LIMIT 10
    </select>
```

- [ ] **Step 3c: Response** — `NewMoldKpiResponse.java` (`@Data @EqualsAndHashCode(callSuper=false) extends RESPONSE`): `@JsonProperty("data") KpiData data; static of(long total, long onTime, long delayed, List<NgTrialRow> top)`; inner `KpiData{ long total; long onTime; long delayed; List<NgTrialRow> topNgTrials; }`.

- [ ] **Step 3d: Service** — `MoldService.java` thêm `NewMoldKpiResponse getNewMoldKpi();`. Impl:
```java
    @Override
    public NewMoldKpiResponse getNewMoldKpi() {
        MoldNewCount c = customMoldMapper.countNewMold();
        long total = c.getTotal() != null ? c.getTotal() : 0L;
        long delayed = c.getDelayed() != null ? c.getDelayed() : 0L;
        List<NgTrialRow> top = customMoldMapper.topNgTrials();
        log.info("NewMoldKpi total={} delayed={} topNg={}", total, delayed, top.size());
        return NewMoldKpiResponse.of(total, total - delayed, delayed, top);
    }
```

- [ ] **Step 3e: Controller + endpoint** — `endpoint.yml` dưới `summary:` thêm `new_mold_kpi: /molds/new-mold-kpi`. `MoldController` handler:
```java
    @Operation(summary = "KPI Khuôn mới — đúng kế hoạch/bị chậm + top thử NG (Dashboard)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.new_mold_kpi}")
    public ResponseEntity<NewMoldKpiResponse> newMoldKpi() {
        return ResponseEntity.ok(moldService.getNewMoldKpi());
    }
```

- [ ] **Step 3f: Migration + seed test** — `20260708150000_route_mold_new_mold_kpi.sql`:
```sql
-- // route_mold_new_mold_kpi
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/new-mold-kpi', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.view'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method='GET' AND rp.path_pattern='/molds/new-mold-kpi');
-- //@UNDO
DELETE FROM route_permissions WHERE http_method='GET' AND path_pattern='/molds/new-mold-kpi';
```
`data.sql` (test) thêm: `INSERT INTO route_permissions (http_method,path_pattern,permission_id,created_by,updated_by) VALUES ('GET','/molds/new-mold-kpi',4,'system','system');`

- [ ] **Step 4: Pass**
```
mvn install -DskipTests -q -pl entity,dto,persistence,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldControllerIntegrationTest
```
→ toàn file PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/entity mold-profile-be/dto mold-profile-be/persistence mold-profile-be/business mold-profile-be/application/api mold-profile-be/mybatis-schema-migration
git commit -m "feat(be): endpoint /molds/new-mold-kpi (delay theo moc do + top thu NG)"
```

---

## Task 3: FE — Type + api + model KPI

**Files:**
- Create: `src/entities/mold/model/newMoldKpi.ts`, `src/features/mold-summary/api/newMoldKpiApi.ts`, `model/useNewMoldKpi.ts`
- Modify: `src/entities/mold/index.ts`, `src/features/mold-summary/index.ts`
- Test: `src/features/mold-summary/api/newMoldKpiApi.spec.ts`

**Interfaces:** Produces `NewMoldKpi`/`NgTrialItem`; `fetchNewMoldKpi()`; `useNewMoldKpi()` → `{kpi,isLoading,isError}`.

- [ ] **Step 1: Test fail** — `newMoldKpiApi.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
vi.mock('@/shared/api/httpClient', () => ({ httpClient: { get: vi.fn().mockResolvedValue({
  data: { data: { total:12, onTime:9, delayed:3, topNgTrials:[{ moldId:5, code:'K_A', name:'X', ngCount:4 }] } } }) } }))
import { fetchNewMoldKpi } from './newMoldKpiApi'
describe('fetchNewMoldKpi', () => { it('unwrap .data.data', async () => { const k = await fetchNewMoldKpi(); expect(k.delayed).toBe(3); expect(k.topNgTrials[0].ngCount).toBe(4) }) })
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-summary/api/newMoldKpiApi.spec.ts`.

- [ ] **Step 3: Implement** — `newMoldKpi.ts`:
```ts
export interface NgTrialItem { moldId: number; code: string; name: string; ngCount: number }
export interface NewMoldKpi { total: number; onTime: number; delayed: number; topNgTrials: NgTrialItem[] }
```
`entities/mold/index.ts` thêm `export type { NewMoldKpi, NgTrialItem } from './model/newMoldKpi'`.
`newMoldKpiApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { NewMoldKpi } from '@/entities/mold'
export async function fetchNewMoldKpi(): Promise<NewMoldKpi> {
  const { data } = await httpClient.get<{ data: NewMoldKpi }>('/molds/new-mold-kpi')
  return data.data
}
```
`useNewMoldKpi.ts`:
```ts
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { NewMoldKpi } from '@/entities/mold'
import { fetchNewMoldKpi } from '../api/newMoldKpiApi'
export function useNewMoldKpi() {
  const query = useQuery({ queryKey: ['new-mold-kpi'], queryFn: fetchNewMoldKpi })
  return { kpi: computed<NewMoldKpi | null>(() => query.data.value ?? null), isLoading: query.isLoading, isError: query.isError }
}
```
`features/mold-summary/index.ts` thêm 2 export (`fetchNewMoldKpi`, `useNewMoldKpi`).

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/entities/mold src/features/mold-summary
git commit -m "feat(fe): type + api + model KPI khuon moi (new-mold-kpi)"
```

---

## Task 4: FE — `NgTrialBarList` (chart CSS)

**Files:** Create `src/features/mold-summary/ui/NgTrialBarList.vue`; Modify `src/features/mold-summary/index.ts`; Test `NgTrialBarList.spec.ts`.

**Interfaces:** `NgTrialBarList` prop `{ items: NgTrialItem[] }`.

- [ ] **Step 1: Test fail** — `NgTrialBarList.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NgTrialBarList from './NgTrialBarList.vue'
import type { NgTrialItem } from '@/entities/mold'
const items: NgTrialItem[] = [{ moldId:1, code:'K_A', name:'A', ngCount:4 }, { moldId:2, code:'K_B', name:'B', ngCount:2 }]
describe('NgTrialBarList', () => {
  it('render mã + số NG + thanh tỉ lệ', () => {
    const w = mount(NgTrialBarList, { props: { items } })
    expect(w.text()).toContain('K_A'); expect(w.text()).toContain('4')
    const fills = w.findAll('[data-testid="bar-fill"]')
    expect(fills).toHaveLength(2)
    expect(fills[0]!.attributes('style')).toContain('width: 100%')
    expect(fills[1]!.attributes('style')).toContain('width: 50%')
  })
  it('rỗng → Chưa có dữ liệu', () => { const w = mount(NgTrialBarList, { props: { items: [] } }); expect(w.text()).toContain('Chưa có dữ liệu') })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-summary/ui/NgTrialBarList.spec.ts`.

- [ ] **Step 3: Implement** — `NgTrialBarList.vue`:
```vue
<script setup lang="ts">
import { computed } from 'vue'
import type { NgTrialItem } from '@/entities/mold'
import BarChart from '@/shared/components/BarChart.vue'
const props = defineProps<{ items: NgTrialItem[] }>()
const bars = computed(() => props.items.map((i) => ({ label: i.code, value: i.ngCount })))
</script>
<template>
  <div class="rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">Thử nhiều lần nhất</div>
    <div class="text-[11px] text-[#888888]">Top 10 NG trial time</div>
    <div v-if="items.length" class="mt-3"><BarChart horizontal :data="bars" color="#c0392b" /></div>
    <div v-else class="mt-2 flex min-h-[160px] items-center justify-center text-[13px] text-muted">Chưa có dữ liệu</div>
  </div>
</template>
```
`features/mold-summary/index.ts` thêm `export { default as NgTrialBarList } from './ui/NgTrialBarList.vue'`.

- [ ] **Step 4: Pass + typecheck** — spec PASS (2/2); typecheck PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-summary
git commit -m "feat(fe): NgTrialBarList chart CSS top thu NG"
```

---

## Task 5: FE — `DelayListLink`

**Files:** Create `src/features/mold-summary/ui/DelayListLink.vue`; Modify `index.ts`; Test `DelayListLink.spec.ts`.

**Interfaces:** `DelayListLink` prop `{ count: number }` — link `→ dev-molds?delayed=1`.

- [ ] **Step 1: Test fail** — `DelayListLink.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import DelayListLink from './DelayListLink.vue'
describe('DelayListLink', () => {
  it('render số + link dev-molds?delayed=1', () => {
    const w = mount(DelayListLink, { props: { count: 3 }, global: { stubs: { RouterLink: RouterLinkStub } } })
    expect(w.text()).toContain('3')
    expect(w.findComponent(RouterLinkStub).props('to')).toMatchObject({ name: 'dev-molds', query: { delayed: 1 } })
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-summary/ui/DelayListLink.spec.ts`.

- [ ] **Step 3: Implement** — `DelayListLink.vue`:
```vue
<script setup lang="ts">
defineProps<{ count: number }>()
</script>
<template>
  <div class="flex flex-col rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">Danh mục khuôn bị chậm</div>
    <div class="text-[11px] text-[#888888]">Delay tooling list</div>
    <div class="mt-2 flex min-h-[160px] flex-col items-center justify-center gap-2">
      <span class="text-[36px] font-bold tabular-nums text-[#c0392b]">{{ count }}</span>
      <span class="text-[12px] text-muted">khuôn mới bị chậm</span>
      <router-link :to="{ name: 'dev-molds', query: { delayed: 1 } }"
        class="rounded-md border border-line px-3 py-1.5 text-[13px] font-medium text-[#6b6fbf] hover:bg-surface">Xem danh sách →</router-link>
    </div>
  </div>
</template>
```
`features/mold-summary/index.ts` thêm `export { default as DelayListLink } from './ui/DelayListLink.vue'`.

- [ ] **Step 4: Pass + typecheck** — spec PASS; typecheck PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-summary
git commit -m "feat(fe): DelayListLink so bi cham + link danh sach"
```

---

## Task 6: FE — Đổ 4 ô Dashboard

**Files:** Modify `src/pages/DashboardPage.vue`; Test `src/pages/DashboardPage.spec.ts` (tạo).

**Interfaces:** Consumes `useNewMoldKpi`, `NgTrialBarList`, `DelayListLink`.

- [ ] **Step 1: Test fail** — `DashboardPage.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('@/features/mold-summary', async () => ({
  useMoldSummary: () => ({ summary: { value: { total:5, byStage:{ production:3, develop:2 }, byStatus:{} } }, isLoading:{ value:false }, isError:{ value:false } }),
  useNewMoldKpi: () => ({ kpi: { value: { total:8, onTime:6, delayed:2, topNgTrials:[{ moldId:1, code:'K_A', name:'A', ngCount:3 }] } }, isLoading:{ value:false }, isError:{ value:false } }),
  ChartPlaceholder: { template: '<div />' },
  NgTrialBarList: { name:'NgTrialBarList', props:['items'], template:'<div class="ng-stub" />' },
  DelayListLink: { name:'DelayListLink', props:['count'], template:'<div class="delay-stub" />' },
}))
import DashboardPage from './DashboardPage.vue'
describe('DashboardPage', () => {
  it('đổ onTime/delayed + 2 component KPI', () => {
    const w = mount(DashboardPage, { global: { stubs: { WarningBox: true, StatCard: { props:['value'], template:'<div class="stat">{{ value }}</div>' } } } })
    const text = w.text()
    expect(text).toContain('6'); expect(text).toContain('2')
    expect(w.find('.ng-stub').exists()).toBe(true); expect(w.find('.delay-stub').exists()).toBe(true)
  })
})
```
> Điều chỉnh mock cho khớp cách DashboardPage import (barrel `@/features/mold-summary` cho useNewMoldKpi/NgTrialBarList/DelayListLink; `ChartPlaceholder` import trực tiếp `./ui/ChartPlaceholder.vue` — vẫn để nguyên khối Khuôn MP).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/pages/DashboardPage.spec.ts`.

- [ ] **Step 3: Implement** — `DashboardPage.vue`: import `useNewMoldKpi`, `NgTrialBarList`, `DelayListLink` từ `@/features/mold-summary`; `const { kpi } = useNewMoldKpi()`; helper `kpiVal(v) => v ?? '—'`. Khối Khuôn mới:
  - "Tổng số" `:value="kpiVal(kpi?.total)"` (spec: total=develop+handover).
  - "Đúng kế hoạch" `:value="kpiVal(kpi?.onTime)"` (bỏ `value-color="#999999"`).
  - "Bị chậm" `:value="kpiVal(kpi?.delayed)"` (bỏ value-color).
  - Thay ChartPlaceholder "Thử nhiều lần nhất" → `<NgTrialBarList :items="kpi?.topNgTrials ?? []" />`.
  - Thay ChartPlaceholder "Danh mục khuôn bị chậm" → `<DelayListLink :count="kpi?.delayed ?? 0" />`.

- [ ] **Step 4: Pass + typecheck** — spec PASS; typecheck PASS.

- [ ] **Step 5: Commit**
```bash
git add src/pages/DashboardPage.vue src/pages/DashboardPage.spec.ts
git commit -m "feat(fe): do 4 o KPI khoi Khuon moi tren Dashboard"
```

---

## Task 7: FE — Filter `delayed` + toggle MoldListPage (verify cuối)

**Files:** Modify `src/features/mold-list/model/useMoldList.ts`, `api/moldListApi.ts`, `src/pages/MoldListPage.vue`; Test `MoldListPage.spec.ts`.

**Interfaces:** Consumes `AppCheckbox`, `useRoute`/`useRouter`, BE `?delayed=true`.

- [ ] **Step 1: Cập nhật test** — `MoldListPage.spec.ts` thêm (mock router có `route.query.delayed`):
```ts
it('đọc ?delayed=1 → hiện toggle bị chậm', async () => {
  const w = mount(MoldListPage, { props: { stage: 'develop', title: 'Danh mục khuôn mới' } /* + router mock */ })
  await flushPromises()
  expect(w.text()).toContain('Chỉ hiện bị chậm')
})
```
> Điều chỉnh theo hạ tầng mock router của `MoldListPage.spec.ts` (nếu chưa mock, `vi.mock('vue-router', …)` trả `useRoute`/`useRouter` giả).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/pages/MoldListPage.spec.ts`.

- [ ] **Step 3a: useMoldList + api** — `useMoldList.ts` thêm param 4 `delayed: MaybeRefOrGetter<boolean> = false` + `delayed: toValue(delayed) || undefined` vào `params`. `moldListApi.ts` `MoldListParams` thêm `delayed?: boolean`.

- [ ] **Step 3b: MoldListPage** — import `useRoute`/`useRouter` (vue-router) + `AppCheckbox`. `const route=useRoute(); const router=useRouter();` `const delayedOnly = ref(route.query.delayed === '1')`. Truyền `useMoldList(pageNum, keyword, () => props.stage, () => delayedOnly.value)`. `watch(delayedOnly, (v) => { pageNum.value=1; router.replace({ query: { ...route.query, delayed: v ? '1' : undefined } }) })`. Toolbar thêm `<AppCheckbox v-model="delayedOnly" label="Chỉ hiện bị chậm" />`.

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/pages/MoldListPage.spec.ts` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-list src/pages/MoldListPage.vue
git commit -m "feat(fe): filter delayed + toggle 'Chi hien bi cham' tren danh muc khuon"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/CLAUDE.md` — endpoint `/molds/new-mold-kpi` + param `delayed` (delay theo mốc đỏ).
- `mold-profile-fe/CLAUDE.md` — Dashboard đổ 4 ô KPI Khuôn mới; MoldListPage toggle delayed.
- `docs/ROADMAP.md` — feature Kế hoạch mốc thử khuôn (4 slice) xong.

## Self-check khi review
- delay = EXISTS mốc đỏ (không plan_mp_date); "khuôn mới" = develop+handover nhất quán. onTime=total−delayed. SQL H2-safe (EXISTS correlated, CURRENT_DATE). findList sửa 2 call-site. seed route migration + data.sql.
- FE: delayed boolean↔?delayed=1; NgTrialBarList tái dùng BarChart; DelayListLink link đúng; Dashboard total=kpi.total. Không commit `components.d.ts`.
- `mvn test -pl application/api` + `npm run build` xanh.

## Hoàn tất feature
Sau S4: feature Kế hoạch mốc thử khuôn XONG (S1 model+config, S2 link actual, S3 timeline ngang, S4 dashboard delay theo mốc). Nhánh cũ `feat/new-mold-kpi` bỏ (không merge).
