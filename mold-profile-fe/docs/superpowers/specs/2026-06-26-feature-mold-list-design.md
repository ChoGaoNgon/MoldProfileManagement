# Feature mẫu: Mold List (FSD vertical slice)

**Ngày:** 2026-06-26
**Phạm vi:** Feature `mold-list` làm mẫu pattern FSD cho frontend. FE-only (backend chưa có Mold) — gọi contract giả định, có dev mock để demo data.

## Mục tiêu

Một vertical slice hoàn chỉnh (api → composable/query → ui → page → route) đúng `mold-profile-fe/CLAUDE.md`, để các feature CRUD sau copy theo.

## Contract API (giả định, khớp envelope thật của backend)

- Request: `GET /api/v1/admin/molds?pageNum={1-based}&pageSize={default 20}`
- Response: `{ "data": Mold[], "page": { total, pageNum, pageSize, pages } }`

## Domain

- `Mold`: `moldId: number, moldCode: string, moldName: string, status: MoldStatus, currentShot: number, updatedAt: string`
- `MoldStatus`: `NEW | TESTING | HANDOVER | PRODUCTION | MAINTENANCE | STORAGE` — mỗi giá trị có nhãn tiếng Việt + màu badge (Nuxt UI color).

## Cấu trúc file (chiều import: pages → features → entities → shared)

```
src/
├── shared/
│   ├── api/pagination.ts          # PaginationParams, PageMeta, PaginatedResponse<T>
│   └── constants/pagination.ts    # DEFAULT_PAGE_NUM=1, DEFAULT_PAGE_SIZE=20
├── entities/mold/
│   ├── model/mold.ts              # Mold, MoldStatus, MOLD_STATUS_META (nhãn/màu)
│   └── index.ts
├── features/mold-list/
│   ├── api/moldListApi.ts         # fetchMoldList(params): hit httpClient hoặc mock
│   ├── api/moldList.mock.ts       # fixture ~25 bản ghi
│   ├── model/useMoldList.ts       # useQuery(['molds', pageNum]) → adaptable (MaybeRefOrGetter)
│   ├── ui/MoldListTable.vue       # UTable + cột status UBadge + loading/empty
│   └── index.ts                   # barrel
├── pages/MoldListPage.vue         # orchestrate
└── app/router/index.ts            # + route /molds
```

## Data flow

`MoldListPage` giữ `pageNum` (ref) → `useMoldList(() => pageNum.value)` → TanStack `useQuery` key `['molds', pageNum]` → `fetchMoldList` → `httpClient` GET (hoặc mock nếu `VITE_USE_MOCK=true`). Server-state nằm trong TanStack Query — KHÔNG đẩy vào Pinia.

## Trạng thái UI (Nuxt UI)

- Loading: `UTable :loading="true"`.
- Error: `UAlert color="error"` + nút "Thử lại" gọi `refetch`.
- Empty: empty slot của `UTable`.
- Pagination: `UPagination` bound `pageNum` / `total` / `pageSize`.

## Dev mock

`VITE_USE_MOCK` (mặc định `true` trong `.env.example`). `moldListApi.fetchMoldList`: nếu bật → trả slice của fixture theo pageNum/pageSize (mô phỏng phân trang, không gọi mạng); nếu tắt → gọi `httpClient`. Không thêm dependency.

## Verify (definition of done)

1. `npm run typecheck` pass.
2. `npm run dev` boot, route `/molds` render bảng có data (mock on) + đổi trang chạy.
3. Tắt mock (`VITE_USE_MOCK=false`) → trang hiện error state đúng cách (vì backend Mold chưa có).

## Ngoài phạm vi (YAGNI)

Search/filter, sort, create/edit/delete, trang detail, i18n, test. Mở rộng sau theo cùng pattern.
