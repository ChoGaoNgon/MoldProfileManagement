# ToolingHub Slice 0 — Khung app mới + dọn UI cũ — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** App Vue hiện ra đúng khung ToolingHub (header 2 nhóm tab, 7 route placeholder, auth SSO giữ nguyên), gỡ sạch màn/feature cũ khỏi main, viết lại CONTEXT/ROADMAP theo nghiệp vụ mới.

**Architecture:** Chỉ đụng `mold-profile-fe/` + docs — KHÔNG đụng backend. Bỏ sidebar, header thành 2 nhóm tab (Khuôn MP | Khuôn mới); mọi route trỏ 1 `PlaceholderPage` chung; xóa 5 feature cũ + mocks; giữ `features/auth`, `mold-list`, `mold-form`, `mold-products`, `entities/mold`, shared components (slice 1 rework).

**Tech Stack:** Vue 3 + Vite + Nuxt UI v3 + TS + vue-router 4 + Pinia. Spec nguồn: `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md`. Issue: #56, branch `feat/toolinghub-shell-56`.

## Global Constraints

- FE cwd = `mold-profile-fe/`; verify mỗi task: `npm run typecheck` (vue-tsc) + `npm test` (vitest) đều 0 lỗi.
- KHÔNG đụng `mold-profile-be/` ngoài 2 file docs ở Task 4 (`CONTEXT.md` ở root repo, `docs/ROADMAP.md` ở root repo — lưu ý cả 2 nằm NGOÀI mold-profile-be).
- Giữ NGUYÊN VẸN: `features/auth`, `app/stores/auth.ts`, `shared/api/httpClient.ts`, router guard SSO (logic `beforeEach` giữ y nguyên), `AccessDeniedPage.vue`.
- Giữ (không routed, slice 1 dùng lại): `features/mold-list`, `features/mold-form`, `features/mold-products`, `entities/mold`, `shared/components/*`, BADGE palettes trong `tokens.ts`.
- Chuỗi UI tiếng Việt UTF-8 chuẩn. Conventional commits. KHÔNG push (controller push cuối).
- Code cũ tham chiếu tại branch `legacy/mold-profile-v1` — xóa là xóa hẳn khỏi branch làm việc, không comment-out.

---

### Task 1: Router mới + PlaceholderPage + xóa pages cũ

**Files:**
- Create: `mold-profile-fe/src/pages/PlaceholderPage.vue`
- Modify: `mold-profile-fe/src/app/router/index.ts` (thay toàn bộ `routes[]` + block dev `_design`; GIỮ nguyên phần `declare module`, `createRouter`, guard `beforeEach`)
- Delete: `mold-profile-fe/src/pages/{DashboardPage,MoldListPage,MoldDetailPage,MaintenancePage,DocumentsPage,ActivityPage,PermissionsPage,MasterDataPage,BatchPage,DesignReferencePage}.vue` (giữ `AccessDeniedPage.vue`, `PlaceholderPage.vue`)

**Interfaces:**
- Produces: 7 route mới (name → path): `dashboard → /`, `mold-list → /molds`, `maintenance → /maintenance`, `repair → /repair`, `location → /location`, `dev-molds → /dev/molds`, `dev-problems → /dev/problems` (+ `access-denied` giữ nguyên). Task 2 dùng đúng các `name` này cho TAB_GROUPS.

- [ ] **Step 1: Tạo `PlaceholderPage.vue`**

```vue
<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()
const title = route.meta.title ?? ''
</script>

<template>
  <section class="rounded-xl border border-line bg-white p-10 text-center">
    <h2 class="text-lg font-bold text-ink">{{ title }}</h2>
    <p class="mt-2 text-sm text-muted">Màn hình "{{ title }}" — sẽ build ở slice sau (EPIC #55).</p>
  </section>
</template>
```

- [ ] **Step 2: Thay `routes[]` trong `src/app/router/index.ts`**

Thay toàn bộ mảng `routes` + XÓA block `if (import.meta.env.DEV) { ... _design ... }`. Giữ nguyên `declare module`, `createRouter`, guard. Mảng mới:

