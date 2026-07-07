# Responsive Mobile Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Làm app hiển thị tốt trên mobile (bảng reflow thành thẻ, header có menu hamburger), GIỮ desktop y hệt prototype ở ≥1024px (`lg`).

**Architecture:** Mobile-first: layout mobile là mặc định, desktop khôi phục ở breakpoint `lg` bằng cặp `hidden lg:block` / `lg:hidden`. `DataTable` render 2 nhánh (bảng desktop giữ nguyên + card mobile generic tái dùng slot `cell-*`); `AppHeader` render 2 nhánh (tab bar desktop giữ nguyên + hamburger dropdown mobile từ `TAB_GROUPS`). FE-only, không đụng backend.

**Tech Stack:** Vue 3.5 + Vite, Nuxt UI v3, Tailwind v4 (breakpoint `sm`/`lg` đã hoạt động — `MoldFormModal` dùng sẵn `sm:grid-cols-2 lg:grid-cols-3`), vitest + happy-dom.

## Global Constraints

- **Ngưỡng desktop = `lg` (1024px).** ≥1024px UI **y hệt hiện tại, không đổi 1 pixel**. Desktop khôi phục bằng `hidden lg:block` (hiện nhánh desktop) / `lg:hidden` (hiện nhánh mobile). Nhánh desktop = code cũ NGUYÊN VĂN, không đổi class/cấu trúc.
- **Desktop bất biến là ràng buộc cứng** — nghiệm thu QA thị giác ≥1024px (agent không chạy browser).
- **Card `DataTable` generic:** tái dùng column defs + slot `cell-*` (cấp 3 slot props `:row`, `:row-index`→destructure `rowIndex`, `:value`); ẩn cột `key==='no'` trên card. KHÔNG thiết kế card riêng cho từng consumer.
- **`TAB_GROUPS`** (`src/shared/config/tokens.ts`): `[0]` = Khuôn MP (5 tab), `[1]` = Khuôn mới (2 tab); mỗi item `{key,label,en,route}`. Mobile nav dùng CHUNG nguồn này (không hardcode lại).
- **Test env:** vitest + happy-dom, `globals:true`, KHÔNG có setupFiles. happy-dom KHÔNG áp media query → cả 2 nhánh (`hidden lg:block` + `lg:hidden`) đều nằm trong DOM khi test → assert bằng class/`data-testid`/text, KHÔNG dựa vào ẩn/hiện runtime.
- **Blast radius `DataTable`:** chỉ `MoldListTable.vue` + `UiGalleryPage.vue`. Thay đổi phải giữ slot contract cũ (`cell-*` với `row`/`row-index`/`value`) — cả 2 consumer không vỡ.
- **A11y:** nút hamburger có `aria-label` + `aria-expanded`; dropdown là `<nav aria-label>`.
- **Verify:** `npm run typecheck` + `npm test` + `npm run build` xanh (cwd `mold-profile-fe/`). KHÔNG commit `components.d.ts`.

---

## File Structure

- `src/shared/components/DataTable.vue` — **sửa**: 2 nhánh (table desktop `hidden lg:block` + card mobile `lg:hidden`).
- `src/shared/components/DataTable.spec.ts` — **sửa**: thêm test nhánh card.
- `src/widgets/app-header/AppHeader.vue` — **sửa**: 2 nhánh (tab bar desktop + hamburger dropdown mobile).
- `src/widgets/app-header/AppHeader.spec.ts` — **tạo**: test hamburger/dropdown + desktop branch.
- `src/pages/DashboardPage.vue` — **sửa**: grid `grid-cols-1 sm:grid-cols-3` / `grid-cols-1 lg:grid-cols-2`.
- `src/pages/DashboardPage.spec.ts` — **sửa**: assert class breakpoint.
- `src/pages/MoldListPage.vue` — **sửa**: toolbar `flex-wrap` + search `w-full sm:w-64`.
- `src/pages/MoldListPage.spec.ts` — **sửa**: assert class breakpoint.

---

## Task 1: `DataTable` — reflow card trên mobile

**Files:**
- Modify: `mold-profile-fe/src/shared/components/DataTable.vue`
- Test: `mold-profile-fe/src/shared/components/DataTable.spec.ts`

