# CLAUDE.md

Hướng dẫn cho AI/agent làm việc trong monorepo **Quản lý Hồ sơ Khuôn (HTMP)**. Đọc trước khi sửa code.

## Onboarding / quy ước cộng tác

> Mục này để **agent/người mới (hoặc khi mất context/memory) tự bootstrap từ repo**, không phụ thuộc bộ nhớ ngoài.

**Ngôn ngữ:** trao đổi và viết artifact hướng tới người dùng (issue, mô tả PR, plan, commit body khi hợp lý) bằng **tiếng Việt**. Code, tên định danh, log kỹ thuật giữ theo convention dự án.

**Issue & roadmap (GitHub `ChoGaoNgon/MoldProfileManagement`):**
- Viết issue **tiếng Việt**, gắn label `ready-for-agent` (xem "Triage labels"); **nest dưới EPIC tương ứng** (vd P1 = #19) bằng sub-issue.
- **Add issue vào project "HTMP Roadmap" (#5)** và set 2 field ngày **Start** + **Target** để hiển thị roadmap. Issue con nằm trong khung ngày của EPIC cha; không để lệch ra ngoài.
- `gh` không có trong PATH — gọi qua `"C:\Program Files\GitHub CLI\gh.exe"` (xem mục "gh CLI"). Ưu tiên `--json ... | ConvertFrom-Json` thay vì `-q`.

**Thứ tự đọc khi cần nắm lại toàn cảnh (recovery):**
1. File này (routing + workflow + cycle branch→PR→merge).
2. [`CONTEXT.md`](CONTEXT.md) — spec nghiệp vụ đầy đủ.
3. [`docs/ROADMAP.md`](docs/ROADMAP.md) — đang ở phase nào, cái gì chặn cái gì.
4. [`mold-profile-be/CLAUDE.md`](mold-profile-be/CLAUDE.md) + [`mold-profile-fe/CLAUDE.md`](mold-profile-fe/CLAUDE.md) — quy ước code.
5. [`mold-profile-be/docs/DATABASE.md`](mold-profile-be/docs/DATABASE.md) — schema thật.
6. `docs/superpowers/specs/` + `plans/` — spec & plan từng feature (plan có dòng trạng thái thực thi).
7. **GitHub**: EPIC + sub-issue, project #5, các PR đang mở; `git log` — trạng thái mới nhất.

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

## Quy trình làm việc (workflow)

Chuỗi chuẩn cho mọi feature/refactor lớn — **KHÔNG nhảy thẳng vào code**:

> **brainstorm → spec (`docs/superpowers/specs/`) → plan (`docs/superpowers/plans/`) → issues (GitHub) → implement**

Mỗi mắt xích có đầu ra cụ thể; commit thường xuyên, làm trên feature branch (KHÔNG commit thẳng `main`). Chi tiết build/test theo `mold-profile-be/CLAUDE.md`.

### Chu kỳ branch → PR → merge mỗi issue/task (BẮT BUỘC)

Để mỗi issue luôn truy vết được PR tương ứng (user kiểm soát issue ↔ PR), áp dụng chu kỳ sau cho **MỌI task/issue mới**:

1. **Bắt đầu task/issue** — lấy code mới nhất trên `main` rồi tạo branch mới **từ `main`**:
   ```bash
   git checkout main && git pull --ff-only origin main
   git checkout -b <type>/<scope>-<issue>      # vd: feat/mold-foundation-26
   ```
2. **Làm task** trên branch đó, commit thường xuyên (conventional commits). KHÔNG commit thẳng `main`.
3. **Trước khi mở PR — rà & cập nhật tài liệu `.md` liên quan (BẮT BUỘC)**. Tự rà 1 lượt xem thay đổi của task ảnh hưởng tài liệu nào và cập nhật cho phản ánh đúng hiện trạng. Chỉ động tới **tài liệu liên quan task đang làm**, KHÔNG sửa tràn lan. Checklist gợi ý:
   - Thêm/đổi bảng/cột DB → `mold-profile-be/docs/DATABASE.md`.
   - Thêm domain/feature/quy ước/hạ tầng mới → `mold-profile-be/CLAUDE.md` hoặc `mold-profile-fe/CLAUDE.md` (gỡ cả note đã lỗi thời).
   - Đóng/mở/đổi tiến độ phase → `docs/ROADMAP.md` (bảng phase + pipeline spec→plan).
   - Đổi cách chạy/deploy/env/compose → `README.md` tương ứng.
   - Plan đã thực thi → cập nhật trạng thái trong file plan nếu cần.
4. **Task done → mở Pull Request** về `main`, và **note PR vào issue/task tương ứng**:
   - PR body gắn `Closes #<issue>` (1 issue ↔ 1 PR).
   - Comment link PR vào issue (hoặc dựa vào liên kết tự động của `Closes`).
5. **Sau khi merge** → quay lại **bước 1** cho task kế tiếp (luôn tạo nhánh mới từ `main` đã cập nhật).

> Nguyên tắc cứng: **1 issue = 1 branch = 1 PR**, PR luôn tham chiếu issue; mỗi task mới luôn bắt đầu từ `main` mới nhất. Không gộp nhiều issue chưa liên quan vào 1 branch.

### Plan → issues (skill `to-issues`)

Khi đã có plan, chẻ thành các issue **vertical slice (tracer bullet)** rồi publish lên GitHub Issues:

- **Vertical, KHÔNG horizontal**: mỗi slice cắt xuyên hết các tầng (schema → API → UI → test) và **tự verify/demo được**, KHÔNG phải 1 lát của 1 tầng (vd "chỉ migration", "chỉ entity").
- **Prefactor trước**: phần dọn dẹp/đổi nền (vd đổi kiểu identity) là slice đầu tiên — "make the change easy, then make the easy change".
- **Quiz trước khi publish**: trình bày danh sách đánh số (Title · Blocked by · user stories) và hỏi user về độ mịn + quan hệ phụ thuộc; lặp tới khi user duyệt.
- **Publish theo thứ tự phụ thuộc** (blocker trước) để điền số issue thật vào "Blocked by"; gắn label `ready-for-agent` (xem "Triage labels"). KHÔNG sửa/đóng issue cha.

### Review trước khi code (BẮT BUỘC khi execute plan)

Plan có thể **under-scope** so với code thật. Trước khi sửa dòng nào:

1. **Rà blast radius**: grep mọi usage của thứ sắp đổi (kiểu, cột DB, method, mapper, generated artifact, test) — không tin danh sách file trong plan là đủ.
2. **Đối chiếu plan ↔ code thật**: đặc biệt code generated (mybatis-generator) + feature CRUD ăn theo (vd `User`/`UserPermission` keyed theo `userId`).
3. **Gặp gap/blocker → DỪNG và báo user** kèm phân tích + lựa chọn, KHÔNG implement nửa vời rồi để build đỏ. (Đúng bài học #9: đổi PK `userId`→`empCode` làm vỡ cả CRUD `User`/`UserPermission` mà plan không liệt kê.)

### gh CLI (máy Windows này)

`gh` KHÔNG có trong PATH (cả Bash lẫn PowerShell). Gọi qua đường dẫn đầy đủ trong PowerShell:

```powershell
$gh = "C:\Program Files\GitHub CLI\gh.exe"
& $gh issue list --state all --json number,title | ConvertFrom-Json | ForEach-Object { "#$($_.number) $($_.title)" }
```

Lưu ý quoting: jq expression của `gh` dễ vỡ trong PowerShell — ưu tiên `--json ...` rồi `ConvertFrom-Json` thay vì `-q`.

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
