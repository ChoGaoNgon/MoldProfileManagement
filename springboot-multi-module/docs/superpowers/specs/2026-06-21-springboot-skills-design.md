# Spring Boot Multi-Module Skills — Design Spec

**Date:** 2026-06-21
**Status:** Approved (brainstorm), awaiting implementation-plan
**Topic:** Đóng gói pattern tạo project + tạo API của repo `springboot-multi-module` thành 2 Claude Code skill tái sử dụng.

---

## 1. Mục tiêu

Cho phép user chỉ cần gõ "tạo dự án Spring Boot base" hoặc "tạo API ..." là Claude tự scaffold đúng cấu trúc multi-module của repo này, theo Feature CRUD pattern đã codify trong `CLAUDE.md`.

**Out of scope (phase này):**
- Skill cho RBAC v2 dynamic route permissions (main branch).
- Skill auto-write migration SQL hoặc run mybatis-generator.
- Skill thêm row `route_permissions` vào DB.
- Plugin packaging để share team.

---

## 2. Source of truth

- **`springboot-create-project`** clone từ:
  - Repo: `git@github.com:ChoGaoNgon/springboot-multi-module.git`
  - Tag: `v1_base_security_basic` (cho cả 2 variant auth=y / auth=n; no-auth strip post-clone).
- **`springboot-create-api`** không clone gì — chỉ scaffold trong project hiện tại bằng template + verb mapping. Pattern reference = `CLAUDE.md` section "Feature CRUD pattern" của repo gốc (đã tóm tắt vào `REFERENCE.md` của skill).

---

## 3. Kiến trúc tổng

2 skill độc lập, user-global:

| Skill | Trigger ngữ nghĩa | Output |
|---|---|---|
| `springboot-create-project` | "create spring boot project", "tạo dự án base", "init project spring boot" | Thư mục project mới, compile pass |
| `springboot-create-api` | "tạo api ...", "scaffold endpoint ...", "create CRUD ..." | 5-8 file trong project hiện tại |

**File layout:**

```
~/.agents/skills/
├── springboot-create-project/
│   ├── SKILL.md
│   ├── REFERENCE.md                   # rename map + danh sách file strip
│   └── scripts/
│       ├── clone-rename.sh
│       ├── strip-security.sh
│       └── verify-build.sh
└── springboot-create-api/
    ├── SKILL.md
    ├── REFERENCE.md                   # Feature CRUD 10 mục + verb mapping
    ├── templates/
    │   ├── controller-skeleton.java.tpl
    │   ├── service-interface-skeleton.java.tpl
    │   ├── service-impl-skeleton.java.tpl
    │   ├── dto-request-skeleton.java.tpl
    │   ├── dto-dxo-skeleton.java.tpl
    │   ├── dto-response-skeleton.java.tpl
    │   ├── integration-test-skeleton.java.tpl
    │   └── verb-mapping.md
    └── scripts/
        ├── parse-entity.sh            # sanity check + extract column list
        └── verify-feature.sh
```

Symlink:
- `~/.claude/skills/springboot-create-project` → `../../.agents/skills/springboot-create-project`
- `~/.claude/skills/springboot-create-api` → `../../.agents/skills/springboot-create-api`

**Implementation strategy:** Hybrid. Bash scripts cho phần deterministic (clone, sed rename, strip security, verify build). SKILL.md instruct LLM cho phần contextual (parse entity, sinh DTO theo field subset, detect existing Controller/Service để add-method vs create-file).

---

## 4. Skill 1 — `springboot-create-project`

### 4.1 Frontmatter

```yaml
---
name: springboot-create-project
description: Scaffold a new Spring Boot 3 multi-module project from the springboot-multi-module template (tag v1_base_security_basic). Use when the user wants to create/init a new Spring Boot base project, optionally with or without security/auth.
---
```

### 4.2 Input

| Input | Default | Notes |
|---|---|---|
| `groupId` | `com.example` | Validate `^[a-z][a-z0-9.]*$` |
| `projectName` | — (required) | Validate `^[a-z][a-z0-9-]*$`; là artifactId root + tên thư mục đích + base tên main class |
| `destDir` | `./<projectName>` | |
| `auth` | `y` | y/n |
| `dbName` | `<projectName>_dev` | |
| `dbPort` | `5432` | |
| `dbUser` | `app` | |

