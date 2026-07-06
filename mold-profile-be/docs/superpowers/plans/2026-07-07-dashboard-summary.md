# Dashboard v1 — Thống kê đếm khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng màn Tổng hợp (Dashboard) hiển thị số đếm khuôn thật (Khuôn MP/production + Khuôn mới/develop) qua endpoint `GET /molds/summary`, khung 2 khối bám prototype, phần chưa có data để placeholder.

**Architecture:** BE thêm 1 endpoint đọc-thuần `GET /molds/summary` đếm khuôn GROUP BY stage/status (custom mapper, không N+1) → response `{total, byStage, byStatus}`. FE thêm feature `mold-summary` (api + composable) + `DashboardPage` 2 khối dùng `StatCard` (mở rộng prop `sub`) + `ChartPlaceholder` (mới); route `dashboard` trỏ sang page thật.

**Tech Stack:** BE — Spring Boot 3.3.5, Java 21, MyBatis, H2 test. FE — Vue 3.5 + Vite, Nuxt UI v3, TanStack Query, TypeScript.

## Global Constraints

- **Ngôn ngữ artifact người dùng:** tiếng Việt. Copy UI khớp prototype (nhãn VN + sub EN).
- **BE Feature CRUD pattern:** path ở `endpoint.yml` + SpEL; `@PreAuthorize("hasAuthority('mold.view')")`; aggregation GROUP BY không biểu diễn được bằng generated Criteria → custom mapper viết tay (không `@Mapper`) + XML cùng package + resultMap + projection ở `entity/projection/`; `@Operation(summary=...)`.
- **route_permissions servletPath** (không `/api/v1`): route mới `/molds/summary` PHẢI seed cả **migration prod** LẪN **`data.sql` test** → `mold.view` (permission_id 4), nếu không → **403 âm thầm**.
- **Path collision:** `/molds/summary` vs `/molds/{id}` (detail) — Spring MVC ưu tiên exact match nên an toàn ở routing; nhưng RBAC filter cần seed `/molds/summary` riêng.
- **Migration mới:** timestamp > `20260706120000`; dùng `20260707000000_route_mold_summary.sql`; format `-- //` + `-- //@UNDO`; seed idempotent `WHERE NOT EXISTS`.
- **Đếm chỉ số key hợp lệ:** `byStage` = đủ 5 key `EMoldStage` (thiếu → 0); `byStatus` = đủ 4 key `EMoldStatus` (thiếu → 0; key lạ bỏ qua); `total` = tổng count theo stage.
- **StatCard đổi phải ADDITIVE** (thêm `sub?`, không phá props cũ `label/value/valueColor/big`; consumer cũ nếu có vẫn chạy).
- **FE verify:** `npm run typecheck` + `npm test` + (task cuối) `npm run build` xanh. KHÔNG commit `components.d.ts`.
- **BE verify (JDK 21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; `mvn test -pl application/api` (cwd `mold-profile-be/`).
- **Prototype:** `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` dòng 183. StatCard hộp olive `#e8ecdf`/`#c8ccbe`; chart box white border `#d4d6ce`.

---

## File Structure

**Backend:**
- `entity/.../projection/MoldCountByKey.java` — **tạo**: projection `{key, count}` cho GROUP BY.
- `persistence/.../dao/custom/CustomMoldMapper.java` + `.xml` — **sửa**: thêm `countByStage()` + `countByStatus()`.
- `dto/.../mold/response/MoldSummaryResponse.java` — **tạo**: response `{total, byStage, byStatus}`.
- `business/business-interface/.../service/mold/MoldService.java` + impl — **sửa**: `getSummary()`.
- `application/api/.../api/controller/mold/MoldController.java` — **sửa**: handler `summary()`.
- `application/api/src/main/resources/endpoint.yml` — **sửa**: `mold.summary`.
- `mybatis-schema-migration/.../scripts/20260707000000_route_mold_summary.sql` — **tạo**: seed route.
- `application/api/src/test/resources/data.sql` — **sửa**: seed route `/molds/summary`.
- `MoldControllerIntegrationTest.java` — **sửa**: test summary + 403.

**Frontend:**
- `src/shared/components/StatCard.vue` — **sửa**: thêm prop `sub?`.
- `src/shared/components/StatCard.spec.ts` — **tạo**.
- `src/entities/mold/model/moldSummary.ts` + `index.ts` — **tạo/sửa**: type `MoldSummary`.
- `src/features/mold-summary/{api,model,ui,index}` — **tạo**: api + composable + `ChartPlaceholder`.
- `src/pages/DashboardPage.vue` — **tạo**.
- `src/app/router/index.ts` — **sửa**: route `dashboard` → DashboardPage.

---

## Task 1: Backend — endpoint `GET /molds/summary` (đếm khuôn)

**Files:**
- Create: `mold-profile-be/entity/src/main/java/vn/htmp/moldprofile/entity/projection/MoldCountByKey.java`
- Modify: `mold-profile-be/persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldMapper.java` + `CustomMoldMapper.xml`
- Create: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/mold/response/MoldSummaryResponse.java`
- Modify: `business/business-interface/.../service/mold/MoldService.java` + `business-implementation/.../service/impl/mold/MoldServiceImpl.java`
- Modify: `application/api/.../api/controller/mold/MoldController.java`
- Modify: `application/api/src/main/resources/endpoint.yml`
- Create: `mybatis-schema-migration/.../scripts/20260707000000_route_mold_summary.sql`
- Modify: `application/api/src/test/resources/data.sql`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `EMoldStage.values()/getCode()`, `EMoldStatus.values()/getCode()/isValid()` (đã có).
- Produces: `MoldCountByKey{String key; Long count}`; `CustomMoldMapper.countByStage(): List<MoldCountByKey>` + `countByStatus()`; `MoldService.getSummary(): MoldSummaryResponse`; `MoldSummaryResponse.SummaryData{long total; Map<String,Long> byStage; Map<String,Long> byStatus}`; endpoint `GET /molds/summary` (`mold.view`).

- [ ] **Step 1: Viết test thất bại**

Thêm vào `MoldControllerIntegrationTest.java` (dùng helper `admin()`/`noMoldPermission()` sẵn có + `.servletPath(...)` bắt buộc cho RBAC filter):
```java
@Test
void summaryReturnsStageAndStatusCounts() throws Exception {
    mockMvc.perform(get("/molds/summary").servletPath("/molds/summary")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.total").value(2))
            .andExpect(jsonPath("$.data.byStage.production").value(1))
            .andExpect(jsonPath("$.data.byStage.develop").value(1))
            .andExpect(jsonPath("$.data.byStage.storage").value(0))
            .andExpect(jsonPath("$.data.byStatus.active").value(2))
            .andExpect(jsonPath("$.data.byStatus.repair").value(0));
}

@Test
void summaryDeniedWithoutPermission() throws Exception {
    mockMvc.perform(get("/molds/summary").servletPath("/molds/summary")
                    .header("Authorization", "Bearer " + noMoldPermission()))
            .andExpect(status().isForbidden());
}
```
> Seed `data.sql`: mold 1 (production/active) + mold 2 (develop/active) → total=2. `@AfterEach` dọn `K_W%` nên các mold test khác không nhiễu. Nếu vẫn nhiễu (residue), đổi sang matcher `greaterThanOrEqualTo` cho production/develop/total.

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#summaryReturnsStageAndStatusCounts` (JAVA_HOME=JDK21)
Expected: FAIL — endpoint chưa có (404/no-handler) hoặc 403 (route chưa seed).

- [ ] **Step 3a: Projection**

Create `entity/.../projection/MoldCountByKey.java`:
```java
package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection {key, count} cho query đếm khuôn GROUP BY (stage/status). */
@Data
public class MoldCountByKey {
    private String key;
    private Long count;
}
```

- [ ] **Step 3b: Custom mapper — 2 query GROUP BY**

`CustomMoldMapper.java` — thêm import + 2 method:
```java
import vn.htmp.moldprofile.entity.projection.MoldCountByKey;
```
```java
    /** Đếm khuôn active GROUP BY stage → [{key=stage, count}]. */
    List<MoldCountByKey> countByStage();

    /** Đếm khuôn active (status NOT NULL) GROUP BY status → [{key=status, count}]. */
    List<MoldCountByKey> countByStatus();
```
`CustomMoldMapper.xml` — thêm resultMap + 2 select (alias cột `grp`/`cnt` vì `key` là từ khoá SQL):
```xml
    <resultMap id="CountByKey" type="vn.htmp.moldprofile.entity.projection.MoldCountByKey">
        <result column="grp" property="key" jdbcType="VARCHAR"/>
        <result column="cnt" property="count" jdbcType="BIGINT"/>
    </resultMap>

    <select id="countByStage" resultMap="CountByKey">
        SELECT stage AS grp, COUNT(*) AS cnt
        FROM molds
        WHERE del_flag = 0
        GROUP BY stage
    </select>

    <select id="countByStatus" resultMap="CountByKey">
        SELECT status AS grp, COUNT(*) AS cnt
        FROM molds
        WHERE del_flag = 0 AND status IS NOT NULL
        GROUP BY status
    </select>
```

- [ ] **Step 3c: Response DTO**

Create `dto/.../mold/response/MoldSummaryResponse.java` (new file → khai `@EqualsAndHashCode(callSuper=false)` cho đúng convention DTO mới, tránh warning):
```java
package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.Map;

/** Response GET /molds/summary — số đếm khuôn theo stage/status (Dashboard). */
@Data
@EqualsAndHashCode(callSuper = false)
public class MoldSummaryResponse extends RESPONSE {

    @JsonProperty("data")
    private SummaryData data;

    public static MoldSummaryResponse of(long total, Map<String, Long> byStage, Map<String, Long> byStatus) {
        MoldSummaryResponse r = new MoldSummaryResponse();
        SummaryData d = new SummaryData();
        d.setTotal(total);
        d.setByStage(byStage);
        d.setByStatus(byStatus);
        r.setData(d);
        return r;
    }

    @Data
    public static class SummaryData {
        private long total;
        private Map<String, Long> byStage;
        private Map<String, Long> byStatus;
    }
}
```

- [ ] **Step 3d: Service**

`MoldService.java` — thêm:
```java
    /** Thống kê đếm khuôn theo stage/status (Dashboard). */
    vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse getSummary();
```
`MoldServiceImpl.java` — thêm import + impl (dùng `customMoldMapper` đã inject):
```java
import vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse;
import vn.htmp.moldprofile.entity.projection.MoldCountByKey;
import vn.htmp.moldprofile.framework.enums.EMoldStage;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;
import java.util.LinkedHashMap;
```
```java
    @Override
    public MoldSummaryResponse getSummary() {
        // byStage: khởi tạo đủ 5 key enum = 0 rồi ghi đè theo kết quả GROUP BY.
        Map<String, Long> byStage = new LinkedHashMap<>();
        for (EMoldStage s : EMoldStage.values()) {
            byStage.put(s.getCode(), 0L);
        }
        long total = 0L;
        for (MoldCountByKey row : customMoldMapper.countByStage()) {
            if (row.getKey() != null) {
                byStage.merge(row.getKey(), row.getCount(), Long::sum);
                total += row.getCount();
            }
        }
        // byStatus: đủ 4 key EMoldStatus = 0; chỉ nhận key thuộc enum (bỏ key lạ).
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (EMoldStatus s : EMoldStatus.values()) {
            byStatus.put(s.getCode(), 0L);
        }
        for (MoldCountByKey row : customMoldMapper.countByStatus()) {
            if (row.getKey() != null && EMoldStatus.isValid(row.getKey())) {
                byStatus.put(row.getKey(), row.getCount());
            }
        }
        log.info("MoldSummary total={} production={} develop={}",
                total, byStage.get("production"), byStage.get("develop"));
        return MoldSummaryResponse.of(total, byStage, byStatus);
    }
```

- [ ] **Step 3e: endpoint.yml + controller**

`endpoint.yml` — dưới `mold:` thêm (cạnh `export`):
```yaml
    summary:    /molds/summary
```
`MoldController.java` — thêm import + handler:
```java
import vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse;
```
```java
    @Operation(summary = "Thống kê tổng hợp khuôn (đếm theo stage/status) — Dashboard")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.summary}")
    public ResponseEntity<MoldSummaryResponse> summary() {
        return ResponseEntity.ok(moldService.getSummary());
    }
```

- [ ] **Step 3f: Migration + data.sql route seed**

Create `20260707000000_route_mold_summary.sql`:
```sql
-- // route_mold_summary
-- Dashboard v1: route thống kê tổng hợp khuôn (servletPath, không /api/v1) → mold.view.

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/summary', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.view'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp
                   WHERE rp.http_method = 'GET' AND rp.path_pattern = '/molds/summary');

-- //@UNDO
DELETE FROM route_permissions WHERE http_method = 'GET' AND path_pattern = '/molds/summary';
```
`data.sql` — cạnh dòng seed `/molds/export` thêm:
```sql
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/molds/summary', 4, 'system', 'system');
```

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` (JAVA_HOME=JDK21)
Expected: tất cả PASS (gồm 2 test summary + các test cũ). Nếu compile persistence/business, build `-am` phù hợp.

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/entity mold-profile-be/persistence mold-profile-be/dto mold-profile-be/business mold-profile-be/application/api mold-profile-be/mybatis-schema-migration
git commit -m "feat(be): endpoint GET /molds/summary dem khuon theo stage/status (dashboard)"
```

---

## Task 2: FE — StatCard thêm prop `sub`

**Files:**
- Modify: `mold-profile-fe/src/shared/components/StatCard.vue`
- Test: `mold-profile-fe/src/shared/components/StatCard.spec.ts` (tạo mới)

**Interfaces:**
- Produces: `StatCard` props `{ label, value, valueColor?, big?, sub? }` — `sub?: string` render dòng nhãn EN nhỏ `#888888`; không truyền → không render.

- [ ] **Step 1: Viết test thất bại**

Create `StatCard.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StatCard from './StatCard.vue'

describe('StatCard', () => {
  it('render label + value', () => {
    const w = mount(StatCard, { props: { label: 'Tổng số khuôn', value: 248 } })
    expect(w.text()).toContain('Tổng số khuôn')
    expect(w.text()).toContain('248')
  })
  it('render sub (nhãn EN) khi có', () => {
    const w = mount(StatCard, { props: { label: 'Tổng số khuôn', value: 248, sub: 'Total tooling' } })
    expect(w.text()).toContain('Total tooling')
  })
  it('không render sub khi không truyền', () => {
    const w = mount(StatCard, { props: { label: 'X', value: '—' } })
    expect(w.text()).not.toContain('Total tooling')
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run (cwd `mold-profile-fe`): `npm test -- --run src/shared/components/StatCard.spec.ts`
Expected: FAIL ở case "render sub" (chưa có prop/markup `sub`).

- [ ] **Step 3: Thêm prop `sub` + render**

Thay toàn bộ `StatCard.vue`:
```vue
<script setup lang="ts">
/**
 * KPI dashboard theo prototype: nhãn (ngoài) + hộp giá trị nền olive với số lớn.
 * `sub` = nhãn tiếng Anh nhỏ dưới nhãn chính (vd "Total tooling").
 * `big` = số 36px (KPI chính); mặc định 28px. `valueColor` = màu số (mặc định #2d2d2d).
 */
withDefaults(
  defineProps<{ label: string; value: string | number; valueColor?: string; big?: boolean; sub?: string }>(),
  { valueColor: '#2d2d2d', big: false },
)
</script>

<template>
  <div class="flex flex-col">
    <span class="text-[12px] text-ink-soft">{{ label }}</span>
    <span v-if="sub" class="text-[11px] text-[#888888]">{{ sub }}</span>
    <div
      class="mt-1.5 flex min-h-[90px] items-center justify-center rounded-md border border-[#c8ccbe] bg-[#e8ecdf] p-3.5"
    >
      <span
        class="font-bold tabular-nums"
        :class="big ? 'text-[36px]' : 'text-[28px]'"
        :style="{ color: valueColor }"
      >
        {{ value }}
      </span>
    </div>
  </div>
</template>
```

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/shared/components/StatCard.spec.ts` → PASS (3/3).
Run: `npm run typecheck` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/shared/components/StatCard.vue src/shared/components/StatCard.spec.ts
git commit -m "feat(fe): StatCard them prop sub (nhan EN) khop prototype dashboard"
```

---

## Task 3: FE — MoldSummary type + feature `mold-summary` (api + composable)

**Files:**
- Create: `mold-profile-fe/src/entities/mold/model/moldSummary.ts`
- Modify: `mold-profile-fe/src/entities/mold/index.ts`
- Create: `mold-profile-fe/src/features/mold-summary/api/moldSummaryApi.ts`
- Create: `mold-profile-fe/src/features/mold-summary/model/useMoldSummary.ts`
- Create: `mold-profile-fe/src/features/mold-summary/index.ts`
- Test: `mold-profile-fe/src/features/mold-summary/api/moldSummaryApi.spec.ts`

**Interfaces:**
- Produces: `interface MoldSummary { total: number; byStage: Record<string, number>; byStatus: Record<string, number> }`; `fetchMoldSummary(): Promise<MoldSummary>` (GET /molds/summary, unwrap `.data.data`); `useMoldSummary()` → `{ summary: Ref<MoldSummary|null>, isLoading, isError }` (query key `['mold-summary']`).

- [ ] **Step 1: Viết test thất bại**

Create `moldSummaryApi.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'

vi.mock('@/shared/api/httpClient', () => ({
  httpClient: {
    get: vi.fn().mockResolvedValue({
      data: { data: { total: 5, byStage: { production: 3, develop: 2 }, byStatus: { active: 5 } } },
    }),
  },
}))

import { fetchMoldSummary } from './moldSummaryApi'

describe('fetchMoldSummary', () => {
  it('unwrap envelope .data.data', async () => {
    const s = await fetchMoldSummary()
    expect(s.total).toBe(5)
    expect(s.byStage.production).toBe(3)
    expect(s.byStatus.active).toBe(5)
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/features/mold-summary/api/moldSummaryApi.spec.ts`
Expected: FAIL — module chưa tồn tại.

- [ ] **Step 3a: Type + barrel**

Create `entities/mold/model/moldSummary.ts`:
```ts
/** Thống kê đếm khuôn (khớp BE MoldSummaryResponse.SummaryData). */
export interface MoldSummary {
  total: number
  /** Đếm theo stage — key = mã EMoldStage (develop/handover/production/maintenance/storage). */
  byStage: Record<string, number>
  /** Đếm theo status — key = mã EMoldStatus (active/maintenance/repair/stopped). */
  byStatus: Record<string, number>
}
```
`entities/mold/index.ts` — thêm:
```ts
export type { MoldSummary } from './model/moldSummary'
```

- [ ] **Step 3b: API**

Create `features/mold-summary/api/moldSummaryApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldSummary } from '@/entities/mold'

/** Thống kê đếm khuôn cho Dashboard. GET /molds/summary. */
export async function fetchMoldSummary(): Promise<MoldSummary> {
  const { data } = await httpClient.get<{ data: MoldSummary }>('/molds/summary')
  return data.data
}
```

- [ ] **Step 3c: Composable + barrel**

Create `features/mold-summary/model/useMoldSummary.ts`:
```ts
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { MoldSummary } from '@/entities/mold'
import { fetchMoldSummary } from '../api/moldSummaryApi'

/** Server-state thống kê khuôn. Query key ['mold-summary'] (staleTime 30s toàn cục). */
export function useMoldSummary() {
  const query = useQuery({ queryKey: ['mold-summary'], queryFn: fetchMoldSummary })
  return {
    summary: computed<MoldSummary | null>(() => query.data.value ?? null),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
```
Create `features/mold-summary/index.ts` (CHỈ 2 export — `ChartPlaceholder` thêm ở Task 4 để Task 3 typecheck xanh độc lập):
```ts
export { fetchMoldSummary } from './api/moldSummaryApi'
export { useMoldSummary } from './model/useMoldSummary'
```

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/features/mold-summary/api/moldSummaryApi.spec.ts` → PASS.
Run: `npm run typecheck` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/entities/mold src/features/mold-summary
git commit -m "feat(fe): MoldSummary type + feature mold-summary (api + composable)"
```

---

## Task 4: FE — ChartPlaceholder + DashboardPage + router

**Files:**
- Create: `mold-profile-fe/src/features/mold-summary/ui/ChartPlaceholder.vue`
- Modify: `mold-profile-fe/src/features/mold-summary/index.ts` (thêm export ChartPlaceholder)
- Create: `mold-profile-fe/src/pages/DashboardPage.vue`
- Modify: `mold-profile-fe/src/app/router/index.ts`
- Test: `mold-profile-fe/src/pages/DashboardPage.spec.ts`

**Interfaces:**
- Consumes: `useMoldSummary()` (Task 3), `StatCard` (Task 2, prop `sub`), `WarningBox`.
- Produces: `ChartPlaceholder` props `{ title: string; sub: string }`; route `dashboard` → `DashboardPage`.

- [ ] **Step 1: Viết test thất bại**

Create `DashboardPage.spec.ts` (mock composable barrel; `ChartPlaceholder` import theo đường dẫn trực tiếp nên KHÔNG bị mock → render thật):
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'

vi.mock('@/features/mold-summary', () => ({
  useMoldSummary: () => ({
    summary: { value: { total: 280, byStage: { production: 248, develop: 32 }, byStatus: {} } },
    isLoading: { value: false },
    isError: { value: false },
  }),
}))

import DashboardPage from './DashboardPage.vue'

describe('DashboardPage', () => {
  it('render 2 khối + 2 số tổng thật + placeholder', () => {
    const w = mount(DashboardPage)
    const text = w.text()
    expect(text).toContain('Khuôn MP')
    expect(text).toContain('Khuôn mới')
    expect(text).toContain('248') // production
    expect(text).toContain('32') // develop
    expect(text).toContain('Chưa có dữ liệu')
    expect(text).toContain('—') // thẻ no-data
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/pages/DashboardPage.spec.ts`
Expected: FAIL — `DashboardPage.vue` chưa tồn tại.

- [ ] **Step 3a: ChartPlaceholder + export**

Create `features/mold-summary/ui/ChartPlaceholder.vue`:
```vue
<script setup lang="ts">
/** Ô biểu đồ chưa có data (Dashboard v1) — thay bằng BarChart thật khi #60 có data lỗi/thử khuôn. */
defineProps<{ title: string; sub: string }>()
</script>

<template>
  <div class="rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">{{ title }}</div>
    <div class="text-[11px] text-[#888888]">{{ sub }}</div>
    <div class="mt-2 flex min-h-[160px] items-center justify-center text-[13px] text-muted">
      Chưa có dữ liệu
    </div>
  </div>
</template>
```
`features/mold-summary/index.ts` — thêm:
```ts
export { default as ChartPlaceholder } from './ui/ChartPlaceholder.vue'
```

- [ ] **Step 3b: DashboardPage**

Create `pages/DashboardPage.vue`:
```vue
<script setup lang="ts">
import { useMoldSummary } from '@/features/mold-summary'
import ChartPlaceholder from '@/features/mold-summary/ui/ChartPlaceholder.vue'
import StatCard from '@/shared/components/StatCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'

const { summary, isLoading, isError } = useMoldSummary()

/** Số đếm theo stage; "…" khi đang tải; 0 khi thiếu key. */
function stageCount(stage: string): string {
  if (isLoading.value) return '…'
  return String(summary.value?.byStage?.[stage] ?? 0)
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <WarningBox v-if="isError" title="Không tải được thống kê">
      Vui lòng thử lại sau.
    </WarningBox>

    <!-- Khối 1: Khuôn MP -->
    <section class="rounded-lg border border-line bg-white p-5">
      <h2 class="mb-4 text-[14px] font-bold text-ink">Khuôn MP – Mass production tooling</h2>
      <div class="mb-4 grid grid-cols-3 gap-3">
        <StatCard label="Tổng số khuôn" sub="Total tooling" :value="stageCount('production')" big />
        <StatCard label="Khuôn NG" sub="NG tooling" value="—" value-color="#999999" />
        <StatCard label="NG chạy được / không chạy được" sub="NG can / cannot run" value="—" value-color="#999999" />
      </div>
      <div class="grid grid-cols-2 gap-3">
        <ChartPlaceholder title="Danh mục 10 lỗi hay xảy ra" sub="Top 10 NG by category" />
        <ChartPlaceholder title="Danh mục 10 khuôn hay lỗi" sub="Top 10 NG by tooling" />
      </div>
    </section>

    <!-- Khối 2: Khuôn mới -->
    <section class="rounded-lg border border-line bg-white p-5">
      <h2 class="mb-4 text-[14px] font-bold text-ink">Khuôn mới – Development tooling</h2>
      <div class="mb-4 grid grid-cols-3 gap-3">
        <StatCard label="Tổng số" sub="Total tooling" :value="stageCount('develop')" big />
        <StatCard label="Đúng kế hoạch" sub="One time" value="—" value-color="#999999" />
        <StatCard label="Bị chậm" sub="Delay" value="—" value-color="#999999" />
      </div>
      <div class="grid grid-cols-2 gap-3">
        <ChartPlaceholder title="Thử nhiều lần nhất" sub="Top 10 NG trial time" />
        <ChartPlaceholder title="Danh mục khuôn bị chậm" sub="Delay tooling list" />
      </div>
    </section>
  </div>
</template>
```

- [ ] **Step 3c: Router**

`router/index.ts` — route `dashboard` đổi `component`:
```ts
  {
    path: '/',
    name: 'dashboard',
    component: () => import('@/pages/DashboardPage.vue'),
    meta: { title: 'Màn hình tổng', requiresAuth: true },
  },
```

- [ ] **Step 4: Chạy test + typecheck + build**

Run: `npm test -- --run src/pages/DashboardPage.spec.ts` → PASS.
Run: `npm run typecheck` → PASS. Run: `npm test -- --run` → toàn bộ PASS. Run: `npm run build` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/features/mold-summary src/pages/DashboardPage.vue src/app/router/index.ts
git commit -m "feat(fe): DashboardPage 2 khoi + ChartPlaceholder + wiring route dashboard"
```

---

## Cập nhật tài liệu (trước PR)

- `mold-profile-be/CLAUDE.md` — thêm endpoint `GET /molds/summary` (thống kê đếm khuôn) vào danh sách endpoint mold.
- `mold-profile-fe/CLAUDE.md` — route `dashboard` (`/`) đã build (DashboardPage v1); feature `mold-summary`; StatCard thêm prop `sub`.
- `docs/ROADMAP.md` — ghi Dashboard v1 (đếm khuôn) đã làm; Dashboard NG đầy đủ (#60) vẫn còn (NG/lỗi/thử khuôn).

## Self-check khi review
- Route `/molds/summary` seed cả migration prod LẪN data.sql (không → 403).
- Đếm không N+1 (2 query GROUP BY, không lặp per-mold).
- `byStage` đủ 5 key / `byStatus` đủ 4 key (thiếu → 0); `total` = tổng stage.
- StatCard đổi additive (prop `sub` mới, consumer cũ không vỡ).
- DashboardPage: 2 số tổng thật (production/develop), còn lại "—" + "Chưa có dữ liệu".
- `npm run build` + `mvn test -pl application/api` xanh; KHÔNG commit `components.d.ts`.

## Ngoài phạm vi (defer → #60)
NG/lỗi/thử khuôn/đúng-kế-hoạch/bị-chậm; thẻ ghép 2 số; `BarChart` thật; filter list theo status.
