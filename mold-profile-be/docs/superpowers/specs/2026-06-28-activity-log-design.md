# Feature: Activity Log (Nhật ký hoạt động) — Design spec

> **Ngày:** 2026-06-28 · **Trạng thái:** đã brainstorm + chốt, chờ viết plan.
> **Loại:** cross-cutting (hạ tầng ghi nhật ký dùng chung cho mọi business action).
> **Tham chiếu:** CONTEXT §3.6 (màn Nhật ký hoạt động) · §3.1 (Dashboard "Hoạt động gần đây") · §8.4 (model sự kiện); ROADMAP P6 (UI Nhật ký + Dashboard hoãn); convention BE `mold-profile-be/CLAUDE.md`; schema `docs/DATABASE.md`.

## 1. Mục tiêu

Bắt **mọi business action quan trọng** vào một bảng nhật ký dùng chung **ngay từ P1b**, để **không mất lịch sử** trước khi màn Nhật ký hoạt động + Dashboard được build ở P6. Lát này **chỉ GHI** (capture); phần **đọc/hiển thị** (API + UI) làm sau ở P6.

## 2. Phạm vi

**Trong lát này:**
- Bảng `activity_log` (generic) + entity generated + mirror H2 test.
- Event-driven capture: `MoldServiceImpl` publish event khi **tạo / sửa / xóa khuôn** → listener ghi 1 dòng `activity_log`.
- Diff thay đổi (JSON) cho UPDATE; snapshot cho CREATE.
- Integration test: tạo/sửa/xóa khuôn → assert dòng activity đúng (action, code, actor, summary, detail).
- Thiết kế **generic** để P2–P5 (thử khuôn/bàn giao/sự cố/bảo trì/shot) publish thêm cùng cơ chế.

**Ngoài phạm vi (để P6):**
- Read API (`GET /activities`…), màn Nhật ký hoạt động (§3.6), section "Hoạt động gần đây" ở Dashboard (§3.1).
- `dept` badge trong feed (§3.6) — chưa suy ra được ở P1b; thêm sau.
- Backfill lịch sử cũ (không có gì trước P1b để backfill).

## 3. Kiến trúc — event-driven (khớp pattern repo)

CLAUDE.md (BE) đã dùng Spring `ApplicationEvent` để decouple business ↔ cross-cutting. Áp dụng tương tự:

```
MoldServiceImpl.create/update/delete  ──publish──▶  MoldActivityEvent (POJO)
                                                          │
                                   @EventListener (đồng bộ, CÙNG transaction)
                                                          ▼
                                   ActivityLogEventListener ──insert──▶ activity_log (ActivityLogMapper)
```

- **Đồng bộ + cùng transaction** (`@EventListener` thường, KHÔNG `@Async`, KHÔNG `@TransactionalEventListener`): dòng activity được commit **atomic** cùng thay đổi khuôn — thay đổi rollback thì activity cũng rollback (không có log "ma"). Cũng tránh mất `LoginInfo` (ThreadLocal) như async.
- **Event mang sẵn dữ liệu đã dựng** (action, moldId, code, summary, detailJson) → listener chỉ map → insert. `MoldServiceImpl` (đang có `LoginInfo` + `current`/`new`) là nơi dựng summary + diff.
- `actor` + `thời gian` lấy qua **AuditInterceptor** (`created_by` = empCode người thao tác, `created_at` = now) khi insert `activity_log` trong cùng thread/transaction — không cần cột actor riêng.

**Vị trí code:**
- Event POJO `MoldActivityEvent` → `business/business-interface/.../event/`.
- `ActivityLogEventListener` → `business/business-implementation/.../event/` (inject `ActivityLogMapper`).
- `MoldDiff` (util so sánh) → `business/business-implementation/.../util/` (hoặc cạnh service mold).
- Enum `EActivityAction`, `EActivityEntityType` → `framework/enums/`.

## 4. Data model — `activity_log`

Migration mới (Postgres) + mirror H2 (`schema.sql`). Generate entity qua mybatis-generator.

| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | BIGINT identity PK | |
| `action` | VARCHAR(20) NOT NULL | `CREATE`/`UPDATE`/`DELETE` (enum `EActivityAction`) |
| `entity_type` | VARCHAR(30) NOT NULL | `MOLD` (sau: TRIAL/HANDOVER/INCIDENT/MAINT/SHOT…) (enum `EActivityEntityType`) |
| `entity_id` | BIGINT NOT NULL | id thực thể bị tác động |
| `mold_id` | BIGINT NULL | link khuôn (timeline theo khuôn + feed); = `entity_id` khi `entity_type=MOLD` |
| `code` | VARCHAR(100) NULL | snapshot mã khuôn (hiển thị khỏi join; vẫn còn khi khuôn bị xóa mềm) |
| `summary` | VARCHAR(500) NOT NULL | text VN: "Tạo khuôn K_xxx" / "Sửa khuôn K_xxx" / "Xóa khuôn K_xxx" |
| `detail` | TEXT NULL | JSON: CREATE = snapshot field non-null; UPDATE = `{field:{from,to}}`; DELETE = null |
| `created_by` / `created_at` | VARCHAR(50) / TIMESTAMP | **actor / thời điểm** (AuditInterceptor) |
| `updated_by` / `updated_at` | VARCHAR(50) / TIMESTAMP | theo convention (log append-only, không dùng) |
| `del_flag` | SMALLINT DEFAULT 0 | convention |

**Index:** `(created_at)` cho feed mới→cũ; `(mold_id) WHERE del_flag=0` cho timeline theo khuôn; `(entity_type)`. (Test H2 dùng index thường, không partial.)

> `detail` lưu **JSON dạng TEXT** (không dùng JSONB) để mirror H2 dễ + tránh phụ thuộc kiểu JSON của Postgres ở giai đoạn này.

## 5. Capture points (P1b)

| Action | Khi | summary | detail (JSON) |
|---|---|---|---|
| CREATE | sau `createMold` insert thành công | `Tạo khuôn {code}` | snapshot field non-null của khuôn mới |
| UPDATE | sau `updateMold` | `Sửa khuôn {code}` | `MoldDiff.changes(current, new)` → `{field:{from,to}}` các field đổi; nếu không đổi gì → `{}` |
| DELETE | sau `deleteMold` (soft) | `Xóa khuôn {code}` | null |

- `MoldServiceImpl` publish event với `entity_type=MOLD`, `entity_id=mold_id`, `mold_id=mold_id`, `code`, `summary`, `detailJson`.
- `MoldDiff`: so sánh tập field nghiệp vụ (giống tập field form §8.1/§8.2, **trừ** field vòng đời stage/total_shots/shots*/lastProd-Maint). Serialize bằng Jackson `ObjectMapper`.

## 6. Error handling · Logging

- Listener nằm cùng transaction → lỗi ghi activity sẽ làm rollback cả thao tác khuôn. Insert activity đơn giản (1 row) nên rủi ro thấp; nếu sau này muốn "ghi activity lỗi không được chặn nghiệp vụ" thì chuyển sang `@TransactionalEventListener(AFTER_COMMIT)` + `REQUIRES_NEW` (ghi nhận đánh đổi: activity có thể thiếu nếu listener lỗi).
- Vẫn giữ `log.info` business event hiện có (file log) — bổ sung, không thay thế.
- KHÔNG log dữ liệu nhạy cảm vào `detail`.

## 7. Testing

- Integration test (H2, không mock): qua API `POST/PUT/DELETE /molds` (token MOLD_ADMIN) → query `activity_log` (JdbcTemplate) khẳng định:
  - CREATE → 1 dòng action=CREATE, entity_type=MOLD, code đúng, created_by=actor, summary chứa code, detail không rỗng.
  - UPDATE (đổi name) → dòng action=UPDATE, detail JSON chứa `name` với from/to.
  - DELETE → dòng action=DELETE.
- Dọn `activity_log` ở `@AfterEach` (giống pattern test mold dùng prefix/cleanup).

## 8. Sequencing / phụ thuộc

- Capture hook vào `MoldServiceImpl.create/update/delete` — các method này thuộc **#28 (PR #36, chưa merge)**. Vì vậy implement activity_log **sau khi #36 merge vào main**, branch từ main đã có MoldService write.
- Tạo **issue riêng** cho activity_log (cross-cutting, 1 issue = 1 PR; KHÔNG gộp vào #28). Có thể đặt là lát kế của EPIC P1 hoặc nhánh hạ tầng — quyết khi to-issues.

## 9. Out of scope / hoãn (P6)
Read API `/activities` (paginate/filter theo mold/entity/action/khoảng ngày) · màn Nhật ký hoạt động (§3.6) · section Hoạt động gần đây ở Dashboard (§3.1) · per-mold timeline tab · `dept` badge · export.

## 10. Self-review
- **Placeholder:** không — schema/cột/cơ chế/capture-rule cụ thể.
- **Nhất quán:** dùng AuditInterceptor cho actor/time (khớp convention); event-driven khớp CLAUDE.md; generic entity_type/action cho P2–P5.
- **Scope:** gói gọn 1 plan (write-only); read/UI tách P6.
- **Ambiguity:** chốt đồng bộ-cùng-transaction (không async); detail là JSON-TEXT; actor = created_by (không cột riêng).