**Interfaces:**
- Consumes: slot `cell-<key>` (đã có), emit `row-click`/`update:page` (đã có).
- Produces: nhánh desktop `<div class="hidden ... lg:block">` (bảng NGUYÊN VĂN cũ) + nhánh mobile `<div class="... lg:hidden">` (mỗi row = 1 thẻ `data-testid="row-card"`, mỗi cột ≠ 'no' = 1 dòng nhãn–giá trị tái dùng slot). `cardColumns` computed = columns bỏ cột `key==='no'`.

- [ ] **Step 1: Viết test thất bại**

Thêm vào `DataTable.spec.ts` (giữ 3 test cũ):
```ts
it('mobile: render 1 thẻ / row với cặp nhãn–giá trị, ẩn cột "no"', () => {
  const w = mount(DataTable, {
    props: {
      columns: [{ key: 'no', label: 'No' }, { key: 'code', label: 'Mã' }],
      rows: [{ code: 'K1' }, { code: 'K2' }],
    },
  })
  const cards = w.findAll('[data-testid="row-card"]')
  expect(cards.length).toBe(2)
  expect(cards[0].text()).toContain('Mã') // nhãn cột
  expect(cards[0].text()).toContain('K1') // giá trị
  expect(cards[0].text()).not.toContain('No') // cột 'no' ẩn trên card
})

it('desktop branch (table) vẫn còn trong DOM', () => {
  const w = mount(DataTable, {
    props: { columns: [{ key: 'code', label: 'Mã' }], rows: [{ code: 'K1' }] },
  })
  expect(w.find('table').exists()).toBe(true)
})

it('card tái dùng slot cell-* (không phải giá trị thô)', () => {
  const w = mount(DataTable, {
    props: { columns: [{ key: 'code', label: 'Mã' }], rows: [{ code: 'K1' }] },
    slots: { 'cell-code': '<b class="slotted">SLOT</b>' },
  })
  expect(w.find('[data-testid="row-card"] .slotted').exists()).toBe(true)
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run (cwd `mold-profile-fe`): `npm test -- --run src/shared/components/DataTable.spec.ts`
Expected: FAIL — chưa có `data-testid="row-card"` (nhánh card).

- [ ] **Step 3: Sửa `DataTable.vue`**

Thêm computed `cardColumns` vào `<script setup>` (sau `cellValue`):
```ts
import { computed } from 'vue'
```
```ts
// Card mobile bỏ cột thứ tự "no" (không có ý nghĩa khi mỗi row là 1 thẻ).
const cardColumns = computed(() => props.columns.filter((c) => c.key !== 'no'))
```
Thay toàn bộ `<template>` bằng (nhánh desktop = bảng NGUYÊN VĂN cũ bọc `hidden lg:block`; thêm nhánh card `lg:hidden`):
```vue
<template>
  <!-- Desktop (≥lg): bảng y hệt hiện tại — KHÔNG đổi cấu trúc/class bên trong. -->
  <div class="hidden overflow-hidden rounded-lg border border-line bg-card lg:block">
    <table class="w-full border-collapse text-[13px]">
      <thead>
        <tr class="border-b-2 border-line bg-[#f0f1ec]">
          <th
            v-for="col in columns"
            :key="col.key"
            class="px-3 py-2.5 text-[12px] font-semibold text-ink-soft"
            :class="alignClass(col.align)"
          >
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
          <tr
            v-for="(row, rowIndex) in rows"
            :key="rowIndex"
            class="border-b border-line-soft last:border-0 hover:bg-[#f9f9f7]"
            @click="emit('row-click', row)"
          >
            <td
              v-for="col in columns"
              :key="col.key"
              class="px-3 py-2.5 text-ink"
              :class="[alignClass(col.align), col.mono ? 'font-mono' : '']"
            >
              <slot :name="`cell-${col.key}`" :row="row" :row-index="rowIndex" :value="cellValue(row, col.key)">
                {{ cellValue(row, col.key) }}
              </slot>
            </td>
          </tr>
        </template>
      </tbody>
    </table>

    <div v-if="showPagination()" class="border-t border-line-soft px-3 py-2.5">
      <TablePagination
        :page="page!"
        :page-size="pageSize!"
        :total="total!"
        @update:page="(p: number) => emit('update:page', p)"
      />
    </div>
  </div>

  <!-- Mobile (<lg): mỗi row = 1 thẻ nhãn–giá trị, tái dùng slot cell-*. -->
  <div class="flex flex-col gap-2 lg:hidden">
    <div v-if="loading" class="rounded-lg border border-line bg-card px-3 py-8 text-center text-muted">
      Đang tải…
    </div>
    <div v-else-if="rows.length === 0" class="rounded-lg border border-line bg-card px-3 py-8 text-center text-muted">
      Không có dữ liệu.
    </div>
    <template v-else>
      <div
        v-for="(row, rowIndex) in rows"
        :key="rowIndex"
        data-testid="row-card"
        class="rounded-lg border border-line bg-card p-3 transition-colors hover:bg-[#f9f9f7]"
        @click="emit('row-click', row)"
      >
        <div
          v-for="col in cardColumns"
          :key="col.key"
          class="flex items-start justify-between gap-3 border-b border-line-soft py-1.5 last:border-0"
        >
          <span class="flex-none text-[12px] text-ink-soft">{{ col.label }}</span>
          <span class="text-right text-[13px] text-ink" :class="col.mono ? 'font-mono' : ''">
            <slot :name="`cell-${col.key}`" :row="row" :row-index="rowIndex" :value="cellValue(row, col.key)">
              {{ cellValue(row, col.key) }}
            </slot>
          </span>
        </div>
      </div>
    </template>

    <div v-if="showPagination()" class="rounded-lg border border-line bg-card px-3 py-2.5">
      <TablePagination
        :page="page!"
        :page-size="pageSize!"
        :total="total!"
        @update:page="(p: number) => emit('update:page', p)"
      />
    </div>
  </div>
