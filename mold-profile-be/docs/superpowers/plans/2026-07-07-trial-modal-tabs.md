# Thử khuôn NMD — Slice 1: Tab hóa modal Sửa khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor modal Sửa khuôn thành 3 tab (Thông tin / Lịch sử thay đổi / Thử khuôn NMD placeholder); chế độ Thêm mới giữ form 1 mạch.

**Architecture:** Đổi TRONG chính `MoldFormModal.vue` (không tách component con — vì `useMoldForm`/`useMoldActivities`/`useToast` gọi ở top-level, tách ra sẽ khởi tạo lại state). Dùng `PageTabs` (shared) làm thanh tab; nội dung theo `activeTab` (v-show cho `info` để giữ state form khi chuyển tab, v-if cho history/trial). Contract props/emit của modal giữ nguyên → consumer `MoldListPage` không đổi.

**Tech Stack:** Vue 3.5 + Vite, Nuxt UI v3, TanStack Query, vitest + happy-dom.

## Global Constraints

- **FE-only, prefactor:** KHÔNG đụng backend, KHÔNG thêm field/nghiệp vụ/validate. Chỉ tái cấu trúc modal + dời lịch sử vào tab + dựng khung tab thử khuôn TRỐNG (placeholder).
- **Giữ contract `MoldFormModal`:** props `{ open, mode, moldId?, initial? }` + emit `{ close, saved: [mold: MoldDetail] }` — consumer duy nhất `MoldListPage.vue` KHÔNG được vỡ.
- **Create mode:** giữ form 1 mạch, KHÔNG tab bar (khuôn chưa tạo → chưa có lịch sử/thử khuôn).
- **Edit mode:** 3 tab qua `PageTabs` (`{ key, label }[]` + `v-model`): `info` (Thông tin, mặc định) / `history` (Lịch sử thay đổi) / `trial` (Thử khuôn NMD — placeholder).
- **Footer:** Hủy/Lưu chỉ ở tab `info` (hoặc create); tab `history`/`trial` chỉ có "Đóng".
- **Giữ nguyên:** `useMoldForm`, `useMoldActivities`, `ProductChips`, `MoldHistoryTimeline` (chỉ đổi NƠI nhúng), field/section/validate, size R×C×D, datalist.
- **Width:** `ModalShell :width` 820 → 900.
- **Verify:** `npm run typecheck` + `npm test` + `npm run build` xanh (cwd `mold-profile-fe/`). KHÔNG commit `components.d.ts`.

---

## File Structure
- `src/features/mold-form/ui/MoldFormModal.vue` — **sửa**: thêm `PageTabs` + `activeTab`; bọc form info trong tab; dời `MoldHistoryTimeline` sang tab `history`; thêm tab `trial` placeholder; footer theo tab; width 900.
- `src/features/mold-form/ui/MoldFormModal.spec.ts` — **tạo**: test cấu trúc tab (create/edit) + footer.

---

## Task 1: Tab hóa `MoldFormModal`

**Files:**
- Modify: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue`
- Test: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.spec.ts` (tạo mới)

**Interfaces:**
- Consumes: `PageTabs` (`{ tabs: {key,label}[]; modelValue }` + emit `update:modelValue`), `MoldHistoryTimeline`/`useMoldActivities`, `ProductChips`, `useMoldForm` — tất cả đã có.
- Produces: `MoldFormModal` giữ nguyên props/emit; nội bộ thêm `activeTab: Ref<string>` (`'info'|'history'|'trial'`, mặc định `'info'`), const `TABS` (3 tab). Edit render `PageTabs`; create không.

- [ ] **Step 1: Viết test thất bại**

