# ToolingHub UI Foundation — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng lớp design-system bám prototype "giống i xì": re-base token (màu/font/density), bộ component lõi tự viết khớp 1:1, trang gallery QA — để slice nghiệp vụ 1–4 chỉ ráp component.

**Architecture:** Chỉ đụng `mold-profile-fe/`. Tailwind v4 CSS-first (token ở `@theme` trong `src/assets/main.css`) + `app.config.ts` (theme Nuxt UI). Component lõi đặt tại `src/shared/components/`, màu semantic áp qua token (`tokens.ts` inline `:style` + utilities `@theme`). Font self-host qua npm (bundled, không CDN). Component pixel-quan-trọng tự viết, KHÔNG dùng look mặc định Nuxt UI.

**Tech Stack:** Vue 3.5 + Vite 7 + Nuxt UI v3.3 + Tailwind v4 (CSS-first) + TS + vitest/happy-dom + @vue/test-utils. Spec nguồn: `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-ui-foundation-design.md`. Issue: sẽ tạo dưới EPIC #55, chặn #57. Branch: `feat/toolinghub-ui-foundation`.

## Global Constraints

- **Chỉ `mold-profile-fe/`** — KHÔNG đụng backend, KHÔNG đụng `features/*` nghiệp vụ (mold-list/mold-form/mold-products giữ nguyên; slice 1 re-skin sau).
- Verify mỗi task (cwd `mold-profile-fe/`): `npm run typecheck` + `npm test` + (task cuối) `npm run build` — đều 0 lỗi.
- Tailwind **v4 CSS-first**: token màu/font ở `@theme` trong `src/assets/main.css`. KHÔNG tạo `tailwind.config.*`.
- Theme Nuxt UI (primary/neutral/radius) qua **`app.config.ts`** (`defineAppConfig`, đọc bởi `@nuxt/ui/vite`).
- **Giá trị token NGUYÊN VĂN từ spec §2** (dùng đúng hex/px):
  - Primary `#6b6fbf` · hover `#5a5eae` · hover-row `rgba(107,111,191,0.08)`
  - Nền app `#eef0f4` · card `#fff` · nền nhạt `#f9f9f7`/`#f5f5f5` · pill trung tính `#f0f1ec`
  - Viền `#d4d6ce` · viền nhạt `#eee` · olive `#7a9e6e`
  - Chữ heading `#2d2d2d` · body `#333` · phụ `#555` · muted `#888` · placeholder `#999`
  - Trạng thái: xanh `#eafaf1`/`#27ae60` · cam `#fef5e7`/`#e67e22` · đỏ `#fdecea`/`#c0392b`
  - Cảnh báo: nền `#fff8e6` · viền `#f0d060` · chữ `#8a6d00`
  - Radius 4/6/8/10 · font body 13px, bảng 11–13px, tiêu đề 15–18px, số 20–36px · gap 4/6/8/10/12/14/16/20/24 · phẳng (không shadow trừ modal `0 16px 48px`) · KHÔNG focus-ring.
- **Font self-host qua npm** (bundled, không CDN): `@fontsource/be-vietnam-pro` (body) + `material-symbols` (icon font ligature). Thoả ràng buộc "self-host, không CDN".
- **Icon = Material Symbols ligature** (`<span class="material-symbols-outlined">`), thay Lucide dần. Component lõi mới/re-skin dùng `AppIcon`; component feature (ProductChips/MoldFormModal) giữ Lucide tới slice 1.
- Conventional commits (thân tiếng Việt được). KHÔNG push (controller push cuối). `components.d.ts` KHÔNG commit (theo quy ước repo).

## File Structure

```
mold-profile-fe/
  package.json                               (T1: +2 dep font)
  app.config.ts                              (T1 tạo — theme Nuxt UI)
  src/assets/main.css                        (T1 re-base @theme; T2 @font-face)
  src/assets/fonts/                           (T2 — nếu cần copy; ưu tiên npm)
  src/shared/config/tokens.ts                (T1 re-base BADGE palette)
  src/shared/config/tokens.spec.ts           (T1 cập nhật hex assert)
  src/shared/components/
    AppIcon.vue                              (T2 tạo)
    AppButton.vue  AppButton.spec.ts         (T3 tạo)
    AppInput.vue   AppSelect.vue  AppSelect.spec.ts  AppCheckbox.vue  AppCheckbox.spec.ts   (T3 tạo)
    DataTable.vue        (+ .spec)           (T4 re-skin)
    StatusBadge.vue      (+ .spec)           (T4 re-skin)
    ModalShell.vue       (+ .spec)           (T4 re-skin)
    GaugeBar.vue         (+ .spec)           (T4 re-skin)
    StatCard.vue  (đổi tên từ KpiCard.vue)   (T4)
    SectionCard.vue  WarningBox.vue          (T5 tạo)
    BarChart.vue  BarChart.spec.ts           (T5 tạo)
  src/widgets/app-header/AppHeader.vue       (T6 re-skin)
  src/pages/UiGalleryPage.vue                (T7 tạo)
  src/app/router/index.ts                    (T7: +route dev /_ui)
```

---

### Task 1: Re-base token (theme + tokens.ts + app.config.ts)

**Files:**
- Modify: `mold-profile-fe/src/assets/main.css`
- Create: `mold-profile-fe/app.config.ts`
- Modify: `mold-profile-fe/src/shared/config/tokens.ts`
- Modify: `mold-profile-fe/src/shared/config/tokens.spec.ts`

**Interfaces:**
- Produces: utilities Tailwind mới (`bg-app`, `bg-card`, `text-ink`/`ink-soft`/`muted`, `border-line`/`border-line-soft`, `text-brand`/`bg-brand-500`/`bg-brand-600`, `bg-warn`/`border-warn`/`text-warn`, `text-olive`) + Nuxt UI primary = brand. `tokens.ts`: `badgeStyle(kind, key)` với kind `'status' | 'maint'`; `status` keys `ok|warn|danger|neutral`, `maint` keys `ok|near|due|over|na`. Task 4 (StatusBadge/GaugeBar) + slice 1 tiêu thụ.

- [ ] **Step 1: Cập nhật test token trước (TDD)** — thay `tokens.spec.ts` cho taxonomy + hex mới:

