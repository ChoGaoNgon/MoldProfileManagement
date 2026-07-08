# Part A — UI ghi nhận thử NG (thống kê số to + mode theo result + nút tệp) Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`).
> **Code hiện tại:** `scratchpad/partA-fe-context.md`. Spec: `docs/superpowers/specs/2026-07-08-trial-ng-ui-and-milestone-ontime-design.md` (Part A). Nền: main `93e00a6` (trial-conditions refine đã merge). **FE thuần, KHÔNG đụng BE.**

**Goal:** Thay dòng "% giải quyết" bằng khối thống kê NG số to; bảng mode `ng` chỉ khi trial+NG (OK→basic 4 cột); nút chọn tệp có icon upload.

**Architecture:** Component `NgStat.vue` (3 ô số Tổng/Đã đóng/Chờ xử lý) thay `ngProgress` text trong `TrialTimeline`. Mode `ng` ⟺ `type==='trial' && result==='NG'`. Nút `<label>` bọc `<input type=file>` ẩn + AppIcon.

**Tech Stack:** Vue 3.5 + Vite + Tailwind + vitest.

## Global Constraints
- Mode `ng` ⟺ `trial + result==='NG'`; ngược lại `basic` (receive, trial-OK); send/fixed không bảng. (mode hiện suy từ `type` — đổi thêm điều kiện `result`.)
- NgStat: số `text-2xl font-bold tabular-nums`; icon + label (không chỉ dựa màu — rule `color-not-only`); Đã đóng xanh `#27ae60`, Chờ xử lý đỏ `#c0392b`, Tổng ink. Chỉ hiện cho trial `type==='trial'` + có conditions.
- Nút tệp: `AppIcon` SVG (KHÔNG emoji), vùng bấm ≥44px cao, `cursor-pointer`; giữ `@change` + preview thumbnail hiện có. KHÔNG commit `components.d.ts`.
- **Verify FE:** `npm run typecheck`+`npm test -- --run`+`npm run build` (cwd `mold-profile-fe/`).

---

## Task 1: `NgStat` component + thay trong TrialTimeline

**Files:** Create `src/features/mold-trial/ui/NgStat.vue` · Modify `src/features/mold-trial/ui/TrialTimeline.vue`+`.spec.ts` · Test `NgStat.spec.ts`.

**Interfaces:** `NgStat` props `{ total: number; done: number }`.

- [ ] **Step 1: Test fail** — `NgStat.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NgStat from './NgStat.vue'
describe('NgStat', () => {
  it('render tổng/đã đóng/chờ xử lý', () => {
    const w = mount(NgStat, { props: { total: 50, done: 25 } })
    const t = w.text()
    expect(t).toContain('50'); expect(t).toContain('25')
    expect(t).toContain('Vấn đề'); expect(t).toContain('Đã đóng'); expect(t).toContain('Chờ xử lý')
  })
  it('pending = total - done', () => {
    const w = mount(NgStat, { props: { total: 8, done: 3 } })
    expect(w.text()).toContain('5') // pending
  })
})
```
`TrialTimeline.spec.ts`: đổi assert "1/3"/"33%" (Task 4 refine cũ) → assert NgStat render (mock NgStat stub hoặc assert số total/done qua text); trial type='trial' 3 conditions 1 resolved → thấy NgStat với total=3, done=1.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/NgStat.spec.ts`.

- [ ] **Step 3: Implement** — `NgStat.vue`:
```vue
<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from '@/shared/components/AppIcon.vue'
const props = defineProps<{ total: number; done: number }>()
const pending = computed(() => Math.max(0, props.total - props.done))
const pct = computed(() => (props.total ? Math.round((props.done / props.total) * 100) : 0))
</script>
<template>
  <div class="flex flex-col gap-1.5">
    <div class="grid grid-cols-3 gap-2">
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="format_list_bulleted" :size="14" />Vấn đề</div>
        <div class="text-2xl font-bold tabular-nums text-ink">{{ total }}</div>
      </div>
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="check_circle" :size="14" />Đã đóng</div>
        <div class="text-2xl font-bold tabular-nums" style="color: #27ae60">{{ done }}</div>
      </div>
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="schedule" :size="14" />Chờ xử lý</div>
        <div class="text-2xl font-bold tabular-nums" style="color: #c0392b">{{ pending }}</div>
      </div>
    </div>
    <div class="h-1.5 rounded bg-line"><div class="h-full rounded" :style="{ width: pct + '%', background: '#27ae60' }" /></div>
  </div>