Create `MoldFormModal.spec.ts`:
```ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref, reactive } from 'vue'

// useMoldForm khởi tạo mutation (vue-query) → mock để test không cần QueryClient.
vi.mock('../model/useMoldForm', () => ({
  useMoldForm: () => ({
    values: reactive({ size: '' }),
    errors: ref<Record<string, string>>({}),
    submit: vi.fn(),
    isSaving: ref(false),
    saveError: ref(null),
  }),
}))

// Lịch sử: stub timeline + composable (tránh vue-query).
vi.mock('@/features/mold-history', () => ({
  MoldHistoryTimeline: { name: 'MoldHistoryTimeline', template: '<div class="history-stub">HISTORY</div>' },
  useMoldActivities: () => ({ activities: ref([]), isLoading: ref(false) }),
}))

// ProductChips + API (edit mode) — tránh useAuthSession/vue-query.
vi.mock('@/features/mold-products/ui/ProductChips.vue', () => ({
  default: { name: 'ProductChips', template: '<div class="chips-stub" />' },
}))
vi.mock('@/features/mold-products/api/moldProductApi', () => ({ addProduct: vi.fn() }))

import MoldFormModal from './MoldFormModal.vue'

// ModalShell teleport ra body → stub để render slot inline (body + footer) cho test đọc được.
const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div class="modal-stub"><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
  AppSelect: { template: '<select class="appselect-stub" />' },
  UButton: { template: '<button><slot /></button>' },
  UBadge: true,
  UInput: true,
  UIcon: true,
  UAlert: true,
}

const mountModal = (mode: 'create' | 'edit') =>
  mount(MoldFormModal, {
    props: { open: true, mode, moldId: mode === 'edit' ? 1 : undefined },
    global: { stubs },
  })

describe('MoldFormModal — tab', () => {
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
  })

  it('edit: có thanh tab 3 mục, mặc định tab Thông tin', () => {
    const w = mountModal('edit')
    const tablist = w.find('[role="tablist"]')
    expect(tablist.exists()).toBe(true)
    const text = tablist.text()
    expect(text).toContain('Thông tin')
    expect(text).toContain('Lịch sử thay đổi')
    expect(text).toContain('Thử khuôn (NMD)')
    // tab info mặc định: hiện khối "Thông tin khuôn"
    expect(w.text()).toContain('Thông tin khuôn')
  })

  it('edit: chuyển tab Lịch sử → hiện timeline; tab Thử khuôn → placeholder', async () => {
    const w = mountModal('edit')
    const tabs = w.findAll('[role="tab"]')
    // tab thứ 2 = Lịch sử thay đổi
    await tabs[1].trigger('click')
    expect(w.find('.history-stub').exists()).toBe(true)
    // tab thứ 3 = Thử khuôn (NMD)
    await tabs[2].trigger('click')
    expect(w.text()).toContain('sẽ bổ sung')
    expect(w.find('.history-stub').exists()).toBe(false)
  })

  it('create: KHÔNG có thanh tab (form 1 mạch)', () => {
    const w = mountModal('create')
    expect(w.find('[role="tablist"]').exists()).toBe(false)
    expect(w.text()).toContain('Thông tin khuôn')
  })

  it('footer: tab info có nút Lưu; tab lịch sử chỉ có Đóng', async () => {
    const w = mountModal('edit')
    const footer = () => w.find('[data-testid="footer"]').text()
    expect(footer()).toContain('Lưu')
    await w.findAll('[role="tab"]')[1].trigger('click')
    expect(footer()).toContain('Đóng')
    expect(footer()).not.toContain('Lưu')
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run (cwd `mold-profile-fe`): `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts`
Expected: FAIL — chưa có `[role="tablist"]` / tab logic.

- [ ] **Step 3: Refactor `MoldFormModal.vue`**

**3a. Script** — thêm import + state (sau dòng `import { MoldHistoryTimeline, useMoldActivities } from '@/features/mold-history'`):
```ts
import PageTabs, { type PageTab } from '@/shared/components/PageTabs.vue'
```
Thêm sau khai báo `emit` (hoặc gần đầu, sau `const toast = useToast()`):
```ts
/** Tab hiện hành trong modal Sửa (create không dùng tab). */
const activeTab = ref('info')
const TABS: PageTab[] = [
  { key: 'info', label: 'Thông tin' },
  { key: 'history', label: 'Lịch sử thay đổi' },
  { key: 'trial', label: 'Thử khuôn (NMD)' },
]
```

**3b. Template** — thay toàn bộ `<template>` bằng (giữ NGUYÊN nội dung 5 section + Sản phẩm + Bảo dưỡng + datalist + saveError; chỉ đổi: width 900, thêm PageTabs, bọc form theo tab, dời history sang tab, thêm trial tab, footer theo tab):
```vue
<template>
  <ModalShell
    :open="open"
    :title="mode === 'create' ? 'Thêm khuôn' : 'Sửa khuôn'"
    :width="900"
    @close="emit('close')"
  >
    <!-- Thanh tab: chỉ ở chế độ Sửa (create là form 1 mạch) -->
    <PageTabs v-if="mode === 'edit'" v-model="activeTab" :tabs="TABS" class="mb-4" />

    <!-- ===== Tab: THÔNG TIN (create luôn hiện; edit hiện khi activeTab='info') -->
    <!-- v-show để GIỮ state form khi chuyển tab qua lại -->
    <form
      v-show="mode === 'create' || activeTab === 'info'"
      class="flex flex-col gap-6"
      @submit.prevent="submit"
    >
      <!-- ===== Khối: THÔNG TIN KHUÔN ===== -->
      <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
        Thông tin khuôn
      </h2>

      <section v-for="sec in MOLD_INFO_SECTIONS" :key="sec.title">
        <h3 class="mb-2 text-sm font-bold text-ink">{{ sec.title }}</h3>
        <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <div
            v-for="f in sec.fields"
            :key="f.key"
            class="flex flex-col gap-1"
            :class="{ 'sm:col-span-2 lg:col-span-3': f.textarea }"
          >
            <label class="text-xs font-semibold text-ink-soft">
              {{ f.label }}<span v-if="f.required" class="text-error"> *</span>
            </label>

            <div v-if="f.dim" class="flex items-center gap-1">
              <input
                v-model="sizeParts.r"
                type="number"
                placeholder="R"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span class="flex-none text-muted">×</span>
              <input
                v-model="sizeParts.c"
                type="number"
                placeholder="C"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span class="flex-none text-muted">×</span>
              <input
                v-model="sizeParts.d"
                type="number"
                placeholder="D"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
            </div>
            <textarea
              v-else-if="f.textarea"
              v-model="values[f.key]"
              rows="2"
              class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
            />
            <AppSelect
              v-else-if="f.select"
              v-model="values[f.key]"
              :items="f.select"
              placeholder="Chọn…"
            />
            <input
              v-else
              v-model="values[f.key]"
              :type="f.number ? 'number' : f.date ? 'date' : 'text'"
              :list="f.list ? `opt-${f.list}` : undefined"
              class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
            />

            <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
          </div>
        </div>
      </section>

      <!-- Section Sản phẩm -->
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Sản phẩm</h3>

        <div v-if="mode === 'create'" class="flex flex-col gap-3">
          <div class="flex min-h-8 flex-wrap gap-2">
            <span v-if="!localProductCodes.length" class="text-sm text-muted">Chưa có sản phẩm</span>
            <UBadge
              v-for="code in localProductCodes"
              :key="code"
              color="neutral"
              variant="subtle"
              class="flex items-center gap-1"
            >
              <span>{{ code }}</span>
              <button
                type="button"
                :aria-label="`Xóa sản phẩm ${code}`"
                class="ml-1 inline-flex items-center rounded text-muted transition-colors hover:text-red-500 focus:outline-none"
                @click="removeLocal(code)"
              >
                <UIcon name="i-lucide-x" class="size-3.5" aria-hidden="true" />
              </button>
            </UBadge>
          </div>
          <div class="flex flex-col gap-1">
            <div class="flex gap-2">
              <UInput
                v-model="localInput"
                placeholder="Mã sản phẩm"
                aria-label="Nhập mã sản phẩm"
                class="flex-1"
                @keydown.enter.prevent="addLocal"
              />
              <UButton type="button" :disabled="!localInput.trim()" @click="addLocal">
                ＋ Thêm SP
              </UButton>
            </div>
            <p v-if="localCodeError" class="text-xs text-error">{{ localCodeError }}</p>
          </div>
        </div>

        <ProductChips v-else-if="mode === 'edit' && props.moldId" :mold-id="props.moldId" />
      </section>

      <!-- ===== Khối: THÔNG TIN BẢO DƯỠNG ===== -->
      <div class="flex flex-col gap-5 border-t-4 border-line pt-6">
        <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
          Thông tin bảo dưỡng
        </h2>

        <section v-for="sec in MAINTENANCE_SECTIONS" :key="sec.title">
          <h3 class="mb-2 text-sm font-bold text-ink">{{ sec.title }}</h3>
          <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
            <div
              v-for="f in sec.fields"
              :key="f.key"
              class="flex flex-col gap-1"
              :class="{ 'sm:col-span-2 lg:col-span-3': f.textarea }"
            >
              <label class="text-xs font-semibold text-ink-soft">
                {{ f.label }}<span v-if="f.required" class="text-error"> *</span>
              </label>
              <textarea
                v-if="f.textarea"
                v-model="values[f.key]"
                rows="2"
                class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <input
                v-else
                v-model="values[f.key]"
                :type="f.number ? 'number' : f.date ? 'date' : 'text'"
                :list="f.list ? `opt-${f.list}` : undefined"
                class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
            </div>
          </div>
        </section>
      </div>

      <UAlert
        v-if="saveError"
        class="mt-1"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Lưu khuôn thất bại"
        :description="String(saveError?.message ?? '')"
      />
    </form>

    <!-- ===== Tab: LỊCH SỬ THAY ĐỔI ===== -->
    <div v-if="mode === 'edit' && activeTab === 'history'" class="flex flex-col gap-3">
      <MoldHistoryTimeline :activities="history" :loading="historyLoading" />
    </div>

    <!-- ===== Tab: THỬ KHUÔN (NMD) — placeholder (nội dung thật ở slice 2) ===== -->
    <div
      v-if="mode === 'edit' && activeTab === 'trial'"
      class="flex min-h-[160px] items-center justify-center text-sm text-muted"
    >
      Nội dung thử khuôn (NMD) sẽ bổ sung ở bước sau.
    </div>

    <!-- datalist gợi ý (luôn render để input `list` hoạt động) -->
    <datalist v-for="(opts, key) in MOLD_OPTIONS" :id="`opt-${key}`" :key="key">
      <option v-for="o in opts" :key="o" :value="o" />
    </datalist>

    <template #footer>
      <!-- Tab Thông tin (hoặc create): Hủy + Lưu. Tab khác: chỉ Đóng. -->
      <template v-if="mode === 'create' || activeTab === 'info'">
        <UButton color="neutral" variant="ghost" @click="emit('close')">Hủy</UButton>
        <UButton :loading="isSubmitting" @click="submit">Lưu</UButton>
      </template>
      <UButton v-else color="neutral" variant="ghost" @click="emit('close')">Đóng</UButton>
    </template>
  </ModalShell>
