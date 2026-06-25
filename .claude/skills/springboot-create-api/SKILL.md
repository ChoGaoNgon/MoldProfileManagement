---
name: springboot-create-api
description: Use when the user wants to scaffold a single REST endpoint (Controller, Service, DXO, Mapper wiring) inside an existing springboot-multi-module project, e.g. "create api student", "scaffold POST /admin/student", "tạo API list student", "add CRUD endpoint". Requires the entity Java class to already exist (mybatis-generator output).
---

# springboot-create-api

Scaffold 1 REST endpoint (`POST`/`GET single`/`GET list`/`PUT`/`DELETE`) trong project Spring Boot multi-module hiện tại, tuân thủ Feature CRUD pattern 10 mục đã codify trong project `CLAUDE.md`.

## Khi nào dùng

User yêu cầu: "tạo API POST `<entity>`", "scaffold GET list `<entity>`", "thêm endpoint update `<entity>`", "create CRUD endpoint for `<entity>`".

**KHÔNG dùng khi:**
- Chưa có Entity class (chưa chạy mybatis-generator) → in hint chạy `mvn -pl mybatis-generator mybatis-generator:generate` trước.
- Endpoint cần custom join đa bảng (skill chỉ sinh skeleton dùng `<Entity>Mapper` + `<Entity>Criteria`; user tự tạo `Custom<Entity>Mapper`).
- Endpoint không thuộc `/admin/*` (skill assume admin CRUD; URL khác → user tự sửa).

## Pre-flight (BẮT BUỘC pass cả 3)

1. `pom.xml` ở cwd + tồn tại các module marker: `framework/`, `entity/`, `dto/`, `persistence/`, `business/`, `application/api/`.
2. Đọc `<groupId>` từ root `pom.xml` (nếu nhiều `<groupId>`, ưu tiên `/project/groupId`). Suy ra `<groupPath>` = `<groupId>` thay `.` → `/`.
3. Entity class tồn tại ở **một trong hai** path:
   - `entity/src/main/java/<groupPath>/entity/generator/<Entity>.java` (generated, ưu tiên)
   - `entity/src/main/java/<groupPath>/entity/<Entity>.java` (custom)

Fail → in lý do (đường dẫn dự kiến vs thực tế), dừng, **không scaffold**.

Chạy `scripts/parse-entity.sh --entity <Entity>` để vừa pre-check vừa list ra `(field_name, java_type)` pairs (parse trực tiếp `private <Type> <name>;` từ Entity Java).

## Verb mapping (từ HTTP method + subtype)

Xem `templates/verb-mapping.md`. Tóm tắt:

| Method | Subtype | Verb | Endpoint key (yaml) | Path | Path param | Body |
|---|---|---|---|---|---|---|
| POST | — | `Create` | `create` | `/admin/<entity_kebab>` | — | `@RequestBody` |
| GET | single | `Get` | `get` | `/admin/<entity_kebab>/{id}` | `{id}` | — |
| GET | list | `List` | `list` | `/admin/<entity_kebab>` | — | (query string, bind `<Entity>ListRequest`) |
| PUT | — | `Update` | `update` | `/admin/<entity_kebab>/{id}` | `{id}` | `@RequestBody` |
| DELETE | — | `Delete` | `delete` | `/admin/<entity_kebab>/{id}` | `{id}` | — |

> **Lưu ý plurality**: spec dùng singular path `/admin/<entity>`. Reference `UserController` hiện tại trong repo dùng `/admin/users` (plural). Khi user có preference riêng (`/admin/students` plural) → sửa tay `endpoint.yml` sau khi scaffold.

## Quy trình 6 bước

### B1 — Detect existing files

| Group | Files | Action nếu có |
|---|---|---|
| DTO | `<Verb><Entity>Request.java`, `<Verb><Entity>Dxo.java`, `<Verb><Entity>Response.java` | Hỏi user overwrite y/n. y → ghi đè. n → skip group này. |
| Service iface | `<Entity>Service.java` | Edit thêm method `<verb><Entity>(...)`. |
| Service impl | `<Entity>ServiceImpl.java` | Edit thêm method impl. |
| Controller | `<Entity>Controller.java` | Edit thêm handler method. |
| Integration test | `<Entity>ControllerIntegrationTest.java` (test path) | Edit thêm 2 `@Test` method. |

Idempotency: re-run cùng verb+entity với tất cả file đã tồn tại → in "all files already exist for `<Verb> <Entity>`" + exit 0.

### B2 — Sinh DTO theo field subset

