# Kế hoạch mốc thử khuôn — SLICE 3 (Timeline ngang) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Hiển thị timeline NGANG các mốc kế hoạch (chấm + code + ngày Kế hoạch/Thực tế, báo ĐỎ mốc trễ) đặt trên timeline dọc chi tiết trong tab Thử khuôn.

**Architecture:** Thuần FE. `MilestoneTimeline.vue` (feature `mold-milestone`) đọc `milestones` (đã có cờ `late` do BE suy runtime từ S1) và vẽ hàng ngang; nhúng vào `MoldTrialTab` (đã có sẵn `milestones` từ `useMoldMilestones` sau S2). KHÔNG đổi BE. KHÔNG delay dashboard (S4).

**Tech Stack:** Vue 3.5 + Vite + TanStack Query + vitest. Không thêm thư viện.

## Global Constraints

- **Spec §4.3:** vẽ theo `seq`: hàng chấm nối bằng đường ngang; dưới mỗi chấm `code` + `Kế hoạch: dd-mm` + `Thực tế: dd-mm` (nếu có); **mốc đỏ** (`late=true`) → chấm + text đỏ `#c0392b`; cuộn ngang `overflow-x-auto` khi nhiều mốc; rỗng → "Chưa có kế hoạch mốc". Giống `nghiep_vu/Nhom_khuon_moi/timelinengang.png`.
- **`late` do BE tính** (§2.4, 2 nhánh: actual>plan / chưa làm & plan<today) — FE **chỉ đọc** `m.late` boolean, KHÔNG tính lại.
- **Type:** `Milestone` (`@/entities/milestone`): `{id, code, label:string|null, seq, planDate:string|null, actualDate:string|null, trialId, late:boolean}`. `planDate`/`actualDate` là chuỗi ISO (BE cột DATE) — format **KHÔNG cắt 10 ký tự** (bài học `toDateInput`), dùng `new Date().getDate()/getMonth()` local.
- **Style bám `TrialTimeline`/tokens:** empty `text-sm text-muted`; chấm thường `bg-brand-500`, đỏ `bg-[#c0392b]`; code `text-[12px] font-semibold text-ink`; ngày `text-[11px] text-muted`; đường nối `bg-brand-500/40`.
- **Đặt component ở `features/mold-milestone/ui/`** (export qua barrel `@/features/mold-milestone`), import vào `MoldTrialTab`. KHÔNG commit `components.d.ts`.
- **Verify FE:** `npm run typecheck`+`npm test -- --run`+`npm run build` (cwd `mold-profile-fe/`).

---

## File Structure
- `src/features/mold-milestone/ui/MilestoneTimeline.vue` + `MilestoneTimeline.spec.ts` — **tạo**.
- `src/features/mold-milestone/index.ts` — **sửa** (+export MilestoneTimeline).
- `src/features/mold-trial/ui/MoldTrialTab.vue` + `MoldTrialTab.spec.ts` — **sửa** (nhúng + mock).

---

## Task 1: FE — Component `MilestoneTimeline`

**Files:**
- Create: `src/features/mold-milestone/ui/MilestoneTimeline.vue`
- Modify: `src/features/mold-milestone/index.ts`
- Test: `src/features/mold-milestone/ui/MilestoneTimeline.spec.ts`

**Interfaces:**
- Consumes: `Milestone` (`@/entities/milestone`).
- Produces: `MilestoneTimeline` prop `{ milestones: Milestone[]; loading?: boolean }` — hàng ngang mốc, đỏ theo `late`.

- [ ] **Step 1: Test fail** — `MilestoneTimeline.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MilestoneTimeline from './MilestoneTimeline.vue'
import type { Milestone } from '@/entities/milestone'
const ms: Milestone[] = [
  { id:1, code:'T0', label:null, seq:0, planDate:'2026-10-21', actualDate:'2026-10-23', trialId:1, late:true },
  { id:2, code:'T1', label:null, seq:1, planDate:'2026-11-21', actualDate:null, trialId:null, late:false },
]
describe('MilestoneTimeline', () => {
  it('render code + ngày KH/TT + mốc trễ đỏ', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: ms } })
    const text = w.text()
    expect(text).toContain('T0')
    expect(text).toContain('21-10') // plan dd-mm
    expect(text).toContain('23-10') // actual dd-mm
    // mốc T0 late → có màu đỏ #c0392b trong markup
    expect(w.html()).toContain('#c0392b')
  })
  it('mốc chưa có actual → không hiện dòng Thực tế', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[1]!] } })
    expect(w.text()).not.toContain('TT')
  })
  it('rỗng → gợi ý', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [] } })
    expect(w.text()).toContain('Chưa có kế hoạch mốc')
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-milestone/ui/MilestoneTimeline.spec.ts`.

- [ ] **Step 3: Implement** — `MilestoneTimeline.vue`:
```vue
<script setup lang="ts">
import type { Milestone } from '@/entities/milestone'

defineProps<{ milestones: Milestone[]; loading?: boolean }>()

// Format ISO (BE cột DATE) → 'dd-mm' theo giờ local (KHÔNG cắt 10 ký tự — lệch ngày giờ VN).
function fmtShort(d: string | null): string {
  if (!d) return '—'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return '—'
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${p(dt.getDate())}-${p(dt.getMonth() + 1)}`
}
const RED = '#c0392b'
</script>

