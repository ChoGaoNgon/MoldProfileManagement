# Frontend Scaffold — Vue 3 + Vite SPA + Nuxt UI (FSD)

**Ngày:** 2026-06-26
**Phạm vi:** Khởi tạo khung (skeleton) cho `mold-profile-fe/`. Chỉ cấu trúc + config + deps + 1 trang Home placeholder. KHÔNG có feature nghiệp vụ.

## Mục tiêu

Dựng project frontend trống nhưng chạy được, đúng stack và cấu trúc Feature-Sliced Design đã khai trong `mold-profile-fe/CLAUDE.md`, để các feature sau được build trên nền chuẩn.

## Stack & dependencies

- **Core:** `vue` 3, `vue-router` 4, `pinia`, `axios`, `@tanstack/vue-query`, `vee-validate` + `zod`, `@nuxt/ui` v3 (Vue standalone — KHÔNG dùng Nuxt; Tailwind v4 nạp qua plugin `@nuxt/ui/vite`).
- **Dev:** `vite`, `@vitejs/plugin-vue`, `typescript` (strict), `vue-tsc`, `@types/node`.

## Cấu trúc thư mục (FSD)

```
mold-profile-fe/
├── index.html · vite.config.ts · tsconfig.json · tsconfig.node.json
├── package.json · .gitignore · .env.example · env.d.ts
└── src/
    ├── main.ts                    # createApp, cài providers, mount
    ├── App.vue                    # bọc <UApp> + <RouterView>
    ├── app/
    │   ├── router/index.ts        # Vue Router, lazy routes, meta.requiresAuth
    │   ├── providers/index.ts     # cài Pinia + VueQuery + Nuxt UI plugin
    │   └── layouts/DefaultLayout.vue
    ├── pages/HomePage.vue         # placeholder duy nhất
    ├── widgets/                   # rỗng (.gitkeep)
    ├── features/                  # rỗng (.gitkeep)
    ├── entities/                  # rỗng (.gitkeep)
    ├── shared/
    │   ├── api/httpClient.ts      # axios instance, baseURL = VITE_API_BASE
    │   ├── components/ · composables/ · constants/ · types/ · validation/ · utils/  (.gitkeep)
    └── assets/main.css            # @import "tailwindcss"; @import "@nuxt/ui";
```

Chiều import (FSD): `app → pages → widgets → features → entities → shared`.

## Cấu hình chốt

| Mục | Giá trị |
|---|---|
| Path alias | `@` → `src` |
| Dev server port | `3000` (khớp docker trong CONTEXT.md) |
| TypeScript | `strict: true` (CLAUDE.md: never use `any`) |
| `VITE_API_BASE` | `http://localhost:9000/api/v1` (backend thật: port 9000, context path `/api/v1`) |
| Server-state | TanStack Query (wire sẵn, chưa có query) |
| Client-state | Pinia (wire sẵn, chưa có store) |

## Verify (definition of done)

1. `npm install` thành công.
2. `npm run typecheck` (`vue-tsc --noEmit`) pass.
3. `npm run dev` boot OK ở port 3000, trang Home render (gồm 1 component Nuxt UI để xác nhận Tailwind/Nuxt UI hoạt động).

## Ngoài phạm vi (YAGNI)

ESLint/Prettier, feature nghiệp vụ, store/query thật, test setup, Dockerfile. Thêm sau khi cần.