```ts
import { describe, it, expect } from 'vitest'
import { BADGE, badgeStyle, NEUTRAL_BADGE, TAB_GROUPS } from './tokens'

describe('badgeStyle', () => {
  it('trả màu trạng thái theo prototype', () => {
    expect(badgeStyle('status', 'ok')).toEqual({ c: '#27ae60', bg: '#eafaf1' })
    expect(badgeStyle('status', 'warn')).toEqual({ c: '#e67e22', bg: '#fef5e7' })
    expect(badgeStyle('status', 'danger')).toEqual({ c: '#c0392b', bg: '#fdecea' })
    expect(badgeStyle('status', 'neutral')).toEqual({ c: '#555555', bg: '#f0f1ec' })
  })
  it('maint có dot cho gauge', () => {
    expect(badgeStyle('maint', 'over').dot).toBe('#c0392b')
    expect(badgeStyle('maint', 'ok').dot).toBe('#27ae60')
  })
  it('key lạ trả NEUTRAL_BADGE', () => {
    expect(badgeStyle('status', 'khong-ton-tai')).toEqual(NEUTRAL_BADGE)
  })
})

describe('TAB_GROUPS', () => {
  it('7 route, chỉ nhóm Khuôn mới highlight', () => {
    const routes = TAB_GROUPS.flatMap((g) => g.items.map((i) => i.route))
    expect(routes).toEqual([
      'dashboard', 'mold-list', 'maintenance', 'repair', 'location', 'dev-molds', 'dev-problems',
    ])
    expect(TAB_GROUPS.filter((g) => g.highlight).map((g) => g.label)).toEqual(['Khuôn mới'])
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- tokens.spec` → FAIL (BADGE cũ có `status` chưa? chưa → fail).

- [ ] **Step 3: Re-base `tokens.ts`** — thay block `BadgeKind`/`NEUTRAL_BADGE`/`BADGE` (giữ nguyên `BadgeStyle`, `TabItem`/`TabGroup`/`TAB_GROUPS`):

```ts
export type BadgeKind = 'status' | 'maint'

export interface BadgeStyle {
  c: string
  bg: string
  dot?: string
}

/** Trung tính khi (kind,key) lạ — không ném. */
export const NEUTRAL_BADGE: BadgeStyle = { c: '#555555', bg: '#f0f1ec' }

/**
 * Bảng màu trạng thái theo prototype ToolingHub (design/Quan Ly Khuon - Standalone.html).
 * status: nhãn trạng thái chung (badge). maint: mức bảo dưỡng (dot lái màu GaugeBar).
 */
export const BADGE: Record<BadgeKind, Record<string, BadgeStyle>> = {
  status: {
    ok: { c: '#27ae60', bg: '#eafaf1' },      // xanh — bình thường/hoàn thành
    warn: { c: '#e67e22', bg: '#fef5e7' },    // cam — cần chú ý/đang xử lý
    danger: { c: '#c0392b', bg: '#fdecea' },  // đỏ — lỗi/dừng
    neutral: { c: '#555555', bg: '#f0f1ec' }, // xám — trung tính
  },
  maint: {
    ok: { c: '#27ae60', bg: '#eafaf1', dot: '#27ae60' },
    near: { c: '#e67e22', bg: '#fef5e7', dot: '#e67e22' },
    due: { c: '#e67e22', bg: '#fef5e7', dot: '#f39c12' },
    over: { c: '#c0392b', bg: '#fdecea', dot: '#c0392b' },
    na: { c: '#888888', bg: '#f0f1ec', dot: '#cccccc' },
  },
}
```

Cập nhật cả doc-comment đầu file: nguồn giờ là prototype MỚI `design/Quan Ly Khuon - Standalone.html` (không phải `mold-profile.html`).

- [ ] **Step 4: Re-base `@theme` trong `main.css`** — thay block `@theme` (giữ 2 dòng `@import`):

```css
@import "tailwindcss";
@import "@nuxt/ui";

/**
 * Design tokens bám prototype ToolingHub (design/Quan Ly Khuon - Standalone.html).
 * Tailwind v4 CSS-first: @theme sinh utilities (bg-app, text-ink, border-line, bg-brand-500…).
 * Đồng bộ hex với src/shared/config/tokens.ts.
 */
@theme {
  --color-app: #eef0f4;        /* nền trang tổng */
  --color-card: #ffffff;       /* nền card */
  --color-surface: #f9f9f7;    /* nền nhạt/hover mảng */
  --color-ink: #2d2d2d;        /* chữ đậm/heading */
  --color-ink-soft: #555555;   /* chữ phụ */
  --color-muted: #888888;      /* chữ mờ */
  --color-line: #d4d6ce;       /* viền chính (olive) */
  --color-line-soft: #eeeeee;  /* viền/phân cách nhạt */
  --color-olive: #7a9e6e;      /* accent olive */

  /* Warning box */
  --color-warn: #fff8e6;
  --color-warn-line: #f0d060;
  --color-warn-ink: #8a6d00;

  /* Brand (indigo-periwinkle) — 500 = primary, 600 = hover. Nuxt UI primary = 'brand'. */
  --color-brand-50: #f0f0f9;
  --color-brand-100: #e3e4f3;
  --color-brand-200: #cbccea;
  --color-brand-300: #adaedd;
  --color-brand-400: #8b8ecd;
  --color-brand-500: #6b6fbf;
  --color-brand-600: #5a5eae;
  --color-brand-700: #4c4f93;
  --color-brand-800: #414476;
  --color-brand-900: #3a3c60;
  --color-brand-950: #232338;

  --font-sans: "Be Vietnam Pro", ui-sans-serif, system-ui, sans-serif;
  --font-mono: ui-monospace, SFMono-Regular, "SF Mono", Menlo, Consolas, monospace;
}

/* Nuxt UI radius 6px (nút/input prototype) + nền app + bỏ focus-ring mặc định lộ liễu. */
:root {
  --ui-radius: 0.375rem;
}
body {
  background: var(--color-app);
  color: var(--color-ink);
  font-family: var(--font-sans);
}
```

> `--font-sans` trỏ "Be Vietnam Pro" — @font-face nạp ở Task 2; tới khi đó fallback system-ui (không lỗi).

- [ ] **Step 5: Tạo `app.config.ts`** (root `mold-profile-fe/`):

```ts
// Theme Nuxt UI v3 (đọc bởi @nuxt/ui/vite). Primary = brand (indigo #6b6fbf) khai ở main.css @theme.
export default defineAppConfig({
  ui: {
    colors: {
      primary: 'brand',
      neutral: 'neutral',
    },
  },
})
```