</template>
```
`TrialTimeline.vue`: import `NgStat`; thay khối `ngProgress` text (dòng "Đã giải quyết X/Y NG · Z%" + thanh) bằng `<NgStat v-if="t.type === 'trial' && t.conditions?.length" :total="t.conditions.length" :done="t.conditions.filter((c) => c.resolved).length" />`. Bỏ helper `ngProgress` nếu không còn dùng.

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit** — `feat(fe): NgStat 3 o so NG (Tong/Da dong/Cho xu ly) thay % progress`.

---

## Task 2: Mode bảng theo result (trial OK → basic)

**Files:** Modify `src/features/mold-trial/ui/TrialRecordModal.vue`+`.spec.ts`, `src/features/mold-trial/ui/TrialTimeline.vue`+`.spec.ts`.

**Interfaces:** Consumes `ConditionEditor`/`ConditionTable` prop `mode` (đã có từ refine).

- [ ] **Step 1: Cập nhật test** — `TrialRecordModal.spec.ts`: trial + result='OK' → ConditionEditor mode 'basic' (KHÔNG hiện "Mã lỗi"/"Nguyên nhân"); trial + result='NG' → mode 'ng' (có). `TrialTimeline.spec.ts`: trial result='OK' có conditions → ConditionTable mode basic (không cột "Tình hình giải quyết").

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/TrialRecordModal.spec.ts src/features/mold-trial/ui/TrialTimeline.spec.ts`.

- [ ] **Step 3: Implement** (bám `partA-fe-context.md`):
  - `TrialRecordModal.vue`: `ConditionEditor :mode` đổi từ `isTrial ? 'ng' : 'basic'` → `isTrial && result === 'NG' ? 'ng' : 'basic'`. (label section: `isTrial && result==='NG' ? 'Ghi nhận hiện trạng NG' : 'Ghi nhận hiện trạng'`.) Vẫn hiện ConditionEditor cho receive + trial.
  - `TrialTimeline.vue`: `ConditionTable :mode` đổi từ `t.type==='trial'?'ng':'basic'` → `t.type==='trial' && t.result==='NG' ? 'ng' : 'basic'`.

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit** — `feat(fe): mode ng chi khi trial+NG (OK -> bang 4 cot)`.

---

## Task 3: Nút chọn tệp có icon (verify cuối)

**Files:** Modify `src/features/mold-trial/ui/ConditionEditor.vue`, `src/features/mold-trial/ui/TrialRecordModal.vue`+`.spec.ts` (nếu cần), `ConditionEditor.spec.ts`.

**Interfaces:** Consumes `AppIcon`.

- [ ] **Step 1: Cập nhật test** — `ConditionEditor.spec.ts`: nút thêm tệp render text "Thêm ảnh/tài liệu" + có `<input type=file>` (ẩn); click label không lỗi. (Giữ test thêm/xóa dòng cũ.)

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/ConditionEditor.spec.ts`.

- [ ] **Step 3: Implement** — ẩn input trần + nút viền có icon (cả `ConditionEditor` per-dòng và khối "Ảnh/file đính kèm" chung của `TrialRecordModal`):
```vue
<label class="inline-flex cursor-pointer items-center gap-1.5 rounded-md border border-line px-3 py-2 text-xs font-medium text-ink hover:bg-surface">
  <AppIcon name="upload_file" :size="16" />
  Thêm ảnh/tài liệu
  <input type="file" multiple :accept="ACCEPT" class="hidden" @change="onFileChange(i, $event)" />
</label>
```
(import `AppIcon`; giữ nguyên hàm `onFileChange`/`addFiles` + preview thumbnail. Với khối chung của modal: cùng pattern, `@change` handler hiện có.)

- [ ] **Step 4: Pass + verify cuối** — spec PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit** — `feat(fe): nut chon tep co icon upload (an input tran)`.

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-fe/CLAUDE.md`: NgStat thay % progress; mode ng chỉ trial+NG; nút tệp icon.

## Self-check
- NgStat total/done/pending đúng; chỉ hiện trial NG có conditions. Mode ng ⟺ trial+NG (OK ẩn Mã lỗi/Nguyên nhân + Tình hình giải quyết). Nút tệp AppIcon SVG, input ẩn, preview giữ. Không commit `components.d.ts`. `npm run build` xanh.

## Ngoài phạm vi
Part B (mốc 3 màu). Thống kê NG toàn khuôn.