Java fixed 21. Không init git tự động (user review diff trước khi commit).

### 4.3 Phase B — Clone + rename (`scripts/clone-rename.sh`)

1. `git clone --depth=1 --branch v1_base_security_basic git@...` (fallback HTTPS).
2. `rm -rf .git docs/superpowers` trong destDir.
3. sed `-i ''` (BSD/macOS compat) trên tất cả `*.java *.yml *.xml *.md Dockerfile *.sh .env.example`:
   - `jp\.co\.htkk\b` → `<groupId>` (dot form, word boundary để không thay nhầm substring)
   - `jp/co/htkk` → `<groupId>` (slash form, cho package path trong import paths file Java)
   - `point-management-sys` → `<projectName>` (kebab/artifact form)
   - `PointManagementSys` → `<ProjectNamePascal>` (vd `Myapp` từ `myapp`)
4. `mv src/main/java/jp/co/htkk` → `src/main/java/<groupPath>` (không phải `git mv` vì `.git` đã xoá ở bước 2) trên mọi module có nguồn Java:
   - `framework/`, `security/core/`, `security/google/`, `entity/`, `dto/`, `persistence/`, `business/business-interface/`, `business/business-implementation/`, `application/api/`, `application/batch/`, `mybatis-generator/`, `mybatis-schema-migration/`
   - Tương tự `src/test/java`.
5. Áp DB defaults: sed `pointmanagementsys_dev` → `<dbName>`, port mapping, user trong:
   - `.env.example`
   - `docker/postgres/docker-compose.dev.yaml`
   - `docker/api/docker-compose.dev.yaml`
   - `application/api/src/main/resources/application.yml`

### 4.4 Phase C — Strip security (`scripts/strip-security.sh`, chỉ chạy khi `auth=n`)

Danh sách chính xác sẽ được enum trong implementation plan từ snapshot `git show v1_base_security_basic`. Categories:

- **Maven:**
  - Edit root `pom.xml`: xoá `<module>security</module>`.
  - Edit `application/api/pom.xml`: xoá block dependency `<artifactId>security-core</artifactId>` (và `security-google` nếu có ở tag).
- **Module:** `rm -rf security/`.
- **Code application/api:** xoá file import `<groupId>.security.*`. Danh sách dự kiến (cần verify tại tag):
  - `SecurityUserServiceImpl.java`
  - `WebSecurityAdapter.java` (nếu có)
  - Possibly: bất cứ adapter / config nào reference jwt/permission/login.
- **Config:**
  - `application.yml`: xoá block `app.security.*`.
  - `endpoint.yml`: xoá entry `endpoint.auth.*` nếu có.
- **Auditing:**
  - `AuditInterceptor.java`: thay `LoginInfo.fromContext().getUid()` → `0L` + `// TODO: replace audit user when adding auth back`.
- **Exception handling:**
  - `ExceptionControllerAdvice.java`: xoá handler `AccessDeniedException` / `AuthenticationException`.

Script fail rõ ràng nếu file dự kiến strip không tồn tại tại tag (signal cần update script).

### 4.5 Phase D — Verify build (`scripts/verify-build.sh`)

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn -q -pl '!mybatis-generator,!mybatis-schema-migration' clean compile
```

Pass → tiếp Phase E. Fail → in compile error, dừng. Không tự rollback.

### 4.6 Phase E — Final message

```
✅ Project '<projectName>' scaffolded at <destDir>
   - groupId: <groupId>
   - auth: <yes|no>
   - DB: <dbName>@localhost:<dbPort>

Next steps:
  cd <destDir>
  docker compose -f docker/postgres/docker-compose.dev.yaml up -d
  JWT_SECRET=dev-secret-please-change-... docker compose -f docker/api/docker-compose.dev.yaml up --build -d
  # (bỏ JWT_SECRET nếu auth=no)
  curl http://localhost:9000/api/v1/actuator/health