> `defineAppConfig` là macro auto-import của Nuxt UI vite plugin — không cần import. Nếu typecheck báo thiếu type, thêm `/// <reference types="@nuxt/ui" />` đầu file hoặc khai trong `env.d.ts`.

- [ ] **Step 6: Chạy pass + full suite** — `npm test` (tokens.spec pass; StatusBadge/GaugeBar spec CŨ có thể FAIL vì hex đổi → sẽ sửa ở Task 4; nếu fail chỉ do hex, ghi nhận và tiếp — KHÔNG, phải xanh từng task). **Xử lý:** tạm cập nhật assert hex trong `StatusBadge.spec.ts`/`GaugeBar.spec.ts` cho khớp palette mới (chi tiết re-skin ở Task 4, nhưng test màu phải xanh ngay). Cập nhật:
  - `StatusBadge.spec.ts`: đổi kind/code test sang `status`/`ok` → assert style chứa `#eafaf1`/`#27ae60`.
  - `GaugeBar.spec.ts`: đổi hex kỳ vọng sang `#27ae60`/`#e67e22`/`#c0392b` theo ngưỡng.
  `npm run typecheck` + `npm test` → xanh.

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(fe): re-base design token theo prototype ToolingHub (theme + tokens + app.config primary brand)"
```

---

### Task 2: Self-host font (Be Vietnam Pro + Material Symbols) + AppIcon

**Files:**
- Modify: `mold-profile-fe/package.json` (thêm dep)
- Modify: `mold-profile-fe/src/main.ts` (import CSS font)
- Create: `mold-profile-fe/src/shared/components/AppIcon.vue`
- Test: `mold-profile-fe/src/shared/components/AppIcon.spec.ts`

**Interfaces:**
- Produces: font "Be Vietnam Pro" active toàn app (khớp `--font-sans`); `AppIcon` props `{ name: string; size?: number|string; color?: string }` render `<span class="material-symbols-outlined">{{ name }}</span>`. Task 3–7 dùng AppIcon.

- [ ] **Step 1: Cài font (self-host, bundled)**

```bash
# cwd = mold-profile-fe
npm install @fontsource/be-vietnam-pro material-symbols
```
Expected: 2 package vào `dependencies`. (Cả 2 bundle font offline — không CDN.)

- [ ] **Step 2: Import font CSS trong `main.ts`** — thêm SAU `import './assets/main.css'`:

```ts
import '@fontsource/be-vietnam-pro/400.css'
import '@fontsource/be-vietnam-pro/500.css'
import '@fontsource/be-vietnam-pro/600.css'
import '@fontsource/be-vietnam-pro/700.css'
import 'material-symbols/outlined.css'
```

> `material-symbols/outlined.css` khai `@font-face` "Material Symbols Outlined" + class `.material-symbols-outlined` (ligature). `@fontsource/be-vietnam-pro/*.css` khai `@font-face` "Be Vietnam Pro" đúng tên `--font-sans` đã set.

- [ ] **Step 3: Viết failing test** — `AppIcon.spec.ts`:

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppIcon from './AppIcon.vue'

describe('AppIcon', () => {
  it('render ligature Material Symbols theo name', () => {
    const w = mount(AppIcon, { props: { name: 'close' } })
    expect(w.classes()).toContain('material-symbols-outlined')
    expect(w.text()).toBe('close')
  })
  it('áp size + color', () => {
    const w = mount(AppIcon, { props: { name: 'warning', size: 20, color: '#c0392b' } })
    const style = w.attributes('style') ?? ''
    expect(style).toContain('20px')
    expect(style).toContain('rgb(192, 57, 43)') // #c0392b
  })
})
```

- [ ] **Step 4: Chạy fail** — `npm test -- AppIcon.spec` → FAIL (component chưa có).

- [ ] **Step 5: Tạo `AppIcon.vue`**

```vue
<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** Tên icon Material Symbols (ligature), vd 'close', 'warning', 'chevron_left'. */
    name: string
    size?: number | string
    color?: string
  }>(),
  { size: 18 },
)

const style = computed(() => ({
  fontSize: typeof props.size === 'number' ? `${props.size}px` : props.size,
  color: props.color,
  lineHeight: 1,
}))
</script>

<template>
  <span class="material-symbols-outlined select-none" :style="style" aria-hidden="true">{{ name }}</span>
</template>
```

- [ ] **Step 6: Chạy pass + full suite + build** — `npm test -- AppIcon.spec` PASS; `npm run typecheck` + `npm test` + `npm run build` xanh (build xác nhận font import không lỗi resolve).

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(fe): self-host Be Vietnam Pro + Material Symbols (npm) + AppIcon ligature"
```

---

### Task 3: Form primitives — AppButton, AppInput, AppSelect, AppCheckbox

**Files:**
- Create: `mold-profile-fe/src/shared/components/AppButton.vue` + `AppButton.spec.ts`
- Create: `mold-profile-fe/src/shared/components/AppInput.vue`
- Create: `mold-profile-fe/src/shared/components/AppSelect.vue` + `AppSelect.spec.ts`
- Create: `mold-profile-fe/src/shared/components/AppCheckbox.vue` + `AppCheckbox.spec.ts`

**Interfaces:**
- Consumes: `AppIcon` (Task 2), token brand/line (Task 1).
- Produces:
  - `AppButton` props `{ variant?: 'primary'|'secondary'; size?: 'sm'|'md'; icon?: string; loading?: boolean; disabled?: boolean; type?: 'button'|'submit' }`, emit `click`, slot default.
  - `AppInput` `v-model:string`, props `{ type?: string; placeholder?: string; disabled?: boolean }`.
  - `AppSelect` `v-model:(string|number|null)`, props `{ items: {label:string; value:string|number}[]; placeholder?: string; disabled?: boolean }`, emit `update:modelValue`.
  - `AppCheckbox` `v-model:boolean`, props `{ label?: string; disabled?: boolean }`.

- [ ] **Step 1: AppButton test** — `AppButton.spec.ts`:

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppButton from './AppButton.vue'