<template>
  <div class="rounded-md border border-line bg-white p-3.5">
    <div class="mb-1 text-[13px] font-semibold text-ink">Tiến độ mốc kế hoạch</div>
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!milestones.length" class="text-sm text-muted">Chưa có kế hoạch mốc.</p>
    <div v-else class="overflow-x-auto pb-1">
      <div class="flex min-w-max pt-2">
        <div v-for="(m, i) in milestones" :key="m.id" class="flex flex-col items-center px-3" style="min-width: 78px">
          <!-- code -->
          <span class="mb-1 text-[12px] font-semibold" :style="m.late ? { color: RED } : undefined" :class="!m.late && 'text-ink'">
            {{ m.code }}
          </span>
          <!-- chấm + đường nối ngang (nửa trái/phải, trừ 2 đầu) -->
          <div class="relative flex h-3 w-full items-center justify-center">
            <span v-if="i > 0" class="absolute left-0 top-1/2 h-0.5 w-1/2 -translate-y-1/2 bg-brand-500/40" />
            <span v-if="i < milestones.length - 1" class="absolute right-0 top-1/2 h-0.5 w-1/2 -translate-y-1/2 bg-brand-500/40" />
            <span class="relative z-10 size-3 rounded-full" :class="!m.late && 'bg-brand-500'" :style="m.late ? { background: RED } : undefined" />
          </div>
          <!-- ngày Kế hoạch / Thực tế -->
          <span class="mt-1.5 whitespace-nowrap text-[11px] text-muted">KH {{ fmtShort(m.planDate) }}</span>
          <span
            v-if="m.actualDate"
            class="whitespace-nowrap text-[11px]"
            :style="m.late ? { color: RED } : undefined"
            :class="!m.late && 'text-ink-soft'"
          >TT {{ fmtShort(m.actualDate) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>
```
`features/mold-milestone/index.ts` thêm: `export { default as MilestoneTimeline } from './ui/MilestoneTimeline.vue'`.

- [ ] **Step 4: Pass + typecheck** — spec PASS (3/3); `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-milestone
git commit -m "feat(fe): MilestoneTimeline (timeline ngang moc + bao do moc tre)"
```

---

## Task 2: FE — Nhúng vào MoldTrialTab (verify cuối)

**Files:**
- Modify: `src/features/mold-trial/ui/MoldTrialTab.vue`, `MoldTrialTab.spec.ts`

**Interfaces:**
- Consumes: `MilestoneTimeline`, `milestones` (đã có trong MoldTrialTab từ S2).

- [ ] **Step 1: Cập nhật test** — `MoldTrialTab.spec.ts`: bổ sung `MilestoneTimeline` vào mock barrel `@/features/mold-milestone` (hiện chỉ mock `useMoldMilestones`):
```ts
vi.mock('@/features/mold-milestone', () => ({
  useMoldMilestones: () => ({ milestones: { value: [] }, isLoading: { value: false }, save: vi.fn(), isSaving: { value: false }, saveError: { value: null } }),
  MilestoneTimeline: { name: 'MilestoneTimeline', props: ['milestones'], template: '<div class="mt-stub" />' },
}))
```
Thêm assert vào 1 test: `expect(w.find('.mt-stub').exists()).toBe(true)`.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/MoldTrialTab.spec.ts` (mount lỗi vì MilestoneTimeline chưa import / hoặc assert `.mt-stub` fail).

- [ ] **Step 3: Implement** — `MoldTrialTab.vue`:
  - Sửa import barrel (dòng có `useMoldMilestones`): `import { useMoldMilestones, MilestoneTimeline } from '@/features/mold-milestone'`.
  - Trong template, thêm `<MilestoneTimeline :milestones="milestones" />` NGAY TRƯỚC `<TrialTimeline :trials="trials" :loading="isLoading" />` (trong `<div class="flex flex-col gap-4">`).

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/features/mold-trial/ui/MoldTrialTab.spec.ts` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial
git commit -m "feat(fe): nhung MilestoneTimeline len tren timeline doc trong tab Thu khuon"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-fe/CLAUDE.md` — feature `mold-milestone` thêm `MilestoneTimeline` (timeline ngang trong tab Thử khuôn).

## Self-check khi review
- `late` đọc trực tiếp từ BE (không tính lại FE). Format ngày dd-mm không cắt 10 ký tự. Empty state đúng text. Cuộn ngang khi nhiều mốc. Đỏ `#c0392b` theo `late`.
- MoldTrialTab render MilestoneTimeline TRÊN TrialTimeline; mock spec cập nhật. Không commit `components.d.ts`.
- `npm run build` xanh.

## Ngoài phạm vi (slice sau)
S4 resume dashboard KPI Khuôn mới — đổi delay `plan_mp_date`→EXISTS mốc đỏ + hoàn tất FE (nhánh `feat/new-mold-kpi`).