```

---

## 5. Skill 2 — `springboot-create-api`

### 5.1 Frontmatter

```yaml
---
name: springboot-create-api
description: Scaffold a single REST endpoint (Controller→Service→DXO→Mapper wiring) following this project's Feature CRUD pattern. Use inside an existing springboot-multi-module project when the user wants to add an API/endpoint (POST/GET/PUT/DELETE) for an entity whose Entity class has already been generated.
---
```

### 5.2 Pre-conditions

1. cwd có `pom.xml` root + module markers: `framework/ entity/ dto/ persistence/ business/ application/api`.
2. Entity Java class tồn tại ở `entity/src/main/java/<basePackagePath>/entity/generator/<Entity>.java` hoặc `entity/.../entity/<Entity>.java`.
3. Fail → in lỗi rõ ràng, dừng, không scaffold.

### 5.3 Input

| Input | Format |
|---|---|
| HTTP method | `POST` / `GET` / `PUT` / `DELETE` |
| API name | lowercase singular, vd `student`, `order_item` |
| (nếu GET) | `single` hoặc `list` |

### 5.4 Verb mapping

| Method | Subtype | Verb prefix | Endpoint path | Path param | Body |
|---|---|---|---|---|---|
| POST | — | `Create` | `/admin/<entity>` | — | `@RequestBody` |
| GET | single | `Get` | `/admin/<entity>/{id}` | `{id}` | — |
| GET | list | `List` | `/admin/<entity>/list` | — | — (query string bind từ `<Entity>ListRequest`) |
| PUT | — | `Update` | `/admin/<entity>/{id}` | `{id}` | `@RequestBody` |
| DELETE | — | `Delete` | `/admin/<entity>/{id}` | `{id}` | — |

Convention naming: class = `<Verb><Entity>Request/Dxo/Response`; service method = `<verb><Entity>`.

### 5.5 Field subset rules

Đọc Entity Java, lấy danh sách `(name, type)`. Audit columns auto-exclude: `id, createdAt, createdBy, updatedAt, updatedBy, delFlag`.

| Verb | Request fields | Response fields |
|---|---|---|
| Create | tất cả − audit | `id` + tất cả − `delFlag` |
| Get | chỉ `id` | tất cả − `delFlag` |
| List | (rỗng, extends `PaginatedListRequest`) | wrap `Page<<Entity>Response>` |
| Update | `id` + Create fields | tất cả − `delFlag` |
| Delete | chỉ `id` | empty `{}` |

Validation default:
- `String` (Create/Update) → `@NotBlank`.
- Non-primitive non-String (Create/Update) → `@NotNull`.
- `id` luôn `@NotNull @Positive`.
- List/Get/Delete: không annotation ngoài id.

### 5.6 Process

1. **Detect existing files** trên 3 nhóm:
   - DTO Request/Dxo/Response: nếu tồn tại → hỏi user overwrite y/n.
   - `<Entity>Controller`, `<Entity>Service`, `<Entity>ServiceImpl`: không tồn tại → tạo mới từ skeleton template; tồn tại → Edit thêm 1 method.
2. **Sinh file** (LLM dùng Write + template substitution `{{var}}`):
   - `dto/.../admin/<entity_snake>/request/<Verb><Entity>Request.java`
   - `dto/.../admin/<entity_snake>/dxo/<Verb><Entity>Dxo.java`
   - `dto/.../admin/<entity_snake>/response/<Verb><Entity>Response.java`
   - `business/business-interface/.../service/admin/<Entity>Service.java` (tạo hoặc add method)
   - `business/business-implementation/.../service/impl/admin/<Entity>ServiceImpl.java` (tạo hoặc add method, body có `// TODO: implement` + skeleton dùng `<Entity>Mapper` + `<Entity>Criteria`)
   - `application/api/.../api/controller/admin/<Entity>Controller.java` (tạo hoặc add handler)
3. **Append `endpoint.yml`**: thêm `endpoint.admin.<entity_snake>.<action>: /admin/<entity_kebab><path_suffix>`. LLM Edit-merge an toàn (detect node `endpoint.admin.<entity>` đã tồn tại để merge đúng chỗ).
4. **Integration test skeleton** — append vào `application/api/src/test/java/<groupPath>/api/controller/admin/<Entity>ControllerIntegrationTest.java`:
   - File chưa tồn tại → tạo từ template với 1 happy-path + 1 validation-400 stub (`// TODO`).
   - File tồn tại → Edit thêm 2 `@Test` method cho verb mới.