describe('AppButton', () => {
  it('primary dùng utility nền brand', () => {
    const w = mount(AppButton, { props: { variant: 'primary' }, slots: { default: 'Lưu' } })
    expect(w.text()).toContain('Lưu')
    expect(w.classes()).toContain('bg-brand-500')
  })
  it('secondary có viền, không nền brand', () => {
    const w = mount(AppButton, { props: { variant: 'secondary' }, slots: { default: 'Hủy' } })
    expect(w.classes()).not.toContain('bg-brand-500')
  })
  it('phát click; disabled/loading không click', async () => {
    const w = mount(AppButton, { props: { disabled: true } })
    await w.trigger('click')
    expect(w.emitted('click')).toBeFalsy()
    const w2 = mount(AppButton)
    await w2.trigger('click')
    expect(w2.emitted('click')).toHaveLength(1)
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- AppButton.spec`.

- [ ] **Step 3: Tạo `AppButton.vue`** (primary/secondary theo prototype, không ring, hover đổi màu qua class):

```vue
<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary'
    size?: 'sm' | 'md'
    icon?: string
    loading?: boolean
    disabled?: boolean
    type?: 'button' | 'submit'
  }>(),
  { variant: 'primary', size: 'md', type: 'button' },
)
const emit = defineEmits<{ click: [MouseEvent] }>()

const blocked = computed(() => props.disabled || props.loading)
// radius 6, padding 9px 16px (md) / 6px 12px (sm), font 13px, không ring.
const sizeCls = computed(() =>
  props.size === 'sm' ? 'px-3 py-1.5 text-[12px]' : 'px-4 py-[9px] text-[13px]',
)
function onClick(e: MouseEvent) {
  if (blocked.value) return
  emit('click', e)
}
</script>

<template>
  <button
    :type="type"
    :disabled="blocked"
    class="inline-flex items-center justify-center gap-1.5 rounded-md font-semibold outline-none transition-colors focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-60"
    :class="[
      sizeCls,
      variant === 'primary'
        ? 'bg-brand-500 text-white hover:bg-brand-600'
        : 'border border-[#cccccc] bg-white text-ink hover:bg-surface',
    ]"
    @click="onClick"
  >
    <AppIcon v-if="loading" name="progress_activity" :size="16" class="animate-spin" />
    <AppIcon v-else-if="icon" :name="icon" :size="16" />
    <slot />
  </button>
</template>
```

- [ ] **Step 4: AppInput** (không test riêng — thuần v-model passthrough; cover gián tiếp qua gallery/typecheck):

```vue
<script setup lang="ts">
withDefaults(
  defineProps<{ type?: string; placeholder?: string; disabled?: boolean }>(),
  { type: 'text' },
)
const model = defineModel<string>({ default: '' })
</script>

<template>
  <input
    v-model="model"
    :type="type"
    :placeholder="placeholder"
    :disabled="disabled"
    class="w-full rounded-md border border-line bg-white px-[11px] py-[9px] text-[13px] text-ink outline-none placeholder:text-[#999999] focus:border-brand-500 disabled:cursor-not-allowed disabled:opacity-60"
  />
</template>
```

- [ ] **Step 5: AppSelect test** — `AppSelect.spec.ts`:

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppSelect from './AppSelect.vue'

const items = [
  { label: 'Hoạt động', value: 'active' },
  { label: 'Dừng', value: 'stopped' },
]

describe('AppSelect', () => {
  it('mở panel khi click, chọn item phát update:modelValue + đóng', async () => {
    const w = mount(AppSelect, { props: { items, modelValue: null } })
    await w.get('[data-testid="select-trigger"]').trigger('click')
    const opts = w.findAll('[data-testid="select-option"]')
    expect(opts).toHaveLength(2)
    await opts[1]!.trigger('click')
    expect(w.emitted('update:modelValue')?.[0]).toEqual(['stopped'])
    expect(w.findAll('[data-testid="select-option"]')).toHaveLength(0) // đóng
  })
  it('hiện label của value đang chọn', () => {
    const w = mount(AppSelect, { props: { items, modelValue: 'active' } })
    expect(w.get('[data-testid="select-trigger"]').text()).toContain('Hoạt động')
  })
})
```

- [ ] **Step 6: Chạy fail** — `npm test -- AppSelect.spec`.

- [ ] **Step 7: Tạo `AppSelect.vue`** (dropdown tự dựng, viền mảnh, click-outside):

```vue
<script setup lang="ts">
import { computed, ref, onBeforeUnmount } from 'vue'
import AppIcon from './AppIcon.vue'

interface Item { label: string; value: string | number }
const props = withDefaults(
  defineProps<{ items: Item[]; placeholder?: string; disabled?: boolean }>(),
  { placeholder: 'Chọn…' },
)
const model = defineModel<string | number | null>({ default: null })
const open = ref(false)
const root = ref<HTMLElement | null>(null)

const selectedLabel = computed(
  () => props.items.find((i) => i.value === model.value)?.label ?? '',
)
function toggle() {
  if (props.disabled) return
  open.value = !open.value
}
function pick(item: Item) {
  model.value = item.value
  open.value = false
}
function onDocClick(e: MouseEvent) {
  if (root.value && !root.value.contains(e.target as Node)) open.value = false
}
document.addEventListener('click', onDocClick)
onBeforeUnmount(() => document.removeEventListener('click', onDocClick))
</script>

<template>
  <div ref="root" class="relative inline-block w-full text-[13px]">
    <button
      type="button"
      data-testid="select-trigger"
      :disabled="disabled"
      class="flex w-full items-center justify-between gap-2 rounded-md border border-line bg-white px-[11px] py-[9px] text-left text-ink outline-none disabled:cursor-not-allowed disabled:opacity-60"
      @click="toggle"
    >
      <span :class="selectedLabel ? 'text-ink' : 'text-[#999999]'">
        {{ selectedLabel || placeholder }}
      </span>
      <AppIcon name="expand_more" :size="18" color="#888888" />
    </button>
    <ul
      v-if="open"
      class="absolute z-20 mt-1 max-h-60 w-full overflow-auto rounded-md border border-line bg-white py-1 shadow-[0_8px_24px_rgba(0,0,0,0.12)]"
    >
      <li
        v-for="item in items"
        :key="item.value"
        data-testid="select-option"
        class="cursor-pointer px-[11px] py-2 hover:bg-surface"
        :class="item.value === model ? 'font-semibold text-brand-600' : 'text-ink'"
        @click="pick(item)"
      >
        {{ item.label }}
      </li>
    </ul>
  </div>
</template>
```

- [ ] **Step 8: AppCheckbox test** — `AppCheckbox.spec.ts`:

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppCheckbox from './AppCheckbox.vue'

describe('AppCheckbox', () => {
  it('toggle v-model khi click', async () => {
    const w = mount(AppCheckbox, { props: { modelValue: false, label: 'Đạt' } })
    expect(w.text()).toContain('Đạt')
    await w.get('input[type="checkbox"]').setValue(true)
    expect(w.emitted('update:modelValue')?.[0]).toEqual([true])
  })
})
```

- [ ] **Step 9: Tạo `AppCheckbox.vue`** (nhỏ gọn, không ring):

```vue
<script setup lang="ts">
defineProps<{ label?: string; disabled?: boolean }>()
const model = defineModel<boolean>({ default: false })
</script>

<template>
  <label class="inline-flex cursor-pointer items-center gap-2 text-[13px] text-ink" :class="disabled ? 'cursor-not-allowed opacity-60' : ''">
    <input
      v-model="model"
      type="checkbox"
      :disabled="disabled"
      class="size-4 rounded border-line text-brand-500 outline-none focus:ring-0 focus-visible:outline-none accent-[#6b6fbf]"
    />
    <span v-if="label">{{ label }}</span>
  </label>
</template>
```

- [ ] **Step 10: Chạy pass + full suite** — `npm run typecheck` + `npm test` xanh (AppButton/AppSelect/AppCheckbox spec pass).

- [ ] **Step 11: Commit**

```bash
git add -A && git commit -m "feat(fe): form primitives AppButton/AppInput/AppSelect/AppCheckbox bam prototype"
```

---

### Task 4: Re-skin component đã có (DataTable, ModalShell, GaugeBar, StatusBadge, KpiCard→StatCard)

**Files:**
- Modify: `mold-profile-fe/src/shared/components/DataTable.vue`
- Modify: `mold-profile-fe/src/shared/components/TablePagination.vue`
- Modify: `mold-profile-fe/src/shared/components/ModalShell.vue`
- Modify: `mold-profile-fe/src/shared/components/StatusBadge.vue`
- Modify: `mold-profile-fe/src/shared/components/GaugeBar.vue` (chỉ nếu cần; màu tự đổi theo token)
- Rename+Modify: `mold-profile-fe/src/shared/components/KpiCard.vue` → `StatCard.vue`
- Modify specs nếu assertion đổi.

**Interfaces:**
- Consumes: `AppIcon`, `AppButton` (Task 2–3), token mới (Task 1).
- Produces: các component giữ API cũ (props/emits/slots không đổi), chỉ đổi style + icon nội bộ. `StatCard` props `{ label: string; value: string|number; accent?: string; to?: RouteLocationRaw }` (giống KpiCard cũ).

- [ ] **Step 1: `TablePagination.vue`** — thay 2 `<UButton icon="i-lucide-chevron-*">` bằng `AppButton` + `AppIcon` (bỏ Lucide). Giữ nguyên script. Template phần nút:

```vue
<script setup lang="ts">
import { computed } from 'vue'
import AppButton from './AppButton.vue'
defineOptions({ name: 'TablePagination' })

const props = defineProps<{ page: number; pageSize: number; total: number }>()
const emit = defineEmits<{ 'update:page': [page: number] }>()

const totalPages = computed<number>(() => Math.max(1, Math.ceil(props.total / props.pageSize)))
const rangeStart = computed<number>(() => (props.total === 0 ? 0 : (props.page - 1) * props.pageSize + 1))
const rangeEnd = computed<number>(() => Math.min(props.page * props.pageSize, props.total))
function go(target: number): void {
  if (target < 1 || target > totalPages.value || target === props.page) return
  emit('update:page', target)
}
</script>

<template>
  <div class="flex items-center justify-between gap-4 text-[13px] text-muted">
    <span>{{ rangeStart }}–{{ rangeEnd }} / {{ total }}</span>
    <div class="flex items-center gap-1">
      <AppButton variant="secondary" size="sm" icon="chevron_left" aria-label="Trang trước"
        :disabled="page <= 1" @click="go(page - 1)" />
      <span class="px-2 font-medium text-ink-soft">{{ page }} / {{ totalPages }}</span>
      <AppButton variant="secondary" size="sm" icon="chevron_right" aria-label="Trang sau"
        :disabled="page >= totalPages" @click="go(page + 1)" />
    </div>
  </div>
</template>
```

> `DataTable.spec.ts` gọi `findComponent(TablePagination)` — vẫn hoạt động (tên component giữ). Chạy `npm test -- DataTable.spec` xác nhận.

- [ ] **Step 2: `DataTable.vue`** — re-skin bảng theo prototype (header 2px viền `#d4d6ce`, hàng viền `#eee`, hover `rgba(107,111,191,0.08)`, ô `px-3 py-2.5` ~11px/12px, chữ 13px, card viền `line` radius 8). Chỉ đổi template (giữ script generic):

```vue
<template>
  <div class="overflow-hidden rounded-lg border border-line bg-card">
    <table class="w-full border-collapse text-[13px]">
      <thead>
        <tr class="border-b-2 border-line">
          <th v-for="col in columns" :key="col.key"
            class="px-3 py-2.5 text-[12px] font-semibold text-ink-soft" :class="alignClass(col.align)">
            {{ col.label }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="loading">
          <td :colspan="columns.length" class="px-3 py-8 text-center text-muted">Đang tải…</td>
        </tr>
        <tr v-else-if="rows.length === 0">
          <td :colspan="columns.length" class="px-3 py-8 text-center text-muted">Không có dữ liệu.</td>
        </tr>
        <template v-else>
          <tr v-for="(row, rowIndex) in rows" :key="rowIndex"
            class="border-b border-line-soft last:border-0 hover:bg-[rgba(107,111,191,0.08)]">
            <td v-for="col in columns" :key="col.key" class="px-3 py-2.5 text-ink"
              :class="[alignClass(col.align), col.mono ? 'font-mono' : '']">
              <slot :name="`cell-${col.key}`" :row="row" :value="cellValue(row, col.key)">
                {{ cellValue(row, col.key) }}
              </slot>
            </td>
          </tr>
        </template>
      </tbody>
    </table>
    <div v-if="showPagination()" class="border-t border-line-soft px-3 py-2.5">
      <TablePagination :page="page!" :page-size="pageSize!" :total="total!"
        @update:page="(p: number) => emit('update:page', p)" />
    </div>
  </div>
</template>
```

- [ ] **Step 3: `ModalShell.vue`** — overlay `rgba(0,0,0,0.35)`, hộp radius 10 + shadow `0 16px 48px`, nút đóng dùng AppButton+AppIcon (bỏ Lucide), thêm animation fadeIn. Đổi template + thêm 1 class animation (script giữ nguyên):

```vue
<template>
  <Teleport to="body">
    <div v-if="open" class="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div data-testid="modal-backdrop" class="absolute inset-0 bg-[rgba(0,0,0,0.35)]" @click="close" />
      <div ref="panel" tabindex="-1" role="dialog" aria-modal="true" :aria-label="title"
        class="ts-fade relative z-10 flex max-h-[90vh] w-full flex-col overflow-hidden rounded-[10px] bg-card shadow-[0_16px_48px_rgba(0,0,0,0.2)] outline-none"
        :style="{ maxWidth: `${width}px` }">
        <div class="flex items-center justify-between border-b border-line px-5 py-3.5">
          <h2 class="text-[15px] font-bold text-ink">{{ title }}</h2>
          <button type="button" aria-label="Đóng" class="rounded p-1 text-muted hover:bg-surface" @click="close">
            <AppIcon name="close" :size="20" />
          </button>
        </div>
        <div class="flex-1 overflow-auto px-5 py-4"><slot /></div>
        <div v-if="$slots.footer" class="flex justify-end gap-2 border-t border-line px-5 py-3.5">
          <slot name="footer" />
        </div>
      </div>
    </div>
  </Teleport>
</template>
```

Thêm `import AppIcon from './AppIcon.vue'` vào script. Thêm keyframes vào `main.css` (1 lần, Task này):

```css
@keyframes tsFadeIn { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
.ts-fade { animation: tsFadeIn 0.15s ease-out; }
```

> `ModalShell.spec.ts` dùng `[data-testid="modal-backdrop"]` + `[role="dialog"]` — vẫn khớp. Chạy `npm test -- ModalShell.spec` xác nhận (nút đóng đổi từ UButton sang button thường, test không assert nút đóng nên OK).

- [ ] **Step 4: `StatusBadge.vue`** — giữ API (`kind`,`code`,`label`,`dot`), pill radius 4 padding `3px 10px` theo prototype:

```vue
<template>
  <span class="inline-flex items-center gap-1.5 rounded px-2.5 py-[3px] text-[12px] font-semibold whitespace-nowrap"
    :style="{ background: style.bg, color: style.c }">
    <span v-if="dot" class="size-1.5 flex-none rounded-full" :style="{ background: style.dot ?? style.c }" />
    {{ label }}
  </span>
</template>
```

(Script giữ nguyên; `BadgeKind` giờ là `'status'|'maint'` từ Task 1.)

- [ ] **Step 5: `KpiCard.vue` → `StatCard.vue`** — `git mv` + re-skin (card height ~100, số lớn 28px, nhãn muted, viền trái accent):

```bash
git mv src/shared/components/KpiCard.vue src/shared/components/StatCard.vue
```

Nội dung `StatCard.vue`:

```vue
<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

const props = withDefaults(
  defineProps<{ label: string; value: string | number; accent?: string; to?: RouteLocationRaw }>(),
  { accent: '#6b6fbf' },
)
const tag = computed(() => (props.to ? RouterLink : 'div'))
</script>

<template>
  <component :is="tag" :to="to"
    class="flex min-h-[92px] flex-col justify-center gap-1.5 rounded-lg border border-line bg-card p-4 text-left"
    :class="to ? 'cursor-pointer transition-colors hover:bg-surface' : ''"
    :style="{ borderLeftWidth: '3px', borderLeftColor: accent }">
    <span class="text-[12px] font-semibold text-ink-soft">{{ label }}</span>
    <span class="text-[28px] font-extrabold leading-none tabular-nums text-ink">{{ value }}</span>
  </component>
</template>
```

Grep `KpiCard` toàn `src/` — nếu còn importer (sau slice 0 là mồ côi, kỳ vọng 0) thì đổi sang `StatCard`. Ghi kết quả grep vào report.

- [ ] **Step 6: `GaugeBar.vue`** — màu tự đổi theo `badgeStyle('maint',…).dot` mới; kiểm `GaugeBar.spec.ts` hex đã cập nhật ở Task 1 Step 6. Nếu spec vẫn hex cũ → cập nhật sang `#27ae60`/`#e67e22`/`#c0392b`. Không đổi logic.

- [ ] **Step 7: Chạy pass + full suite** — `npm run typecheck` + `npm test` xanh.

- [ ] **Step 8: Commit**

```bash
git add -A && git commit -m "refactor(fe): re-skin DataTable/ModalShell/StatusBadge/GaugeBar + KpiCard->StatCard theo prototype"
```

---

### Task 5: Component mới — SectionCard, WarningBox, BarChart

**Files:**
- Create: `mold-profile-fe/src/shared/components/SectionCard.vue`
- Create: `mold-profile-fe/src/shared/components/WarningBox.vue`
- Create: `mold-profile-fe/src/shared/components/BarChart.vue` + `BarChart.spec.ts`

**Interfaces:**
- Produces:
  - `SectionCard` slot `header` (tùy chọn) + default; props `{ title?: string }`.
  - `WarningBox` slot default; props `{ title?: string }`.
  - `BarChart` props `{ data: {label:string; value:number}[]; horizontal?: boolean; color?: string }`.

- [ ] **Step 1: `SectionCard.vue`**

```vue
<script setup lang="ts">
defineProps<{ title?: string }>()
</script>

<template>
  <section class="overflow-hidden rounded-lg border border-line bg-card">
    <header v-if="title || $slots.header" class="flex items-center justify-between border-b border-line px-6 py-4">
      <h3 class="text-[15px] font-bold text-ink">{{ title }}</h3>
      <slot name="header" />
    </header>
    <div class="p-6"><slot /></div>
  </section>
</template>
```

- [ ] **Step 2: `WarningBox.vue`**

```vue
<script setup lang="ts">
import AppIcon from './AppIcon.vue'
defineProps<{ title?: string }>()
</script>

<template>
  <div class="flex gap-2.5 rounded-md border border-warn-line bg-warn px-4 py-3 text-[13px] text-warn-ink">
    <AppIcon name="warning" :size="18" color="#8a6d00" class="flex-none" />
    <div class="min-w-0">
      <div v-if="title" class="mb-1 font-bold">{{ title }}</div>
      <slot />
    </div>
  </div>
</template>
```

- [ ] **Step 3: BarChart test** — `BarChart.spec.ts`:

```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import BarChart from './BarChart.vue'

describe('BarChart', () => {
  it('chuẩn hoá height theo max (cột lớn nhất = 100%)', () => {
    const w = mount(BarChart, { props: { data: [
      { label: 'A', value: 5 }, { label: 'B', value: 10 }, { label: 'C', value: 0 },
    ] } })
    const bars = w.findAll('[data-testid="bar-fill"]')
    expect(bars).toHaveLength(3)
    expect(bars[1]!.attributes('style')).toContain('100%') // max
    expect(bars[0]!.attributes('style')).toContain('50%')
  })
  it('max=0 không chia 0 (mọi cột 0%)', () => {
    const w = mount(BarChart, { props: { data: [{ label: 'A', value: 0 }] } })
    expect(w.get('[data-testid="bar-fill"]').attributes('style')).toContain('0%')
  })
})
```

- [ ] **Step 4: Chạy fail** — `npm test -- BarChart.spec`.

- [ ] **Step 5: `BarChart.vue`** (cột div thuần, chuẩn hoá theo max):

```vue
<script setup lang="ts">
import { computed } from 'vue'

interface Bar { label: string; value: number }
const props = withDefaults(
  defineProps<{ data: Bar[]; horizontal?: boolean; color?: string }>(),
  { horizontal: false, color: '#6b6fbf' },
)
const max = computed(() => Math.max(0, ...props.data.map((d) => d.value)))
function pct(v: number): string {
  return max.value > 0 ? `${(v / max.value) * 100}%` : '0%'
}
</script>

<template>
  <!-- horizontal: mỗi hàng nhãn + thanh ngang (top-10 lỗi/khuôn) -->
  <div v-if="horizontal" class="flex flex-col gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex items-center gap-3 text-[12px]">
      <span class="w-28 flex-none truncate text-ink-soft">{{ bar.label }}</span>
      <div class="h-4 flex-1 overflow-hidden rounded bg-surface">
        <div data-testid="bar-fill" class="h-full rounded" :style="{ width: pct(bar.value), background: color }" />
      </div>
      <span class="w-8 flex-none text-right font-mono tabular-nums text-ink">{{ bar.value }}</span>
    </div>
  </div>
  <!-- vertical: cột đứng -->
  <div v-else class="flex h-48 items-end gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex flex-1 flex-col items-center gap-1">
      <div class="flex w-full flex-1 items-end">
        <div data-testid="bar-fill" class="w-full rounded-t" :style="{ height: pct(bar.value), background: color }" />
      </div>
      <span class="w-full truncate text-center text-[11px] text-muted">{{ bar.label }}</span>
    </div>
  </div>
</template>
```

- [ ] **Step 6: Chạy pass + full suite** — `npm run typecheck` + `npm test` xanh.

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(fe): SectionCard + WarningBox + BarChart (div thuan) bam prototype"
```

---

### Task 6: Re-skin AppHeader theo prototype

**Files:**
- Modify: `mold-profile-fe/src/widgets/app-header/AppHeader.vue`

**Interfaces:**
- Consumes: `TAB_GROUPS` (tokens), token brand/line/warn.
- Produces: header khớp prototype — nền trắng, logo brand, tab active gạch chân brand, nhóm "Khuôn mới" nền vàng nhạt.

- [ ] **Step 1: Viết lại template AppHeader** (giữ script `isActive`):

```vue
<template>
  <header class="sticky top-0 z-10 flex h-14 flex-none items-center gap-6 border-b-2 border-line bg-card px-6">
    <div class="flex items-center gap-2.5">
      <div class="flex size-8 items-center justify-center rounded-md bg-brand-500 text-[13px] font-extrabold text-white">
        HT
      </div>
      <div class="leading-tight">
        <div class="text-[14px] font-bold text-ink">ToolingHub</div>
        <div class="text-[11px] text-muted">Quản lý khuôn HTMP</div>
      </div>
    </div>

    <nav class="flex min-w-0 flex-1 items-center gap-5 overflow-x-auto">
      <div v-for="group in TAB_GROUPS" :key="group.label"
        class="flex flex-none items-center gap-0.5 rounded-md px-1.5"
        :class="group.highlight ? 'ml-auto bg-warn py-1' : ''">
        <span class="px-1.5 text-[11px] font-bold uppercase tracking-wide"
          :class="group.highlight ? 'text-warn-ink' : 'text-muted'">{{ group.label }}</span>
        <RouterLink v-for="item in group.items" :key="item.key" :to="{ name: item.route }"
          class="-mb-0.5 border-b-2 px-2.5 py-1.5 text-[13px] font-semibold transition-colors"
          :class="isActive(item.route)
            ? 'border-brand-500 text-ink'
            : 'border-transparent text-ink-soft hover:text-ink'">
          {{ item.label }}
        </RouterLink>
      </div>
    </nav>
  </header>
</template>
```

- [ ] **Step 2: Verify** — `npm run typecheck` + `npm test` xanh; (nếu chạy dev) header giống prototype cạnh nhau.

- [ ] **Step 3: Commit**

```bash
git add -A && git commit -m "refactor(fe): re-skin AppHeader theo prototype (tab gach chan brand, nhom Khuon moi vang)"
```

---

### Task 7: Trang gallery dev-only + route `/_ui`

**Files:**
- Create: `mold-profile-fe/src/pages/UiGalleryPage.vue`
- Modify: `mold-profile-fe/src/app/router/index.ts` (thêm route dev)

**Interfaces:**
- Consumes: mọi component lõi (Task 2–5).
- Produces: route `dev` name `ui-gallery` path `/_ui` (chỉ đăng ký khi `import.meta.env.DEV`, `requiresAuth: false`).

- [ ] **Step 1: `UiGalleryPage.vue`** — render mọi component ở mọi biến thể để QA cạnh prototype:

```vue
<script setup lang="ts">
import { ref } from 'vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppCheckbox from '@/shared/components/AppCheckbox.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import StatCard from '@/shared/components/StatCard.vue'
import SectionCard from '@/shared/components/SectionCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'
import BarChart from '@/shared/components/BarChart.vue'
import GaugeBar from '@/shared/components/GaugeBar.vue'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import ModalShell from '@/shared/components/ModalShell.vue'

const text = ref('')
const sel = ref<string | null>(null)
const checked = ref(false)
const modalOpen = ref(false)
const selItems = [
  { label: 'Hoạt động', value: 'active' },
  { label: 'Bảo dưỡng', value: 'maint' },
  { label: 'Dừng', value: 'stopped' },
]
const cols: DataTableColumn[] = [
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'name', label: 'Tên' },
  { key: 'status', label: 'Tình trạng' },
]
const rows = [
  { code: 'K-001', name: 'Khuôn A', status: 'ok' },
  { code: 'K-002', name: 'Khuôn B', status: 'danger' },
]
const bars = [
  { label: 'Kẹt SP', value: 12 },
  { label: 'Bavia', value: 8 },
  { label: 'Thiếu nhựa', value: 5 },
]
</script>