</template>
```
> Ghi chú: `TablePagination` xuất hiện 2 lần (desktop + mobile) — chỉ 1 hiện theo breakpoint. Test `findComponent(TablePagination)` lấy cái đầu (desktop) → vẫn đúng. Nhánh desktop = bản cũ nguyên văn → desktop bất biến.

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/shared/components/DataTable.spec.ts` → PASS (6 test: 3 cũ + 3 mới).
Run: `npm run typecheck` → PASS.
Run: `npm test -- --run` → toàn bộ PASS (MoldListTable + UiGallery không vỡ — slot contract giữ nguyên).

- [ ] **Step 5: Commit**

```bash
git add src/shared/components/DataTable.vue src/shared/components/DataTable.spec.ts
git commit -m "feat(fe): DataTable reflow card tren mobile (desktop giu nguyen tai lg)"
```

---

## Task 2: `AppHeader` — menu hamburger trên mobile

**Files:**
- Modify: `mold-profile-fe/src/widgets/app-header/AppHeader.vue`
- Test: `mold-profile-fe/src/widgets/app-header/AppHeader.spec.ts` (tạo mới)

**Interfaces:**
- Consumes: `TAB_GROUPS` (tokens), `useRoute`/`RouterLink` (vue-router), `AppIcon` (`name`/`size`).
- Produces: nhánh desktop `hidden lg:block` (2 hàng tab NGUYÊN VĂN cũ) + nhánh mobile `lg:hidden` (hamburger `data-testid="mobile-menu-toggle"` + dropdown `data-testid="mobile-nav"` từ `TAB_GROUPS`, đóng khi chọn/bấm ngoài). State `menuOpen: Ref<boolean>`.

- [ ] **Step 1: Viết test thất bại**

Create `AppHeader.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'

vi.mock('vue-router', async () => {
  const actual = await vi.importActual<typeof import('vue-router')>('vue-router')
  return { ...actual, useRoute: () => ({ name: 'dashboard', meta: { title: 'Màn hình tổng' } }) }
})

import AppHeader from './AppHeader.vue'

const mountHeader = () =>
  mount(AppHeader, { global: { stubs: { RouterLink: RouterLinkStub, AppIcon: true } } })

describe('AppHeader', () => {
  it('desktop branch vẫn render tên nhóm tab (giữ nguyên)', () => {
    const w = mountHeader()
    expect(w.text()).toContain('Khuôn MP – Mass production tooling')
  })

  it('mobile: dropdown ẩn ban đầu, hamburger mở → liệt kê tab từ TAB_GROUPS', async () => {
    const w = mountHeader()
    expect(w.find('[data-testid="mobile-nav"]').exists()).toBe(false)
    await w.find('[data-testid="mobile-menu-toggle"]').trigger('click')
    const nav = w.find('[data-testid="mobile-nav"]')
    expect(nav.exists()).toBe(true)
    expect(nav.text()).toContain('Bảo dưỡng') // tab nhóm Khuôn MP
    expect(nav.text()).toContain('Vấn đề') // tab nhóm Khuôn mới
  })

  it('mobile: chọn 1 mục trong dropdown thì đóng dropdown', async () => {
    const w = mountHeader()
    await w.find('[data-testid="mobile-menu-toggle"]').trigger('click')
    // Lấy RouterLink BÊN TRONG mobile-nav (không phải tab desktop) — chỉ mục mobile mới có @click đóng menu.
    const link = w.find('[data-testid="mobile-nav"]').findComponent(RouterLinkStub)
    await link.trigger('click')
    expect(w.find('[data-testid="mobile-nav"]').exists()).toBe(false)
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/widgets/app-header/AppHeader.spec.ts`
Expected: FAIL — chưa có `data-testid="mobile-menu-toggle"`/`mobile-nav`.