```ts
// 7 màn ToolingHub (blueprint 2026-07-06): nhóm Khuôn MP (5) + nhóm Khuôn mới (2).
// Names phải khớp TAB_GROUPS (src/shared/config/tokens.ts). Tất cả placeholder —
// màn thật lên dần theo slice 1-4 của EPIC #55.
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'dashboard',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Màn hình tổng', requiresAuth: true },
  },
  {
    path: '/molds',
    name: 'mold-list',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Danh sách khuôn', requiresAuth: true },
  },
  {
    path: '/maintenance',
    name: 'maintenance',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Bảo dưỡng', requiresAuth: true },
  },
  {
    path: '/repair',
    name: 'repair',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Sửa chữa', requiresAuth: true },
  },
  {
    path: '/location',
    name: 'location',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Vị trí khuôn', requiresAuth: true },
  },
  {
    path: '/dev/molds',
    name: 'dev-molds',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Khuôn mới — Danh sách', requiresAuth: true },
  },
  {
    path: '/dev/problems',
    name: 'dev-problems',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Khuôn mới — Vấn đề', requiresAuth: true },
  },
  // Đích khi portal-SSO không cấp được session. KHÔNG có route /login (đăng nhập qua portal).
  {
    path: '/access-denied',
    name: 'access-denied',
    component: () => import('@/pages/AccessDeniedPage.vue'),
    meta: { title: 'Không có quyền truy cập', requiresAuth: false },
  },
]
```

- [ ] **Step 3: Xóa 10 page cũ** (danh sách ở Files trên; giữ `AccessDeniedPage.vue` + `PlaceholderPage.vue`).

- [ ] **Step 4: Verify**

```powershell
# cwd = mold-profile-fe
npm run typecheck
npm test
```
Expected: typecheck 0 lỗi (pages là lá — không ai import chúng); vitest 6 spec pass. Nếu lỗi import dangling → sẽ xử lý ở Task 2/3 nếu thuộc layout/feature, còn lỗi do page thì fix ngay tại đây.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(fe): router ToolingHub 7 route placeholder + go 10 page cu"
```

---

### Task 2: Header 2 nhóm tab + bỏ sidebar

**Files:**
- Modify: `mold-profile-fe/src/shared/config/tokens.ts` (thay `NavItem`/`NAV_ITEMS` bằng `TabItem`/`TAB_GROUPS`; GIỮ nguyên toàn bộ phần `BadgeKind`/`BADGE`/`badgeStyle`)
- Modify: `mold-profile-fe/src/widgets/app-header/AppHeader.vue` (viết lại)
- Modify: `mold-profile-fe/src/app/layouts/DefaultLayout.vue` (bỏ sidebar)
- Delete: `mold-profile-fe/src/widgets/app-sidebar/AppSidebar.vue` (cả thư mục `app-sidebar`)
- Check/Modify: `mold-profile-fe/src/shared/config/tokens.spec.ts` (nếu có assert NAV_ITEMS thì cập nhật sang TAB_GROUPS, giữ test badgeStyle)

**Interfaces:**
- Consumes: route names Task 1.
- Produces: `TAB_GROUPS` export từ tokens.ts:

```ts
export interface TabItem {
  key: string
  label: string
  route: string
}

export interface TabGroup {
  /** Nhãn nhóm hiển thị trên header. */
  label: string
  /** Nhóm "dev" được highlight vàng (Khuôn mới). */
  highlight?: boolean
  items: readonly TabItem[]
}

/** 2 nhóm tab header theo prototype ToolingHub (blueprint §2, §3). */
export const TAB_GROUPS: readonly TabGroup[] = [
  {
    label: 'Khuôn MP',
    items: [
      { key: 'dashboard', label: 'Màn hình tổng', route: 'dashboard' },
      { key: 'list', label: 'Danh sách', route: 'mold-list' },
      { key: 'maintenance', label: 'Bảo dưỡng', route: 'maintenance' },
      { key: 'repair', label: 'Sửa chữa', route: 'repair' },
      { key: 'location', label: 'Vị trí', route: 'location' },
    ],
  },
  {
    label: 'Khuôn mới',
    highlight: true,
    items: [
      { key: 'dev-list', label: 'Danh sách', route: 'dev-molds' },
      { key: 'dev-problem', label: 'Vấn đề', route: 'dev-problems' },
    ],
  },
]
```

- [ ] **Step 1: tokens.ts** — xóa `NavItem` + `NAV_ITEMS` (kèm comment cũ của chúng), thêm block `TabItem/TabGroup/TAB_GROUPS` như trên. Kiểm tra `tokens.spec.ts`: nếu spec assert `NAV_ITEMS` → thay bằng assert tương đương trên `TAB_GROUPS` (vd tổng số item = 7, route names hợp lệ); phần test `badgeStyle` giữ nguyên.

- [ ] **Step 2: `AppHeader.vue` — viết lại toàn bộ**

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
  <header
    class="sticky top-0 z-10 flex h-16 flex-none items-center gap-6 border-b border-line bg-white px-6"
  >
    <div class="flex items-center gap-2.5">
      <div
        class="flex size-9 items-center justify-center rounded-lg bg-primary text-sm font-extrabold text-white"
      >
        HT
      </div>
      <div class="leading-tight">
        <div class="text-sm font-bold text-ink">ToolingHub</div>
        <div class="text-[11px] text-muted">Quản lý khuôn HTMP</div>
      </div>
    </div>

    <nav class="flex min-w-0 flex-1 items-center gap-6 overflow-x-auto">
      <div
        v-for="group in TAB_GROUPS"
        :key="group.label"
        class="flex flex-none items-center gap-1 rounded-lg px-2 py-1"
        :class="group.highlight ? 'ml-auto bg-amber-50 ring-1 ring-amber-200' : ''"
      >
        <span
          class="px-1.5 text-[11px] font-bold uppercase tracking-wide"
          :class="group.highlight ? 'text-amber-700' : 'text-muted'"
        >
          {{ group.label }}
        </span>
        <RouterLink
          v-for="item in group.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="rounded-md px-3 py-1.5 text-[13px] font-semibold transition-colors"
          :class="
            isActive(item.route)
              ? 'bg-primary text-white'
              : 'text-ink-soft hover:bg-surface hover:text-ink'
          "
        >
          {{ item.label }}
        </RouterLink>
      </div>
    </nav>
  </header>
</template>
```