<template>
  <div class="flex flex-col gap-6 p-6">
    <h1 class="text-[18px] font-bold text-ink">UI Gallery — QA cạnh prototype</h1>

    <SectionCard title="Buttons">
      <div class="flex flex-wrap items-center gap-3">
        <AppButton>Primary</AppButton>
        <AppButton variant="secondary">Secondary</AppButton>
        <AppButton icon="add">Thêm mới</AppButton>
        <AppButton :loading="true">Đang lưu</AppButton>
        <AppButton :disabled="true">Disabled</AppButton>
        <AppButton size="sm">Small</AppButton>
      </div>
    </SectionCard>

    <SectionCard title="Badges & Icons">
      <div class="flex flex-wrap items-center gap-3">
        <StatusBadge kind="status" code="ok" label="Hoạt động" dot />
        <StatusBadge kind="status" code="warn" label="Bảo dưỡng" dot />
        <StatusBadge kind="status" code="danger" label="Sửa chữa" dot />
        <StatusBadge kind="status" code="neutral" label="Dừng" />
        <AppIcon name="settings" :size="22" />
        <AppIcon name="build" :size="22" color="#6b6fbf" />
      </div>
    </SectionCard>

    <SectionCard title="Form">
      <div class="flex max-w-md flex-col gap-3">
        <AppInput v-model="text" placeholder="Nhập mã khuôn…" />
        <AppSelect v-model="sel" :items="selItems" placeholder="Chọn tình trạng…" />
        <AppCheckbox v-model="checked" label="Đạt" />
        <AppButton @click="modalOpen = true">Mở modal</AppButton>
      </div>
    </SectionCard>

    <div class="grid grid-cols-3 gap-3">
      <StatCard label="Tổng số khuôn" :value="128" />
      <StatCard label="Khuôn NG" :value="14" accent="#c0392b" />
      <StatCard label="Tỉ lệ NG" value="11%" accent="#e67e22" />
    </div>

    <SectionCard title="Charts & Gauge">
      <div class="flex flex-col gap-4">
        <BarChart :data="bars" horizontal />
        <GaugeBar title="Số shot từ lần bảo dưỡng" :current="85000" :limit="100000" />
      </div>
    </SectionCard>

    <SectionCard title="Table"><DataTable :columns="cols" :rows="rows">
      <template #cell-status="{ value }">
        <StatusBadge kind="status" :code="String(value)" :label="String(value)" dot />
      </template>
    </DataTable></SectionCard>

    <WarningBox title="Lưu ý đặc biệt">Khuôn này cần kiểm tra vòng ring trước khi chạy.</WarningBox>

    <ModalShell :open="modalOpen" title="Modal mẫu" @close="modalOpen = false">
      <p class="text-[13px] text-ink-soft">Nội dung modal khớp prototype (radius 10, shadow, fadeIn).</p>
      <template #footer>
        <AppButton variant="secondary" @click="modalOpen = false">Hủy</AppButton>
        <AppButton @click="modalOpen = false">Lưu</AppButton>
      </template>
    </ModalShell>
  </div>
