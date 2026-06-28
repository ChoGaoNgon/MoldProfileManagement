# AI Development Standards

> Chi tiết mở rộng (Development Workflow, Reactivity, Composable/Adaptable, UI/UX, Design System, Enterprise/Table UX, Performance, Naming Conventions) đã tách sang [`docs/frontend-standards.md`](docs/frontend-standards.md). File này giữ luật cứng + checklist.

## Required Skills

For every frontend task, automatically evaluate and apply:

* ui-ux-pro-max
* vue-best-practices
* create-adaptable-composable
* vue-testing-best-practices
* vue-debug-guides

Before implementation:

1. Evaluate relevant skills.
2. Explain architecture decisions.
3. Design before coding.
4. Generate production-ready code.

Do not ignore installed skills.

---

# Tech Stack

Frontend:

* Vue 3
* TypeScript
* Vite
* Vue Router
* Pinia
* Nuxt UI
* Axios
* TanStack Query
* VeeValidate

Always generate code compatible with this stack.

---

# Vue Standards

Always use:

```vue
<script setup lang="ts">
```

Always use:

* Composition API
* TypeScript
* Composables

Never generate:

```ts
export default {}
```

unless explicitly requested.

Prefer:

* ref
* computed
* composables

Avoid unnecessary watch().

Prefer computed() whenever possible.

---

# Feature-Sliced Architecture

Use Feature-Sliced Design.

Structure:

```text
src/
├── app/
│   ├── router/
│   ├── providers/
│   └── layouts/
│
├── pages/
│
├── widgets/
│
├── features/
│
├── entities/
│
├── shared/
│   ├── api/
│   ├── components/
│   ├── composables/
│   ├── constants/
│   ├── types/
│   ├── validation/
│   └── utils/
│
└── assets/
```

Rules:

* Pages orchestrate features
* Widgets compose features
* Features contain business functionality
* Entities contain domain models
* Shared contains reusable code

---

# Component Architecture

One component = one responsibility.

Design component boundaries before coding.

Target:

* Components < 300 lines
* Functions < 50 lines
* Composables < 150 lines

Avoid God Components.

If complexity grows:

* Extract composables
* Extract child components

---

# Data Flow

Follow:

Props Down
Events Up

Prefer explicit props and emits.

Avoid deep prop drilling.

Use provide/inject only for shared context.

---

# TypeScript Standards

Assume:

```json
{
  "strict": true
}
```

Rules:

* Never use any
* Never disable TypeScript checks
* Explicit return types for exported functions
* Strongly typed props
* Strongly typed emits
* Strongly typed API responses

Prefer `interface` for DTOs; `type` for unions.

```ts
// Bad
const data: any = response.data
// Good
const data: MoldDto = response.data
```

---

# API Layer

Never call Axios directly in components.

Create dedicated API modules.

Example:

```text
features/mold/api/moldApi.ts
```

Pattern:

```ts
export const moldApi = {
  getList,
  getDetail,
  create,
  update,
  delete
}
```

Components must never import Axios.

---

# Server State

Use TanStack Query.

Use `useQuery()` / `useMutation()` for all server data (Mold List, Mold Detail, Maintenance History, Reports…).

Use `queryClient.invalidateQueries()` after mutations.

Do not store server state in Pinia.

---

# Client State

Use Pinia only for:

* Authentication
* Current User
* Permissions
* Theme
* Application Settings

Do not use Pinia for API data (no `moldStore.ts`/`maintenanceStore.ts` chứa data fetch về).

---

# Forms

Use VeeValidate; prefer Zod or Yup for schema.

Validation rules must be reusable. Avoid manual validation logic inside components.

Requirements: inline validation · submit loading state · clear error messages.

> **Lưu ý (zod v4):** `@vee-validate/zod` hiện **xung đột peer-dep với zod v4** (chưa cài được). Pattern đang dùng: giữ schema Zod tái dùng ở `shared/validation/`, validate bằng `schema.safeParse()` trong **composable** (vd `features/mold-form/model/useMoldForm.ts`) — KHÔNG để logic validate trong component. Khi adapter hỗ trợ zod v4, có thể chuyển sang `toTypedSchema` của VeeValidate.

---

# Routing

Use Vue Router. Requirements: named routes · lazy-loaded pages · route meta.

```ts
meta: { requiresAuth: true }
```

---

# Nuxt UI

Prefer Nuxt UI components first. Do not reinvent components already available in Nuxt UI.

Requirements: responsive · accessible · consistent spacing · consistent sizing. Avoid custom components unless necessary.

---

# Accessibility

All UI must support: keyboard navigation · semantic HTML · form labels · loading states · empty states · error states.

Accessibility is mandatory.

---

# Error Handling

Never ignore errors. Always: handle API errors · provide user feedback · log unexpected failures.

```ts
// Bad
catch (e) {}
```

---

# Testing

Follow vue-testing-best-practices. Use Vitest + Vue Test Utils.

Test: composables · business logic · form validation · component contracts. Avoid implementation-detail testing.

---

# Decision Priority

When multiple skills provide guidance:

1. Project Architecture Rules
2. Vue Best Practices
3. Adaptable Composables
4. UI/UX Standards
5. Personal Preferences

If conflicts occur:

* Maintainability over cleverness
* Accessibility over visual aesthetics
* Architecture over convenience

---

# Code Generation Requirements

Every generated solution must:

1. Use Vue 3 Composition API.
2. Use script setup.
3. Use strict TypeScript.
4. Follow Feature-Sliced Design.
5. Use composables for business logic.
6. Use Axios API layer.
7. Use TanStack Query for server state.
8. Use Pinia only for client state.
9. Use VeeValidate for forms.
10. Prefer Nuxt UI components.
11. Follow vuejs-ai skills.
12. Apply ui-ux-pro-max recommendations.
13. Be production-ready.
14. Never use any.
15. Never call Axios in components.
16. Never store server state in Pinia.

---

# Logging

Dùng logger có sẵn: `import { createLogger } from '@/shared/utils/logger'` → `const log = createLogger('<scope>')`. KHÔNG gọi `console.*` trực tiếp. Mức log gated theo `VITE_LOG_LEVEL` (dev=debug, prod=warn). Tuân thủ "Nguyên tắc chung" + "Correlation" + "Review Checklist" ở root CLAUDE.md (gồm cả luật KHÔNG log dữ liệu nhạy cảm).

## Log bắt buộc

- API request thất bại (đã có sẵn ở interceptor `httpClient`, scope `http`).
- Runtime exception (đã có `app.config.errorHandler` + Vue Query `onError`, scope `app`).
- Hành động người dùng quan trọng: submit form, checkout, upload file, login/logout.

## Cấu trúc log sự kiện

Khi log user action / business event, kèm context: `timestamp` (logger tự thêm), `page/screen`, `userId` (nếu có), `eventName`, `metadata`.

```ts
const log = createLogger('mold-list')
log.info('submitFilter', { page: 'MoldListPage', userId, filters })
```

## Error tracking

- Mọi uncaught exception nên được gửi về hệ thống monitoring (Sentry hoặc tương đương); log kèm: route hiện tại, browser/device, `requestId` nếu có.

> **Trạng thái hiện tại:** `X-Request-Id` **đã wire** — `shared/api/httpClient.ts` sinh id mỗi request (`crypto.randomUUID()`), gắn header (BE đọc vào MDC `x-trace-id`) và log kèm `[req=...]`. **Chưa wire:** transport **Sentry/remote** và **structured fields** chuẩn hóa (page/userId/eventName/metadata) — bổ sung sau trong `shared/utils/logger.ts`.