(Bỏ hẳn `USelect` "Góc nhìn bộ phận" mock cũ + nút toggle sidebar — không còn trong thiết kế.)

- [ ] **Step 3: `DefaultLayout.vue` — viết lại toàn bộ**

```vue
<script setup lang="ts">
import AppHeader from '@/widgets/app-header/AppHeader.vue'
</script>

<template>
  <div class="flex h-screen flex-col overflow-hidden bg-surface text-ink">
    <AppHeader />
    <main class="flex-1 overflow-auto p-7">
      <slot />
    </main>
  </div>
</template>
```

- [ ] **Step 4: Xóa thư mục `src/widgets/app-sidebar/`.**

- [ ] **Step 5: Verify** — `npm run typecheck` + `npm test` 0 lỗi.

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(fe): header 2 nhom tab ToolingHub (Khuon MP | Khuon moi), bo sidebar"
```

---

### Task 3: Gỡ 5 feature cũ + mocks + sửa MoldFormModal

**Files:**
- Delete thư mục: `mold-profile-fe/src/features/{documents,master-data,mold-activity,mold-cad,mold-detail}/`
- Delete: `mold-profile-fe/src/shared/mocks/` (cả thư mục) + `mold-profile-fe/src/shared/types/{document.ts,activity.ts}` (GIỮ `shared/types/mold.ts` — `entities/mold`/mold-list còn dùng; kiểm tra bằng grep trước khi xóa file nào trong types)
- Modify: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue` (bỏ phần CAD)

**Interfaces:**
- Consumes: kết quả khảo sát — import chéo duy nhất từ code GIỮ LẠI vào code XÓA là `MoldFormModal.vue:11` → `@/features/mold-cad/ui/CadFileSection.vue`. `ProductChips` (mold-products) GIỮ.

- [ ] **Step 1: Sửa `MoldFormModal.vue`** — xóa dòng `import CadFileSection from '@/features/mold-cad/ui/CadFileSection.vue'` và block template render `<CadFileSection ...>` (đọc file, tìm đúng block section CAD — thường kèm heading/label CAD — xóa trọn block, không để lại wrapper rỗng). KHÔNG đụng `ProductChips`/logic khác.

- [ ] **Step 2: Xóa 5 thư mục feature** (danh sách trên).

- [ ] **Step 3: Xóa mocks + types mồ côi** — trước khi xóa, grep xác nhận: `shared/mocks` chỉ còn được import bởi chính nó (DesignReferencePage đã xóa ở Task 1); `shared/types/document.ts` + `activity.ts` chỉ còn được import bởi mocks. Rồi xóa. Nếu grep lộ consumer khác còn sống → giữ file đó lại và ghi vào report.

- [ ] **Step 4: Quét dangling** — grep toàn `src/` các chuỗi `features/documents|features/master-data|features/mold-activity|features/mold-cad|features/mold-detail|shared/mocks|DesignReference` → phải 0 kết quả (ngoài file trong `design/` nếu có).

