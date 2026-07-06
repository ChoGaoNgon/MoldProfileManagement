# ToolingHub UI Fidelity Fixes — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sửa header + các component nền cho khớp prototype "i xì" (bỏ branding bịa, đúng màu/layout/font theo prototype), gỡ GaugeBar thừa.

**Architecture:** Chỉ đụng `mold-profile-fe/`. Dựng lại `AppHeader` + đổi cấu trúc `TAB_GROUPS`; chỉnh style 8 component tự viết theo giá trị đích trong spec; gỡ `GaugeBar`; cập nhật gallery `/_ui` + spec test. Không đụng backend, không đụng feature nghiệp vụ.

**Tech Stack:** Vue 3.5 + Vite + Tailwind v4 (CSS-first, token ở `main.css @theme static`) + Nuxt UI (không dùng look) + vitest/happy-dom. Spec nguồn: `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-ui-fidelity-fixes-design.md`. Branch: `feat/toolinghub-ui-fidelity`.

## Global Constraints

- **Chỉ `mold-profile-fe/`.** Verify mỗi task (cwd `mold-profile-fe/`): `npm run typecheck` + `npm test`; task cuối thêm `npm run build`. Đều 0 lỗi.
- **Giá trị đích NGUYÊN VĂN từ prototype** (đừng chế): primary `#6b6fbf`, hover `#5a5eae`, nền trang `#eef0f4`, viền `#d4d6ce`, thead `#f0f1ec`, hover hàng `#f9f9f7`, td border `#eee`, chữ chính `#2d2d2d`/data `#333`/phụ `#555`/mờ `#888`,`#999`; KPI box `#e8ecdf`/viền `#c8ccbe`; olive chart `#7a9e6e`; vàng tab `rgba(255,200,0,0.25)`; warn `#fff8e6`/`#f0d060`/`#8a6d00`/`#6b5400`; badge: ok `#27ae60`/`#eafaf1`, warn `#e67e22`/`#fef5e7`, danger `#c0392b`/`#fdecea`, neutral `#888`/`#f0f0f0`.
- Utility token có sẵn (`main.css @theme static`): `bg-brand-500/600`, `text-ink`(#2d2d2d), `text-ink-soft`(#555), `text-muted`(#888), `border-line`(#d4d6ce), `border-line-soft`(#eee), `bg-app`(#eef0f4), `bg-card`(#fff), `bg-surface`(#f9f9f7), `bg-warn`, `border-warn-line`, `text-warn-ink`, `text-olive`(#7a9e6e). Màu chưa có token → dùng arbitrary `bg-[#...]`/`text-[#...]`.
- Font Be Vietnam Pro + Material Symbols đã self-host (giữ). Icon qua `AppIcon` (Material Symbols ligature).
- KHÔNG focus-ring. Conventional commits, KHÔNG push (controller push cuối). KHÔNG commit `components.d.ts`.

## File Structure

```
mold-profile-fe/src/
  widgets/app-header/AppHeader.vue          (T1 dựng lại)
  shared/config/tokens.ts                   (T1 đổi TabItem/TAB_GROUPS)
  shared/config/tokens.spec.ts              (T1 assert en)
  shared/components/DataTable.vue           (T2 thead bg + hover)
  shared/components/SectionCard.vue         (T2 bỏ kẻ ngăn)
  shared/components/ModalShell.vue          (T2 bỏ kẻ ngăn + width 540)
  shared/components/StatCard.vue            (T3 hộp olive)
  shared/components/BarChart.vue            (T4 cột đứng + số + olive)
  shared/components/BarChart.spec.ts        (T4)
  shared/components/GaugeBar.vue            (T5 XÓA)
  shared/components/GaugeBar.spec.ts        (T5 XÓA)
  shared/components/AppButton.vue           (T6 secondary)
  shared/components/StatusBadge.vue         (T6 weight)
  shared/components/WarningBox.vue          (T6 weight)
  app/layouts/DefaultLayout.vue             (T6 padding + bg-app)
  pages/UiGalleryPage.vue                   (T3/T4/T5/T6 cập nhật theo)
```

---

### Task 1: Dựng lại Header + đổi cấu trúc TAB_GROUPS

**Files:**
- Modify: `mold-profile-fe/src/shared/config/tokens.ts`
- Modify: `mold-profile-fe/src/shared/config/tokens.spec.ts`
- Modify: `mold-profile-fe/src/widgets/app-header/AppHeader.vue`

**Interfaces:**
- Produces: `TabItem { key: string; label: string; en: string; route: string }`; `TAB_GROUPS` với tên nhóm đầy đủ + `en` mỗi tab. Header render theo prototype.

- [ ] **Step 1: Sửa test tokens trước (TDD)** — thay phần assert TAB_GROUPS trong `tokens.spec.ts`:

```ts
describe('TAB_GROUPS', () => {
  it('7 route đúng thứ tự, chỉ nhóm Khuôn mới highlight', () => {
    const routes = TAB_GROUPS.flatMap((g) => g.items.map((i) => i.route))
    expect(routes).toEqual([
      'dashboard', 'mold-list', 'maintenance', 'repair', 'location', 'dev-molds', 'dev-problems',
    ])
    expect(TAB_GROUPS.filter((g) => g.highlight).map((g) => g.label)).toEqual([
      'Khuôn mới – New tooling',
    ])
  })
  it('mỗi tab có nhãn tiếng Anh', () => {
    const allHaveEn = TAB_GROUPS.every((g) => g.items.every((i) => i.en.length > 0))
    expect(allHaveEn).toBe(true)
    expect(TAB_GROUPS[0]!.items[0]).toMatchObject({ label: 'Màn hình tổng', en: 'Dashboard' })
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- tokens.spec` → FAIL (chưa có `en`, label nhóm còn "Khuôn mới").

- [ ] **Step 3: Đổi `tokens.ts`** — thay block `TabItem`/`TabGroup`/`TAB_GROUPS` (giữ nguyên phần `BadgeKind`/`BADGE`/`badgeStyle` phía trên):

```ts
export interface TabItem {
  key: string
  /** Nhãn tiếng Việt (dòng trên trong tab). */
  label: string
  /** Nhãn tiếng Anh (dòng dưới, mờ). */
  en: string
  /** Router route name — khớp định nghĩa route. */
  route: string
}

export interface TabGroup {
  /** Tên nhóm đầy đủ hiển thị trên header (theo prototype). */
  label: string
  /** Nhóm "Khuôn mới" được highlight vàng. */
  highlight?: boolean
  items: readonly TabItem[]
}

/** 2 nhóm tab header khớp prototype ToolingHub (design/Quan Ly Khuon - Standalone.html). */
export const TAB_GROUPS: readonly TabGroup[] = [
  {
    label: 'Khuôn MP – Mass production tooling',
    items: [
      { key: 'dashboard', label: 'Màn hình tổng', en: 'Dashboard', route: 'dashboard' },
      { key: 'list', label: 'Danh sách', en: 'Tooling list', route: 'mold-list' },
      { key: 'maintenance', label: 'Bảo dưỡng', en: 'Maintain', route: 'maintenance' },
      { key: 'repair', label: 'Sửa chữa', en: 'Repair', route: 'repair' },
      { key: 'location', label: 'Vị trí', en: 'Location', route: 'location' },
    ],
  },
  {
    label: 'Khuôn mới – New tooling',
    highlight: true,
    items: [
      { key: 'dev-list', label: 'Danh sách', en: 'Tooling list', route: 'dev-molds' },
      { key: 'dev-problem', label: 'Vấn đề', en: 'Problem', route: 'dev-problems' },
    ],
  },
]
```

- [ ] **Step 4: Dựng lại `AppHeader.vue`** — thay TOÀN BỘ (giữ script `isActive`):

```vue
<script setup lang="ts">
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'

const route = useRoute()
function isActive(name: string): boolean {
  return route.name === name
}
</script>

<template>
  <!-- Header nền chàm theo prototype: hàng 1 = tên 2 nhóm, hàng 2 = tab. KHÔNG có logo/branding. -->
  <header class="flex-none bg-brand-500">
    <!-- Hàng 1: tên nhóm -->
    <div class="flex px-6 pt-3">
      <div class="flex-1">
        <span class="block py-2.5 text-[15px] font-bold text-white">
          {{ TAB_GROUPS[0]!.label }}
        </span>
      </div>
      <div class="flex">
        <span
          class="rounded-t-md bg-[rgba(255,200,0,0.25)] px-5 py-2.5 text-[15px] font-bold text-white/90"
        >
          {{ TAB_GROUPS[1]!.label }}
        </span>
      </div>
    </div>

    <!-- Hàng 2: tab (2 dòng vi/en) -->
    <div class="flex px-6">
      <div class="flex flex-1 gap-1">
        <RouterLink
          v-for="item in TAB_GROUPS[0]!.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="whitespace-nowrap rounded-t-md px-[18px] py-2.5 text-[13px] font-semibold transition-[filter] hover:brightness-95"
          :class="isActive(item.route)
            ? 'bg-white text-[#2d2d2d]'
            : 'bg-white/15 text-white/90'"
        >
          <span class="block">{{ item.label }}</span>
          <span class="mt-px block text-[11px] font-normal opacity-75">{{ item.en }}</span>
        </RouterLink>
      </div>
      <div class="flex gap-1">
        <RouterLink
          v-for="item in TAB_GROUPS[1]!.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="whitespace-nowrap rounded-t-md px-[18px] py-2.5 text-[13px] font-semibold transition-[filter] hover:brightness-95"
          :class="isActive(item.route)
            ? 'bg-white text-[#2d2d2d]'
            : 'bg-white/15 text-white/90'"
        >
          <span class="block">{{ item.label }}</span>
          <span class="mt-px block text-[11px] font-normal opacity-75">{{ item.en }}</span>
        </RouterLink>
      </div>
    </div>
  </header>
</template>
```

> "ToolingHub" chỉ nằm ở tiêu đề trình duyệt — không cần thêm vào header. Nếu muốn set `<title>`, để việc đó ngoài phạm vi task này (index.html giữ nguyên).

- [ ] **Step 5: Chạy pass + full suite** — `npm run typecheck` + `npm test` xanh (tokens.spec pass; các spec khác không đụng).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "fix(fe): dung lai header khop prototype (nen cham, ten nhom day du, tab 2 dong vi/en, bo branding bia)"
```

---

### Task 2: Container components — DataTable + SectionCard + ModalShell

**Files:**
- Modify: `mold-profile-fe/src/shared/components/DataTable.vue`
- Modify: `mold-profile-fe/src/shared/components/SectionCard.vue`
- Modify: `mold-profile-fe/src/shared/components/ModalShell.vue`

**Interfaces:**
- Consumes: token utilities.
- Produces: API 3 component KHÔNG đổi (props/emits/slots giữ nguyên) — chỉ đổi style. Consumer (gallery) không cần sửa.

- [ ] **Step 1: `DataTable.vue`** — thêm nền thead `#f0f1ec` + đổi hover hàng sang `#f9f9f7`. Sửa 2 chỗ trong template:

`<thead>` `<tr>`:
```html
<tr class="border-b-2 border-line bg-[#f0f1ec]">
```
Hàng dữ liệu:
```html
<tr
  v-for="(row, rowIndex) in rows"
  :key="rowIndex"
  class="border-b border-line-soft last:border-0 hover:bg-[#f9f9f7]"
>
```
(td giữ `text-ink` — chênh #2d2d2d vs #333 không đáng kể; giữ nguyên.)

- [ ] **Step 2: `SectionCard.vue`** — bỏ kẻ ngăn header, title 14px/600, padding 20:

```vue
<script setup lang="ts">
defineProps<{ title?: string }>()
</script>

<template>
  <section class="rounded-lg border border-line bg-card p-5">
    <header v-if="title || $slots.header" class="mb-3.5 flex items-center justify-between">
      <h3 class="text-[14px] font-semibold text-ink">{{ title }}</h3>
      <slot name="header" />
    </header>
    <slot />
  </section>
</template>
```

- [ ] **Step 3: `ModalShell.vue`** — bỏ kẻ ngăn header/footer, default width 540, shadow 0.15, title 16px. Đổi: `width` default `540`; box class shadow `shadow-[0_16px_48px_rgba(0,0,0,0.15)]`; header bỏ `border-b`, title `text-[16px] font-bold`; footer bỏ `border-t`; giữ padding các vùng (`px-5 py-3.5` header, `px-5 py-4` body, `px-5 py-3.5` footer là ổn — prototype dùng padding hộp 24 nhưng chia vùng vẫn khớp thị giác). Cụ thể:

```vue
  { width: 540 },
```
Box:
```html
class="ts-fade relative z-10 flex max-h-[90vh] w-full flex-col overflow-hidden rounded-[10px] bg-card shadow-[0_16px_48px_rgba(0,0,0,0.15)] outline-none"
```
Header (bỏ `border-b`):
```html
<div class="flex items-center justify-between px-5 pt-5 pb-3">
  <h2 class="text-[16px] font-bold text-ink">{{ title }}</h2>
```
Footer (bỏ `border-t`):
```html
<div v-if="$slots.footer" class="flex justify-end gap-2 px-5 pb-5 pt-2">
```
(Giữ `data-testid="modal-backdrop"` + `role="dialog"` + nút X AppIcon `close` size 20.)

- [ ] **Step 4: Chạy pass** — `npm run typecheck` + `npm test` xanh (DataTable.spec/ModalShell.spec logic không đổi → vẫn pass; nếu spec assert class hover cũ thì cập nhật).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "fix(fe): DataTable nen thead + hover xam; SectionCard/ModalShell bo ke ngan khop prototype"
```

---

### Task 3: StatCard — đổi thành hộp giá trị olive

**Files:**
- Modify: `mold-profile-fe/src/shared/components/StatCard.vue`
- Modify: `mold-profile-fe/src/pages/UiGalleryPage.vue` (cập nhật usage)

**Interfaces:**
- Produces: `StatCard` props MỚI `{ label: string; value: string|number; valueColor?: string; big?: boolean }` (bỏ `accent`, `to`). Cấu trúc: nhãn ngoài + hộp olive + số lớn.

- [ ] **Step 1: Viết lại `StatCard.vue`**

```vue
<script setup lang="ts">
/**
 * KPI dashboard theo prototype: nhãn (ngoài) + hộp giá trị nền olive với số lớn.
 * `big` = số 36px (dùng cho KPI chính "Tổng số khuôn"); mặc định 28px.
 * `valueColor` = màu số (mặc định #2d2d2d; đỏ #c0392b, xanh #27ae60...).
 */
withDefaults(
  defineProps<{ label: string; value: string | number; valueColor?: string; big?: boolean }>(),
  { valueColor: '#2d2d2d', big: false },
)
</script>

<template>
  <div class="flex flex-col">
    <span class="mb-1.5 text-[12px] text-ink-soft">{{ label }}</span>
    <div
      class="flex min-h-[90px] items-center justify-center rounded-md border border-[#c8ccbe] bg-[#e8ecdf] p-3.5"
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

- [ ] **Step 2: Cập nhật gallery** — thay block StatCard (dòng ~77-81) trong `UiGalleryPage.vue`:

```html
<div class="grid grid-cols-3 gap-3">
  <StatCard label="Tổng số khuôn" :value="248" big />
  <StatCard label="Khuôn NG" :value="23" value-color="#c0392b" />
  <StatCard label="Tỉ lệ NG" value="9.3%" value-color="#c0392b" />
</div>
```

- [ ] **Step 3: Chạy pass** — `npm run typecheck` (gallery không còn dùng `accent`) + `npm test` xanh. (StatCard chưa có spec riêng — không cần thêm.)

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "fix(fe): StatCard thanh hop gia tri olive khop prototype KPI dashboard"
```

---

### Task 4: BarChart — cột đứng + số trên đỉnh + màu olive

**Files:**
- Modify: `mold-profile-fe/src/shared/components/BarChart.vue`
- Modify: `mold-profile-fe/src/shared/components/BarChart.spec.ts`
- Modify: `mold-profile-fe/src/pages/UiGalleryPage.vue` (bỏ `horizontal`)

**Interfaces:**
- Produces: `BarChart` props `{ data: {label:string;value:number}[]; horizontal?: boolean; color?: string }` — mặc định `color='#7a9e6e'`, cột đứng có số trên đỉnh. `data-testid="bar-fill"` giữ cả 2 chế độ.

- [ ] **Step 1: Cập nhật `BarChart.spec.ts`** — giữ test chuẩn hoá, thêm test số trên đỉnh (vertical mặc định):

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import BarChart from './BarChart.vue'

describe('BarChart', () => {
  it('cột đứng chuẩn hoá height theo max + số trên đỉnh', () => {
    const w = mount(BarChart, { props: { data: [
      { label: 'A', value: 5 }, { label: 'B', value: 10 }, { label: 'C', value: 0 },
    ] } })
    const fills = w.findAll('[data-testid="bar-fill"]')
    expect(fills).toHaveLength(3)
    expect(fills[1]!.attributes('style')).toContain('height: 100%')
    expect(fills[0]!.attributes('style')).toContain('height: 50%')
    // số trên đỉnh hiển thị giá trị
    expect(w.text()).toContain('10')
    expect(w.text()).toContain('5')
  })
  it('max=0 không chia 0', () => {
    const w = mount(BarChart, { props: { data: [{ label: 'A', value: 0 }] } })
    expect(w.get('[data-testid="bar-fill"]').attributes('style')).toContain('height: 0%')
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- BarChart.spec` → FAIL (chưa có số trên đỉnh ở vertical).

- [ ] **Step 3: Viết lại `BarChart.vue`**

```vue
<script setup lang="ts">
import { computed } from 'vue'

interface Bar { label: string; value: number }
const props = withDefaults(
  defineProps<{ data: Bar[]; horizontal?: boolean; color?: string }>(),
  { horizontal: false, color: '#7a9e6e' },
)
const max = computed(() => Math.max(0, ...props.data.map((d) => d.value)))
function pct(v: number): string {
  return max.value > 0 ? `${(v / max.value) * 100}%` : '0%'
}
function barOpacity(v: number): number {
  const h = max.value > 0 ? (v / max.value) * 100 : 0
  return 0.6 + h / 300
}
</script>

<template>
  <!-- horizontal: hàng nhãn + thanh ngang (tuỳ chọn) -->
  <div v-if="horizontal" class="flex flex-col gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex items-center gap-3 text-[12px]">
      <span class="w-28 flex-none truncate text-ink-soft">{{ bar.label }}</span>
      <div class="h-4 flex-1 overflow-hidden rounded bg-surface">
        <div data-testid="bar-fill" class="h-full rounded" :style="{ width: pct(bar.value), background: color }" />
      </div>
      <span class="w-8 flex-none text-right font-mono tabular-nums text-ink">{{ bar.value }}</span>
    </div>
  </div>
  <!-- vertical (mặc định): cột đứng, số trên đỉnh, nhãn dưới -->
  <div v-else class="flex items-end gap-1">
    <div v-for="bar in data" :key="bar.label" class="flex flex-1 flex-col items-center gap-1">
      <span class="text-[10px] font-medium text-muted">{{ bar.value }}</span>
      <div class="flex h-[100px] w-full items-end">
        <div
          data-testid="bar-fill"
          class="w-full rounded-t-[3px]"
          :style="{ height: pct(bar.value), minHeight: '4px', background: color, opacity: barOpacity(bar.value) }"
        />
      </div>
      <span
        class="max-w-[50px] truncate text-center text-[9px] leading-tight text-[#999999]"
      >{{ bar.label }}</span>
    </div>
  </div>
</template>
```

- [ ] **Step 4: Cập nhật gallery** — bỏ `horizontal` để demo cột đứng (dòng ~85):

```html
<BarChart :data="bars" color="#7a9e6e" />
```

- [ ] **Step 5: Chạy pass** — `npm test -- BarChart.spec` PASS; `npm run typecheck` + `npm test` xanh.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "fix(fe): BarChart cot dung + so tren dinh + mau olive khop prototype dashboard"
```

---

### Task 5: Gỡ GaugeBar

**Files:**
- Delete: `mold-profile-fe/src/shared/components/GaugeBar.vue`
- Delete: `mold-profile-fe/src/shared/components/GaugeBar.spec.ts`
- Modify: `mold-profile-fe/src/pages/UiGalleryPage.vue` (bỏ import + usage)

**Interfaces:**
- GaugeBar không còn tồn tại. Token `BADGE.maint` giữ nguyên (vô hại, có thể dùng sau).

- [ ] **Step 1: Xóa 2 file** — `GaugeBar.vue` + `GaugeBar.spec.ts`.

- [ ] **Step 2: Sửa gallery** — bỏ dòng `import GaugeBar` (dòng 13) và đổi section "Charts & Gauge" (dòng ~83-88) thành chỉ chart:

```html
<SectionCard title="Bar chart (Top lỗi)">
  <BarChart :data="bars" color="#7a9e6e" />
</SectionCard>
```

- [ ] **Step 3: Quét dangling** — grep `GaugeBar` toàn `src/` → phải 0 kết quả.

- [ ] **Step 4: Chạy pass** — `npm run typecheck` + `npm test` xanh (test đếm giảm đi 3 của GaugeBar.spec).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "fix(fe): go GaugeBar (khong co trong prototype moi)"
```

---

### Task 6: Tinh chỉnh nhỏ + padding layout + verify cuối

**Files:**
- Modify: `mold-profile-fe/src/shared/components/AppButton.vue`
- Modify: `mold-profile-fe/src/shared/components/StatusBadge.vue`
- Modify: `mold-profile-fe/src/shared/components/WarningBox.vue`
- Modify: `mold-profile-fe/src/app/layouts/DefaultLayout.vue`
- Modify: `mold-profile-fe/src/pages/UiGalleryPage.vue` (badge bỏ dot)

**Interfaces:**
- API không đổi (StatusBadge `dot` prop vẫn còn, chỉ gallery không bật).

- [ ] **Step 1: `AppButton.vue`** — secondary chữ `#555`, weight 500, hover `#f5f5f5`; icon size 17. Đổi khối `:class` variant + AppIcon size:

```html
    :class="[
      sizeCls,
      variant === 'primary'
        ? 'bg-brand-500 text-white hover:bg-brand-600'
        : 'border border-[#cccccc] bg-white text-[#555555] hover:bg-[#f5f5f5]',
    ]"
```
Và secondary cần weight 500 khi không phải primary — đổi base `font-semibold` thành có điều kiện: thêm class `font-medium` cho secondary. Cách gọn: bỏ `font-semibold` khỏi base, thêm vào từng variant:
```html
class="inline-flex items-center justify-center gap-1.5 rounded-md outline-none transition-colors focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-60"
:class="[
  sizeCls,
  variant === 'primary'
    ? 'bg-brand-500 font-semibold text-white hover:bg-brand-600'
    : 'border border-[#cccccc] bg-white font-medium text-[#555555] hover:bg-[#f5f5f5]',
]"
```
AppIcon (2 chỗ): `:size="17"`.

- [ ] **Step 2: `StatusBadge.vue`** — weight 500: đổi `font-semibold` → `font-medium` trong class pill.

- [ ] **Step 3: `WarningBox.vue`** — title weight 600: đổi `font-bold` → `font-semibold`. (Giữ AppIcon `warning`.)

- [ ] **Step 4: `DefaultLayout.vue`** — nền `#eef0f4` cho vùng nội dung + padding `20px 24px`:

```vue
<template>
  <div class="flex h-screen flex-col overflow-hidden bg-app text-ink">
    <AppHeader />
    <main class="flex-1 overflow-auto px-6 py-5">
      <slot />
    </main>
  </div>
</template>
```

- [ ] **Step 5: `UiGalleryPage.vue`** — badge bỏ `dot` (prototype pill không có chấm): xóa attribute `dot` ở các `<StatusBadge>` (dòng ~59-62 và slot cell-status dòng ~92).

- [ ] **Step 6: Verify cuối** — `npm run typecheck` + `npm test` + `npm run build` đều xanh.

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "fix(fe): tinh chinh nut phu/badge/warning weight + padding layout + badge bo dot khop prototype"
```

---

## Verification cuối (trước PR)

1. `npm run typecheck` + `npm test` + `npm run build` (mold-profile-fe) — 0 lỗi.
2. **QA thị giác (chính):** `npm run dev` → xem **header** cạnh prototype: nền chàm `#6b6fbf`, 2 tên nhóm đầy đủ, tab 2 dòng Việt/Anh, tab đang chọn nền trắng, **không** có logo/ToolingHub/HTMP. Mở `/_ui` đối chiếu: bảng có nền thead xám + hover xám, StatCard hộp olive, BarChart cột đứng olive có số trên đỉnh, badge không chấm, section/modal không kẻ ngăn.
3. Mở PR `Closes #<issue fidelity>`.

## Self-review

- **Spec coverage:** §3.1 header→T1; §3.2 DataTable + §3.3 SectionCard + §3.4 Modal→T2; §3.5 StatCard→T3; §3.6 BarChart→T4; §3.11 GaugeBar→T5; §3.7 button + §3.8 badge + §3.9 warning + §3.10 padding→T6; §4 gallery→T3/T4/T5/T6; §3.12 giữ Select/Checkbox/Input (không task — đúng, không đổi). Đủ.
- **Type nhất quán:** `TabItem.en` thêm ở T1 dùng ở AppHeader T1; `StatCard` props mới (`valueColor`/`big`) dùng ở gallery T3; `BarChart` giữ signature.
- **Rủi ro:** DataTable.spec/ModalShell.spec có thể assert class cũ → cập nhật trong T2 nếu đỏ; gallery phải sửa cùng task đổi API (StatCard T3) để typecheck xanh từng bước.