5. **Verify** (`scripts/verify-feature.sh`):
   ```bash
   JAVA_HOME=... mvn -q -pl application/api -am compile
   ```
   Pass → success message. Fail → in error, dừng, không rollback.
6. **Final message**:
   ```
   ✅ Scaffolded {{HttpMethod}} {{path}}
      Files touched: <list>
      Next:
        1. Điền TODOs trong service impl (DB access + business logic).
        2. Thêm @Test method vào IntegrationTest cho RBAC/edge cases.
        3. Nếu cần custom join → tạo Custom{{Entity}}Mapper trong persistence/dao/custom/.
   ```

### 5.7 Template substitution variables

| Var | Source |
|---|---|
| `{{groupId}}` | đọc từ root `pom.xml` |
| `{{groupPath}}` | `{{groupId}}` thay `.` → `/` |
| `{{Entity}}` | PascalCase của api name |
| `{{entity_snake}}` | snake_case của api name (vd `order_item`) |
| `{{entity_kebab}}` | kebab-case (vd `order-item`) |
| `{{entity_camel}}` | camelCase (cho biến) |
| `{{Verb}}` | từ bảng verb mapping |
| `{{action}}` | camelCase: `create` / `get` / `list` / `update` / `delete` |
| `{{HttpMethod}}` | `Post`/`Get`/`Put`/`Delete` (cho annotation `@PostMapping`) |
| `{{fields_with_validation}}` | sinh từ field subset |
| `{{toDxo_assignments}}` | sinh từ field subset |
| `{{path_suffix}}` | `""` (Create/List) hoặc `"/{id}"` (Get/Update/Delete) hoặc `"/list"` (List) |

### 5.8 Idempotency

- Re-run với cùng verb+entity → skill detect đủ file đã sinh, in "all 5 files already exist for this endpoint", exit 0.
- Re-run với verb khác cùng entity → add method vào Controller/Service đã có.
- Re-run với entity khác → tạo nhóm file mới hoàn toàn.

### 5.9 Không thuộc scope skill (user làm tay)

- Permission code / row `route_permissions` (RBAC v2).
- Custom join logic (`Custom<Entity>Mapper`).
- Migration SQL.
- Generate entity (user chạy `mvn -pl mybatis-generator mybatis-generator:generate` trước).

---

## 6. Error handling, idempotency, verification (cả 2 skill)

### 6.1 Pre-flight checks

| Skill | Check | Fail behavior |
|---|---|---|
| create-project | `git ls-remote --tags ...v1_base_security_basic` resolve | Dừng, in lỗi |
| create-project | `destDir` không tồn tại HOẶC tồn tại + rỗng | Nếu non-empty: hỏi user confirm; KHÔNG tự xoá |
| create-project | JDK 21 ở `$JAVA_HOME` hoặc default | Cảnh báo, vẫn cho phép tiếp |
| create-api | cwd có pom.xml root + module markers | Dừng, in "Not a springboot-multi-module project" |
| create-api | Entity class tồn tại | Dừng, in hint chạy mybatis-generator |

### 6.2 Atomicity & rollback

- Cả 2 skill KHÔNG init/commit git tự động.
- Fail giữa chừng → trạng thái nửa-vời. KHÔNG rollback. In danh sách file đã tạo + gợi ý `git restore .` hoặc `rm -rf <destDir>`.

### 6.3 Idempotency

- create-project: refuse nếu destDir đã có project (pre-check).
- create-api: cấm overwrite Request/Dxo/Response mà không hỏi; cho phép re-run cùng entity với verb khác (add method).

### 6.4 Verify

- create-project: `mvn compile` (no test, no DB).
- create-api: `mvn compile -pl application/api -am` (no test).
- Test integration skill KHÔNG tự chạy (skeleton có TODO sẽ fail).

### 6.5 Logging

In mỗi step lên stdout (`[1/8] Cloning...`, `[2/8] Renaming groupId...`). Không ghi log file.

---

## 7. Testing the skills + delivery checklist

### 7.1 Manual smoke tests

