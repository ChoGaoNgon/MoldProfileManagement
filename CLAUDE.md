# CLAUDE.md

Hướng dẫn cho AI/agent làm việc trong monorepo **Quản lý Hồ sơ Khuôn (HTMP)**. Đọc trước khi sửa code.

## Cấu trúc dự án

Monorepo gồm 2 phần, mỗi phần có CLAUDE.md riêng:

| Phần | Thư mục | Stack | Rule chi tiết |
|---|---|---|---|
| **Backend** | `mold-profile-be/` | Spring Boot 3 multi-module, Java 21, MyBatis, PostgreSQL 16, Spring Security 6 + JWT | [`mold-profile-be/CLAUDE.md`](mold-profile-be/CLAUDE.md) |
| **Frontend** | `mold-profile-fe/` | Vue 3 (Vite SPA) + Nuxt UI + TypeScript | [`mold-profile-fe/CLAUDE.md`](mold-profile-fe/CLAUDE.md) |

> Spec nghiệp vụ đầy đủ: [`CONTEXT.md`](CONTEXT.md).

## Định tuyến task (task routing)

Trước khi làm bất kỳ task nào, xác định nó thuộc phần nào và **đọc + tuân thủ CLAUDE.md tương ứng**:

- **Task backend** (API, DB, Java, Spring, MyBatis, migration, batch...) → theo [`mold-profile-be/CLAUDE.md`](mold-profile-be/CLAUDE.md).
  Thư mục gốc project Spring Boot là `mold-profile-be/` — **mọi lệnh build/test/scaffold chạy với cwd = thư mục này**, KHÔNG phải root monorepo.
  Tạo API mới → dùng skill `springboot-create-api`.

- **Task frontend** (UI, Vue 3, Vite, Nuxt UI, component, form, routing...) → theo [`mold-profile-fe/CLAUDE.md`](mold-profile-fe/CLAUDE.md).
  Thư mục gốc frontend là `mold-profile-fe/`. **Không dùng Nuxt** — đây là Vue 3 SPA chạy Vite; "Nuxt UI" chỉ là thư viện component.

- **Task fullstack** (đụng cả 2) → tuân thủ đồng thời cả 2 file, làm rõ ranh giới API giữa backend và frontend (context path backend: `/api/v1/`).

Mỗi file con đã khai phần **"AI Agent — Skills Integration"** quy định skill nào tự áp dụng và quy trình trước khi implement cho phần đó.

## Logging (áp dụng cả 2 phần)

Chi tiết theo phần: **Backend** → [`mold-profile-be/CLAUDE.md`](mold-profile-be/CLAUDE.md) (mục "Logging"). **Frontend** → [`mold-profile-fe/CLAUDE.md`](mold-profile-fe/CLAUDE.md) (mục "Logging").

### Nguyên tắc chung

- Mọi tính năng mới hoặc thay đổi luồng nghiệp vụ quan trọng PHẢI bổ sung log phù hợp.
- Log phải giúp truy vết request, debug lỗi và phân tích hành vi hệ thống.
- **KHÔNG log thông tin nhạy cảm**: password, token, secret key, access/refresh token, private key, hoặc dữ liệu cá nhân không cần thiết.

### Correlation (FE ↔ BE)

- Mỗi request có một `requestId`/`correlationId`.
- Frontend truyền `requestId` xuống backend khi có thể (header).
- Backend giữ nguyên `requestId` xuyên suốt flow để dễ đối chiếu log giữa FE và BE.

> **Trạng thái hiện tại:** đã wire. FE (`mold-profile-fe/src/shared/api/httpClient.ts`) sinh `X-Request-Id` mỗi request + log kèm `[req=...]`. BE (`RequestTracingFilter`) đọc/echo header đó và đổ vào MDC `x-trace-id` (log pattern in sẵn) + log request start/end + duration. Lưu ý: mỗi HTTP request (kể cả retry) mang 1 id riêng.

### Review Checklist (khi review code)

- Có log cho business flow quan trọng chưa?
- Có log khi xảy ra lỗi chưa?
- Log có đủ context để debug không?
- Có log dữ liệu nhạy cảm không? (nếu có → reject)
- Log có quá nhiều gây nhiễu không?

## Code comments (áp dụng cả 2 phần)

### Nguyên tắc

Code phải tự giải thích được khi có thể. **KHÔNG comment mô tả điều hiển nhiên.**

**Ưu tiên comment:** WHY (tại sao làm vậy) · business rule · edge case · technical constraint · workaround cho thư viện/framework.

**Không comment:** mô tả từng dòng code đơn giản · lặp lại đúng nội dung code.

### Ví dụ

```ts
// ❌ thừa
// Increment count by 1
count++

// ✅ giải thích WHY / business rule
// Khuôn chỉ được bàn giao 1 lần — rule xác nhận bởi bộ phận MOLD.
if (alreadyHandedOver) throw new ConflictError()

// ✅ giải thích workaround
// Workaround cho Safari caching: bỏ dòng này gây stale response trên iOS.
headers['Cache-Control'] = 'no-store'
```

### Function / API documentation

Public function, service, util tái dùng nên có doc-comment khi: logic non-trivial · tham số không hiển nhiên · có side effect.

```ts
/**
 * Tạo invoice và đồng bộ sang ERP.
 * Side effects: ghi DB · bắn event sync ERP · sinh audit log.
 */
```

(Java: dùng Javadoc `/** ... */` tương tự cho service/public method.)

### TODO comments

Dùng format có chủ nhân + lý do/điều kiện gỡ:

```ts
// TODO(nguyen.van.a): Gỡ sau khi payment-service v2 rollout.
// FIXME(nguyen.van.a): Race condition khi update đồng thời.
```

Tránh: `// TODO fix later`.

### Review checklist (comment)

- Business rule phức tạp đã được giải thích chưa?
- Quyết định non-obvious có comment chưa?
- Workaround tạm thời có giải thích chưa?
- Public API có doc khi cần chưa?
- Comment còn đúng sau khi sửa code không? (comment lệch = reject)
- Có comment thừa mô tả code hiển nhiên không?

## Agent skills

### Issue tracker

Issues tracked in GitHub Issues (repo `ChoGaoNgon/MoldProfileManagement`, via `gh` CLI). External PRs are NOT a triage surface. See `docs/agents/issue-tracker.md`.

### Triage labels

Canonical five-role vocabulary, default names (`needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`). See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `CONTEXT.md` + `docs/adr/` at repo root. See `docs/agents/domain.md`.