- [ ] **Step 3: Sửa `AppHeader.vue`**

Thay toàn bộ file:
```vue
<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'
import AppIcon from '@/shared/components/AppIcon.vue'

const route = useRoute()
function isActive(name: string): boolean {
  return route.name === name
}

// Menu mobile (dưới lg). Đóng khi chọn mục hoặc bấm nền.
const menuOpen = ref(false)
const currentTitle = computed(() => route.meta.title ?? '')
</script>

<template>
  <header class="flex-none bg-brand-500">
    <!-- ===== Desktop (≥lg): 2 hàng tab — GIỮ NGUYÊN prototype ===== -->
    <div class="hidden lg:block">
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

      <!-- Hàng 2: tab (2 dòng vi/en). -->
      <nav class="flex gap-6 overflow-x-auto px-6" aria-label="Điều hướng chính">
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
      </nav>
    </div>

    <!-- ===== Mobile (<lg): tiêu đề màn + hamburger + dropdown ===== -->
    <div class="relative lg:hidden">
      <div class="flex items-center justify-between px-4 py-3">
        <span class="truncate text-[15px] font-bold text-white">{{ currentTitle }}</span>
        <button
          type="button"
          data-testid="mobile-menu-toggle"
          class="flex-none text-white"
          :aria-label="menuOpen ? 'Đóng menu điều hướng' : 'Mở menu điều hướng'"
          :aria-expanded="menuOpen"
          @click="menuOpen = !menuOpen"
        >
          <AppIcon :name="menuOpen ? 'close' : 'menu'" :size="24" />
        </button>
      </div>

      <!-- Nền chặn: bấm ngoài để đóng -->
      <div v-if="menuOpen" class="fixed inset-0 z-40" @click="menuOpen = false" />

      <!-- Dropdown xổ dưới header -->
      <nav
        v-if="menuOpen"
        data-testid="mobile-nav"
        class="absolute left-0 right-0 top-full z-50 max-h-[70vh] overflow-y-auto bg-white shadow-lg"
        aria-label="Điều hướng chính"
      >
        <template v-for="group in TAB_GROUPS" :key="group.label">
          <div class="bg-[#f0f1ec] px-4 py-2 text-[12px] font-semibold text-ink-soft">
            {{ group.label }}
          </div>
          <RouterLink
            v-for="item in group.items"
            :key="item.key"
            :to="{ name: item.route }"
            class="flex flex-col border-b border-line-soft px-4 py-2.5"
            :class="isActive(item.route) ? 'bg-brand-50 font-semibold text-brand-600' : 'text-ink'"
            @click="menuOpen = false"
          >
            <span class="text-[14px]">{{ item.label }}</span>
            <span class="text-[11px] text-muted">{{ item.en }}</span>
          </RouterLink>
        </template>
      </nav>
    </div>
  </header>
</template>
```
> `bg-brand-50`/`text-brand-600` là token brand đã emit (`@theme static`, dùng ở nơi khác). Nếu typecheck/build cảnh báo class không tồn tại thì đổi active sang `bg-[#f0f0f9] text-[#5a5eae]` (giá trị brand-50/600). Ưu tiên dùng token; kiểm build.

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/widgets/app-header/AppHeader.spec.ts` → PASS (3/3).
Run: `npm run typecheck` → PASS. Run: `npm test -- --run` → toàn bộ PASS.

- [ ] **Step 5: Commit**

```bash
git add src/widgets/app-header/AppHeader.vue src/widgets/app-header/AppHeader.spec.ts
git commit -m "feat(fe): AppHeader menu hamburger tren mobile (tab bar desktop giu nguyen tai lg)"
```

---

## Task 3: `DashboardPage` grid + `MoldListPage` toolbar responsive

**Files:**
- Modify: `mold-profile-fe/src/pages/DashboardPage.vue`
- Modify: `mold-profile-fe/src/pages/MoldListPage.vue`
- Test: `mold-profile-fe/src/pages/DashboardPage.spec.ts` + `MoldListPage.spec.ts`

**Interfaces:**
- Produces: Dashboard KPI `grid-cols-1 sm:grid-cols-3`, chart `grid-cols-1 lg:grid-cols-2`; toolbar `flex-wrap` + search `w-full sm:w-64`.

- [ ] **Step 1: Viết test thất bại**

`DashboardPage.spec.ts` — thêm vào describe (giữ test cũ):
```ts
it('grid KPI/chart có breakpoint (mobile 1 cột)', () => {
  const w = mount(DashboardPage)
  const html = w.html()
  expect(html).toContain('grid-cols-1')
  expect(html).toContain('sm:grid-cols-3') // KPI: 3 cột từ sm
  expect(html).toContain('lg:grid-cols-2') // chart: 2 cột từ lg
})
```
`MoldListPage.spec.ts` — thêm (dùng đúng mount có sẵn props stage/title + stub useToast của file):
```ts
it('toolbar responsive: flex-wrap + search full-width dưới sm', () => {
  const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
  const html = w.html()
  expect(html).toContain('flex-wrap')
  expect(html).toContain('sm:w-64')
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/pages/DashboardPage.spec.ts src/pages/MoldListPage.spec.ts`
Expected: FAIL — chưa có class breakpoint (`sm:grid-cols-3`, `flex-wrap`, `sm:w-64`).

- [ ] **Step 3a: `DashboardPage.vue` grid**

Đổi 4 dòng grid (2 khối):
- `<div class="mb-4 grid grid-cols-3 gap-3">` → `<div class="mb-4 grid grid-cols-1 gap-3 sm:grid-cols-3">` (2 chỗ — hàng KPI).
- `<div class="grid grid-cols-2 gap-3">` → `<div class="grid grid-cols-1 gap-3 lg:grid-cols-2">` (2 chỗ — hàng chart).
> Desktop: `sm:grid-cols-3` (≥640px) và `lg:grid-cols-2` (≥1024px) cho đúng 3/2 cột như hiện tại.

- [ ] **Step 3b: `MoldListPage.vue` toolbar**

Trong `<header>`:
- `<header class="flex items-center justify-between gap-3">` → `<header class="flex flex-wrap items-center justify-between gap-3">`.
- Cụm phải `<div class="flex items-center gap-2">` → `<div class="flex flex-wrap items-center gap-2">`.
- `<AppInput v-model="keyword" placeholder="..." class="w-64" />` → `class="w-full sm:w-64"`.
> Desktop ≥640px: search `sm:w-64` = 256px, hàng không wrap (đủ chỗ) → như cũ.

- [ ] **Step 4: Chạy test + typecheck + build**

Run: `npm test -- --run src/pages/DashboardPage.spec.ts src/pages/MoldListPage.spec.ts` → PASS.
Run: `npm run typecheck` → PASS. Run: `npm test -- --run` → toàn bộ PASS. Run: `npm run build` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/pages/DashboardPage.vue src/pages/DashboardPage.spec.ts src/pages/MoldListPage.vue src/pages/MoldListPage.spec.ts
git commit -m "feat(fe): Dashboard grid + MoldListPage toolbar responsive (desktop giu nguyen)"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-fe/CLAUDE.md` — ghi app đã responsive (ngưỡng desktop `lg`=1024px, dưới đó mobile); `DataTable` reflow card; `AppHeader` menu hamburger mobile. Ngắn gọn.

## Self-check khi review
- Nhánh desktop (`hidden lg:block`) của DataTable + AppHeader = code cũ NGUYÊN VĂN (desktop bất biến).
- Card DataTable generic (bỏ cột 'no', tái dùng slot cell-*); MoldListTable + UiGallery không vỡ.
- Hamburger dropdown từ TAB_GROUPS (không hardcode), a11y (aria-label/expanded), đóng khi chọn/bấm ngoài.
- Dashboard/toolbar breakpoint đúng (mobile 1 cột/full-width, desktop 3/2 cột/256px).
- `npm run build` xanh; KHÔNG commit `components.d.ts`.
- **QA thị giác ≥1024px: không lệch prototype** (nghiệm thu tay).

## Ngoài phạm vi
Backend; swipe/bottom-nav; tinh chỉnh tablet 1024–1280; card design riêng per-consumer.