</template>
```
> Thay đổi so với bản cũ: (1) width 820→900; (2) thêm `<PageTabs>` (edit); (3) `<form>` thêm `v-show="mode==='create' || activeTab==='info'"`; (4) **dời** khối "Lịch sử thay đổi" ra khỏi `<form>` thành tab riêng (`v-if activeTab==='history'`, bỏ tiêu đề h2 vì tab đã là nhãn); (5) thêm tab trial placeholder; (6) `saveError` chuyển vào trong `<form>` (chỉ hiện ở tab info); (7) footer conditional. Nội dung 5 section + Sản phẩm + Bảo dưỡng + datalist giữ NGUYÊN.

- [ ] **Step 4: Chạy test + typecheck + build**

Run: `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts` → PASS (4/4).
Run: `npm run typecheck` → PASS.
Run: `npm test -- --run` → toàn bộ PASS (MoldListPage.spec mock MoldFormModal → không vỡ).
Run: `npm run build` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/features/mold-form/ui/MoldFormModal.vue src/features/mold-form/ui/MoldFormModal.spec.ts
git commit -m "feat(fe): tab hoa modal Sua khuon (Thong tin/Lich su/Thu khuon NMD) — prefactor"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-fe/CLAUDE.md` — ghi `MoldFormModal` (edit) đã tab hóa: 3 tab Thông tin/Lịch sử thay đổi/Thử khuôn (NMD placeholder); create giữ form 1 mạch. Ngắn gọn. Ghi nghiệp vụ thử khuôn (NMD) sẽ dựng ở slice 2/3.

## Self-check khi review
- Contract props/emit `MoldFormModal` không đổi → `MoldListPage` không vỡ (mock trong spec vẫn pass).
- Create: không tab bar; edit: 3 tab, mặc định info.
- Lịch sử chỉ đổi NƠI nhúng (tab history), `useMoldActivities`/timeline giữ nguyên.
- v-show cho form info (giữ state khi chuyển tab); footer Lưu chỉ ở info.
- Không thêm field/nghiệp vụ/backend. `npm run build` xanh; KHÔNG commit `components.d.ts`.

## Ngoài phạm vi (→ slice 2/3)
Nghiệp vụ thử khuôn (4 nút, T-loop, ghi nhận), upload ảnh/file + xem inline, bàn giao→MP, backend. Gate tab trial theo stage.