</template>
```

- [ ] **Step 2: Thêm route dev vào `router/index.ts`** — thêm block SAU mảng `routes` (trước `createRouter`), theo tiền lệ dev-route đã gỡ ở slice 0:

```ts
// Trang QA design-system — chỉ có ở dev, không vào bundle production.
if (import.meta.env.DEV) {
  routes.push({
    path: '/_ui',
    name: 'ui-gallery',
    component: () => import('@/pages/UiGalleryPage.vue'),
    meta: { title: 'UI Gallery', requiresAuth: false },
  })
}
```

- [ ] **Step 3: Verify cuối** — `npm run typecheck` + `npm test` + `npm run build` xanh. (Dev) mở `/_ui` cạnh prototype: đối chiếu màu/độ nén/viền/bo góc/font/hover từng component.

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "feat(fe): trang UI gallery dev-only (/_ui) render bo component lo de QA"
```

---

## Verification cuối (trước PR)

1. `npm run typecheck` + `npm test` + `npm run build` (mold-profile-fe) — 0 lỗi.
2. Font Be Vietnam Pro + Material Symbols load đúng (tiếng Việt đủ dấu, icon hiện đúng ligature) — kiểm ở `npm run dev`.
3. QA thị giác `/_ui` cạnh `design/Quan Ly Khuon - Standalone.html`: primary `#6b6fbf`, viền olive `#d4d6ce`, badge 3 màu, bảng header 2px/hover tím nhạt, modal radius 10 + fadeIn, nút không ring, density 11–13px.
4. BE không đụng. Mở PR `Closes #<issue slice nền>`.

## Self-review notes (đã rà)

- **Spec coverage:** §2 token → T1+T2; §3.1 re-skin → T4; §3.2 mới → T3(form)+T5(card/warn/chart)+T2(AppIcon); §3.3 gallery → T7; §2.2 font self-host → T2; AppHeader → T6. Đủ.
- **Type nhất quán:** `badgeStyle(kind,key)` kind `'status'|'maint'` xuyên T1→T4→gallery; `AppButton.icon` nhận tên Material Symbols (không `i-lucide`); `StatCard` thay `KpiCard` mọi nơi.
- **Rủi ro đã ghi:** test cũ assert hex → cập nhật trong T1/T4 cùng lúc; `KpiCard` importer (grep, kỳ vọng mồ côi); `defineAppConfig` type (thêm reference nếu typecheck than).