**create-project:**
1. `mkdir /tmp/smoke && cd /tmp/smoke && claude` → invoke skill.
2. Input: `groupId=com.acme`, `projectName=demo`, `auth=y`, defaults.
3. `cd demo && JAVA_HOME=... mvn -pl '!mybatis-generator,!mybatis-schema-migration' compile` → exit 0.
4. `grep -r 'jp.co.htkk\|point-management-sys' . | grep -v .git` → empty.
5. `docker compose ...` + `curl localhost:9000/api/v1/actuator/health` → `{"status":"UP"}`.
6. Lặp với `auth=n` → verify build pass + `grep -r '<groupId>\.security' . | grep -v test` → empty.

**create-api:**
1. cd vào project full-auth từ smoke #1.
2. Viết + apply migration tay; chạy `mvn -pl mybatis-generator mybatis-generator:generate` → có entity `Student`.
3. Invoke skill: `POST student` → verify 5 file sinh ra + `mvn compile -pl application/api -am` pass.
4. Invoke `GET student single` → verify `StudentController` đã có method `getStudent` thêm vào (không tạo file Controller mới).
5. Invoke `GET student list` → verify `StudentListRequest extends PaginatedListRequest`.
6. Re-run `POST student` → exit 0 với message "files already exist".

Tests này KHÔNG tự động — document trong `REFERENCE.md` của mỗi skill như "Verifying changes to this skill".

### 7.2 Delivery checklist

1. `~/.agents/skills/springboot-create-project/`:
   - [ ] `SKILL.md`
   - [ ] `REFERENCE.md` (rename map + strip list chính xác từ tag snapshot)
   - [ ] `scripts/clone-rename.sh` (+x)
   - [ ] `scripts/strip-security.sh` (+x)
   - [ ] `scripts/verify-build.sh` (+x)
2. `~/.agents/skills/springboot-create-api/`:
   - [ ] `SKILL.md`
   - [ ] `REFERENCE.md` (Feature CRUD 10 mục + bảng verb mapping)
   - [ ] `templates/` (7 file `.tpl` + `verb-mapping.md`)
   - [ ] `scripts/parse-entity.sh` (+x)
   - [ ] `scripts/verify-feature.sh` (+x)
3. Symlinks vào `~/.claude/skills/`.
4. 6 smoke test case ở trên pass.

### 7.3 Ngôn ngữ

- `SKILL.md` body: Vietnamese cho instruction.
- Frontmatter `description`: English (matching engine của Claude Code làm việc tốt hơn với English keywords).
- Code block / tên file / template var: English.

---

## 8. Phụ thuộc & rủi ro

| Rủi ro | Mitigation |
|---|---|
| sed rename trên macOS (BSD) khác Linux (GNU) | Script dùng `sed -i ''` syntax BSD; test trên macOS (môi trường chính của user). |
| Tag `v1_base_security_basic` thay đổi → strip list lệch | Script strip check tồn tại từng file trước khi xoá; fail loud nếu lệch. |
| User chưa generate entity → create-api fail | Pre-flight check + message hint chính xác. |
| Entity field type ngoài dự kiến (vd JSONB, array) | Sinh field bằng type Java exact từ entity; user tự thêm validation đặc biệt. |
| Vietnamese SKILL.md ảnh hưởng matching | Mitigated bằng English `description` trong frontmatter. |
| Repo public-ity / SSH creds khi clone | Skill thử SSH trước, fallback HTTPS; user xác nhận credentials. |
| Convention URL `/list` cho GET list có thể lệch so với endpoint hiện có trong template (vd `UserController.list`) | Implementation plan check `endpoint.yml` của tag `v1_base_security_basic` để pin chính xác convention; nếu lệch, cập nhật bảng verb mapping trong `templates/verb-mapping.md`. |

---

## 9. Phụ lục — Future skills (không trong scope phase này)

- `springboot-add-table`: scaffold migration + mybatis-generator wrapper.
- `springboot-add-permission`: thêm row `route_permissions` (RBAC v2).
- `springboot-create-project` variant cho main branch (RBAC v2 + Google OAuth).
- Plugin packaging (`.claude-plugin/plugin.json`) để share team qua marketplace.