- [ ] **Step 5: Verify** — `npm run typecheck` + `npm test` 0 lỗi; `npm run build` thành công (bắt lỗi import động sót).

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "refactor(fe): go 5 feature cu (documents/master-data/activity/cad/detail) + mocks, MoldFormModal bo section CAD"
```

---

### Task 4: Viết lại CONTEXT.md + ROADMAP.md + cập nhật CLAUDE.md

**Files:**
- Modify (viết lại): `CONTEXT.md` (root repo)
- Modify (viết lại): `docs/ROADMAP.md` (root repo)
- Modify: `mold-profile-fe/CLAUDE.md` (mục feature/cấu trúc)
- Modify: `mold-profile-be/CLAUDE.md` (chỉ đoạn "Tổng quan" — 2-3 câu)

**Nguồn sự thật để viết: spec blueprint `mold-profile-be/docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md`** — KHÔNG bịa nội dung ngoài spec. Bản CONTEXT cũ tham chiếu tại branch `legacy/mold-profile-v1`.

- [ ] **Step 1: `CONTEXT.md` mới** — cấu trúc bắt buộc (nội dung từng mục lấy/diễn giải từ blueprint, mục nguồn ghi trong ngoặc):

```markdown
# CONTEXT — ToolingHub (Quản lý vận hành khuôn HTMP)
> Thay thế CONTEXT cũ ("Hồ sơ khuôn") từ 2026-07-06. Bản cũ: branch legacy/mold-profile-v1.
## 1. Tổng quan sản phẩm            (blueprint §1: 2 nhóm khuôn MP/dev, trọng tâm vận hành)
## 2. Màn hình & nghiệp vụ          (blueprint §2: bảng 5 màn MP + 2 tab dev, mô tả từng màn)
## 3. Vòng đời & trạng thái khuôn   (blueprint §4.1: stage develop/production; status Hoạt động/Bảo dưỡng/Sửa chữa/Dừng; vị trí Kho/Máy IM/Xưởng sửa)
## 4. Nghiệp vụ bảo dưỡng           (blueprint §4.2: điều kiện đến hạn 2 vế, check sheet, references)
## 5. Nghiệp vụ sửa chữa            (blueprint §4.3: defectType, can_run, báo cáo + kết quả thử khuôn, sync status)
## 6. Dashboard NG                  (blueprint §4.4: 5 KPI + 2 top-10 + cột khuôn mới)
## 7. Xác thực & phân quyền         (GIỮ từ hệ cũ: SSO portal cookie → /auth/session, RBAC effective = (role ∪ grant) − deny, method security; permission codes map: mold.*, maintenance.*, incident.* = sửa chữa, dashboard.view, master.manage, permission.manage)
## 8. Nền tảng còn sống chưa có UI  (documents/CAD/master_data/activity_log — backend giữ, màn sắp xếp sau)
## 9. Ngoài phạm vi                 (blueprint §7)
```

Độ dài mục tiêu 150–250 dòng, tiếng Việt, đủ để 1 agent mới đọc CONTEXT là hiểu nghiệp vụ không cần mở blueprint.

- [ ] **Step 2: `docs/ROADMAP.md` mới** — bảng phase theo EPIC #55: slice 0 (#56, khung app — đang làm) → 1 (#57) → 2 (#58) → 3 (#59) → 4 (#60), cột: Slice · Issue · Nội dung · Blocked by · Trạng thái; thêm mục "Backlog" (#24 thu hẹp: UI documents/CAD/master/activity/quyền, batch/email) + mục "Đã đóng" 1 dòng (EPIC P2–P5 + #49 → xem ghi chú trong từng issue). Pipeline spec→plan: blueprint → plan slice 0 (file này) → plan slice 1-4 (viết khi đến lượt).

- [ ] **Step 3: `mold-profile-fe/CLAUDE.md`** — cập nhật mục cấu trúc/feature: features hiện còn `auth, mold-list, mold-form, mold-products` (+ sắp thêm dashboard-ng/maintenance/repair/location); layout = header 2 nhóm tab (không sidebar); route 7 màn; gỡ mô tả các feature đã xóa. `mold-profile-be/CLAUDE.md` mục "Tổng quan": thêm 2-3 câu — sản phẩm redesign thành ToolingHub theo blueprint 2026-07-06, backend giữ nguyên các domain, UI làm lại theo EPIC #55.

- [ ] **Step 4: Verify** — đọc lướt chéo: CONTEXT không còn nhắc nghiệp vụ đã bỏ (thử khuôn/bàn giao/shot) như thể còn tồn tại; ROADMAP khớp số issue thật (#56–#60).

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "docs: viet lai CONTEXT + ROADMAP theo ToolingHub, cap nhat CLAUDE fe/be"
```

---

## Verification cuối (trước PR)

1. `npm run typecheck` + `npm test` + `npm run build` (mold-profile-fe) — 0 lỗi.
2. Verify tay: chạy BE (docker) + `npm run dev` → login SSO → thấy header 2 nhóm 7 tab, click từng tab ra placeholder đúng title, `/access-denied` hoạt động; các URL cũ (`/documents`, `/master`, `/molds/1`…) không còn route (fallback về đâu? — vue-router không khai catch-all: giữ nguyên hành vi hiện tại, ghi nhận nếu cần catch-all thì thêm ở slice sau).
3. BE không đổi: `mvn test -pl application/api` vẫn xanh (chạy 1 lần xác nhận không ai đụng nhầm).
4. Mở PR `Closes #56`.