Field subset rules (đọc `REFERENCE.md` cho chi tiết). Audit columns AUTO-exclude khỏi mọi verb: `id`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`, `delFlag`.

| Verb | Request fields | Response fields | Validation default |
|---|---|---|---|
| Create | tất cả − audit | `id` + tất cả − `delFlag` | String → `@NotBlank`, non-String non-primitive → `@NotNull` |
| Get | chỉ `id` | tất cả − `delFlag` | `id` → `@NotNull @Positive` |
| List | (rỗng, extends `PaginatedListRequest`) | wrap `Page<<Entity>Response>` | (kế thừa base) |
| Update | `id` + Create fields | tất cả − `delFlag` | id + create rules |
| Delete | chỉ `id` | empty `{}` | `id` → `@NotNull @Positive` |

LLM dùng `Write` tool + template `templates/dto-*.java.tpl`, thay `{{var}}` bằng tay (KHÔNG dùng sed/script — LLM hiểu context tốt hơn cho field types).

DTO target paths (snake_case folder):
- `dto/src/main/java/<groupPath>/dto/admin/<entity_snake>/request/<Verb><Entity>Request.java`
- `dto/src/main/java/<groupPath>/dto/admin/<entity_snake>/dxo/<Verb><Entity>Dxo.java`
- `dto/src/main/java/<groupPath>/dto/admin/<entity_snake>/response/<Verb><Entity>Response.java`

### B3 — Sinh / Edit service + controller

Service paths:
- Interface: `business/business-interface/src/main/java/<groupPath>/business/service/admin/<Entity>Service.java`
- Impl: `business/business-implementation/src/main/java/<groupPath>/business/service/impl/admin/<Entity>ServiceImpl.java`

Controller path:
- `application/api/src/main/java/<groupPath>/api/controller/admin/<Entity>Controller.java`

Nếu file chưa tồn tại → dùng `templates/*-skeleton.java.tpl` tạo mới (substitute `{{var}}`). Tồn tại → Edit thêm 1 method.

Service impl method body luôn có `// TODO: implement` + skeleton dùng `<Entity>Mapper` generated + `<Entity>Criteria` (ko hardcode SQL). Cho Get: pattern `selectOneByExample` + 404 `ServiceException`. Cho List: `PageHelper.startPage().doSelectPage(...)`. Cho Delete: soft delete (set `del_flag=1`) qua `updateByPrimaryKeySelective`.

### B4 — Append endpoint.yml

Đường dẫn: `application/api/src/main/resources/endpoint.yml`.

Thêm node mới (snake_case key):
```yaml
endpoint:
  admin:
    <entity_snake>:
      <action>: /admin/<entity_kebab><path_suffix>
```

LLM dùng Edit tool, **detect node `endpoint.admin.<entity_snake>` đã tồn tại** trước khi merge — chỉ append action key mới, KHÔNG ghi đè block.

Path suffix:
- `create`/`list` → `""`
- `get`/`update`/`delete` → `"/{id}"` (param đặt theo Entity primary key, không phải literal `id`; vd `User` dùng `{userId}`).

### B5 — Integration test skeleton

Path: `application/api/src/test/java/<groupPath>/api/controller/admin/<Entity>ControllerIntegrationTest.java`.

File chưa có → tạo từ `templates/integration-test-skeleton.java.tpl` với 1 happy-path + 1 validation-400 stub (mark `// TODO`).
File có → Edit thêm 2 `@Test` method cho verb mới (happy path + 1 negative).

Skill **KHÔNG tự chạy test** — skeleton chỉ là TODO, test sẽ fail. User implement sau.

### B6 — Verify compile + final message

```bash
bash <SKILL_DIR>/scripts/verify-feature.sh
```

= `mvn -q -pl application/api -am compile` với JAVA 21. Pass → message:

```
✅ Scaffolded {{HttpMethod}} {{path}}
   Files touched: <list 5-8 file>
   Next:
     1. Điền TODOs trong <Entity>ServiceImpl.<verb><Entity>() (business logic).
     2. Thêm @Test method cho RBAC denial / edge case trong <Entity>ControllerIntegrationTest.
     3. Nếu cần join đa bảng → tạo Custom<Entity>Mapper trong persistence/dao/custom/.
```

Fail compile → in error, dừng, KHÔNG rollback. Gợi ý `git restore .`.

## Idempotency

- Re-run cùng verb+entity: detect file đã có → skip group / hỏi overwrite từng nhóm.
- Verb khác cùng entity: Controller/Service đã tồn tại → Edit thêm method, không tạo file mới.
- Entity khác: tạo nhóm file mới hoàn toàn.

## Red flags

| Triệu chứng | Hành động |
|---|---|
| Pre-flight fail vì Entity không thấy | User chưa generate. Hint: `cd mybatis-generator && mvn mybatis-generator:generate`. |
| `mvn compile` fail "cannot find symbol `<Entity>Mapper`" | Mapper generated cũng phải tồn tại. Re-run generator nếu mới tạo entity. |
| `endpoint.yml` merge fail (YAML invalid) | Edit không cẩn thận indent — re-read + fix block thủ công. |
| Path khác convention `/admin/<entity>` | User cần URL khác (vd `/api/v2/...`) → sửa `endpoint.yml` tay sau scaffold. |

## Files

- `templates/controller-skeleton.java.tpl`
- `templates/service-interface-skeleton.java.tpl`
- `templates/service-impl-skeleton.java.tpl`
- `templates/dto-request-skeleton.java.tpl`
- `templates/dto-dxo-skeleton.java.tpl`
- `templates/dto-response-skeleton.java.tpl`
- `templates/integration-test-skeleton.java.tpl`
- `templates/verb-mapping.md`
- `scripts/parse-entity.sh`
- `scripts/verify-feature.sh`
- `REFERENCE.md` — Feature CRUD 10 mục bản gọn + field subset rules đầy đủ.
