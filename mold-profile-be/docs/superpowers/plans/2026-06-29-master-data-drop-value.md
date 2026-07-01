# Master Data bỏ `value` + danh mục read-only — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development để thực thi task-by-task. Steps dùng checkbox (`- [ ]`).

**Goal:** Bỏ cột `master_data.value`; danh mục chỉ chọn (không tạo-mới ở màn dùng); document lưu `categoryId` thay `category` string.

**Architecture:** Amend branch `feat/master-data-doc-category` (PR #47, chưa merge). `id`=khóa, `label`=hiển thị, `category_code`=loại (dev seed). Bỏ `resolveOrCreate`/`MasterDataInserter`. Combobox read-only theo `id`. Spec: `mold-profile-be/docs/superpowers/specs/2026-06-29-master-data-drop-value-design.md` (đọc trước).

**Tech Stack:** Spring Boot 3 / MyBatis (generator + migrations) / PostgreSQL 16 (prod) + H2 PG-mode (test) / Vue 3 SPA + Nuxt UI.

## Global Constraints

- `master_data` final: `id, category_code, label(NOT NULL), sort_order, active, audit, del_flag`. UNIQUE `(category_code, label) WHERE del_flag=0`. **Không** cột `value`, **không** cột `code` (để sau).
- `documents.category_id BIGINT REFERENCES master_data(id)` — giữ nguyên.
- RBAC: **không thêm/bớt route**. `route_permissions` = servletPath (không `/api/v1`). 1 route → 1 permission.
- Document API: `categoryId: Long` nullable. `categoryId != null` mà không phải master_data active `category_code='documentCategory'` → **400**.
- Generator regenerate **an toàn**: chỉ `documents` + `master_data`; xoá XML trước khi gen, restore config sau; verify mỗi mapper đúng **1** `BaseResultMap`; `git diff --stat main` chỉ đụng `Document*`/`MasterData*`.
- TUYỆT ĐỐI KHÔNG sửa/commit: `mold-profile-be/application/api/src/main/resources/application.yml`, `mold-profile-fe/components.d.ts`, `mold-profile-be/docker/codien_mysql/`, `.env*`.
- Commit conventional, tiếng Việt; commit footer chuẩn của session.

---

### Task 1: BE — bỏ `value`, document lưu `categoryId`, bỏ resolveOrCreate (atomic, suite xanh)

Đây là refactor liên kết chặt — làm trọn vẹn trong 1 task để build không đỏ giữa chừng. Đọc spec (bảng Backend) làm nguồn chi tiết file-by-file.

**Files — Migration & entity:**
- Modify: `mold-profile-be/mybatis-schema-migration/.../scripts/20260629120000_master_data_doc_category.sql`
- Regenerate: `entity/.../generator/MasterData.java`, `MasterDataCriteria.java`, `persistence/.../dao/generator/MasterDataMapper.java`, `MasterDataMapper.xml`

**Files — DTO/service/controller:**
- Modify: `dto/.../masterdata/response/MasterDataItem.java`, `.../dxo/CreateMasterDataDxo.java`, `.../dxo/UpdateMasterDataDxo.java`, `.../request/CreateMasterDataRequest.java`, `.../request/UpdateMasterDataRequest.java`
- Modify: `business-interface/.../masterdata/MasterDataService.java`, `business-implementation/.../masterdata/MasterDataServiceImpl.java`
- Delete: `business-implementation/.../masterdata/MasterDataInserter.java`
- Modify document: `dto/.../document/request/CreateDocumentRequest.java`+`dxo/CreateDocumentDxo.java`, `request/UpdateDocumentRequest.java`+`dxo/UpdateDocumentDxo.java`, `business-implementation/.../document/DocumentServiceImpl.java`, `persistence/.../custom/CustomDocumentMapper.xml`, `entity/.../projection/DocumentListRow.java`, `dto/.../document/response/DocumentView.java`, `dto/.../document/response/DocumentDetailResponse.java`
- Test: `application/api/.../masterdata/MasterDataControllerIntegrationTest.java`, các test Document/MoldDocument liên quan category.

**Interfaces — Produces (cho FE Task 2 & test):**
- `GET /document-categories` → `{data:[{id, label}]}` (active, sort_order ASC, id ASC).
- Document list/detail item có `categoryId: Long|null` + `category: String|null` (= label).
- Create/Update document nhận `categoryId: Long|null`.

- [ ] **Step 1 — Migration:** sửa `20260629120000_*.sql`: `CREATE TABLE master_data` bỏ cột `value`, `label VARCHAR(255) NOT NULL`; unique `(category_code, label) WHERE del_flag=0`; backfill seed distinct `documents.category` → `master_data(category_code='documentCategory', label=<text>)`; `UPDATE documents.category_id` join theo `label`; `DROP COLUMN category`. `@UNDO`: khôi phục `documents.category` từ `m.label`. Giữ seed route `/master-data/*` + `/document-categories` y cũ.

- [ ] **Step 2 — Regenerate entity an toàn:** chạy generator (chỉ documents+master_data). Verify: `grep -c "BaseResultMap" MasterDataMapper.xml DocumentMapper.xml` mỗi file = 1; `MasterData.java` không còn `value`.

- [ ] **Step 3 — MasterData DTO/service:** `MasterDataItem` bỏ `value`. Create/Update DXO+Request: `value`→`label` (`@RequiredNotBlank`/`@Size(max=255)` ở create). `MasterDataServiceImpl`: create/update/checkDuplicate theo `label` (trim), 409 trùng `(category_code,label)`. **Xoá** `resolveOrCreate` (interface + impl) và **xoá** `MasterDataInserter.java`.

- [ ] **Step 4 — Document → categoryId:** Create/Update Document Request+Dxo: `category:String` → `categoryId:Long` (bỏ `@Size`; nullable). `DocumentServiceImpl`: 4 chỗ resolve → `setCategoryId(dxo.getCategoryId())`; thêm helper validate `categoryId` (null OK; else phải là master_data active `category_code='documentCategory'`, không thì `ServiceException(BAD_REQUEST)`); `resolveCategoryValue` đọc `label`. `CustomDocumentMapper.xml`: `mc.value`→`mc.label` (3 select), thêm `d.category_id AS categoryId`, ORDER BY `mc.label`. `DocumentListRow` thêm `Long categoryId`; `DocumentView` + `DocumentDetailResponse.Detail` thêm `categoryId` (+ set trong factory & `DocumentServiceImpl.get()`).

- [ ] **Step 5 — Cập nhật test:** `MasterDataControllerIntegrationTest` dùng `label` (bỏ value), 409 theo label, bỏ test resolveOrCreate. Test Document/MoldDocument: tạo/sửa với `categoryId` hợp lệ set đúng; `categoryId=null` → null; `categoryId` rác → 400; list/detail trả `categoryId`+`category`(label). Seed category trong test = INSERT master_data(category_code,label,...).

- [ ] **Step 6 — Build + suite:**
  Run: `mvnw -q -pl application/api -am test` (cwd `mold-profile-be`)
  Expected: BUILD SUCCESS, toàn bộ test xanh.

- [ ] **Step 7 — Commit:**
  `git add -A && git commit -m "refactor(be): master_data bỏ value (label làm khóa hiển thị) + document lưu categoryId + bỏ resolveOrCreate"`

---

### Task 2: FE — combobox read-only theo id + màn Master Data theo label

**Files:**
- Modify: `mold-profile-fe/src/features/master-data/api/masterDataApi.ts`
- Modify: `mold-profile-fe/src/features/documents/ui/CategoryCombobox.vue`
- Modify: `mold-profile-fe/src/features/documents/ui/DocumentFormModal.vue`
- Modify: `mold-profile-fe/src/features/master-data/ui/MasterDataManager.vue`, `model/useMasterData.ts`

**Interfaces — Consumes (từ Task 1):** `GET /document-categories` → `{id,label}[]`; document list/detail có `categoryId`; create/update gửi `categoryId`.

- [ ] **Step 1 — api:** `MasterDataItem` bỏ `value`, `label:string`. `DocumentCategoryOption {id:number,label:string}`. `fetchDocumentCategories` map `{id,label}` (lọc `label` rỗng). `Create/UpdateMasterDataBody`: `value`→`label`.

- [ ] **Step 2 — CategoryCombobox.vue:** `defineProps modelValue: number|null`; emit `number|null`. `UInputMenu :items value-key="id" label-key="label"`, **bỏ** `:create-item` + `@create` + `onCreate`. Giữ `:ui="{content:'z-[60]'}"`, placeholder "Chọn danh mục". `onSelect(id:number)` emit id.

- [ ] **Step 3 — DocumentFormModal.vue:** field category state `categoryId: number|null`; bind v-model vào combobox; submit `categoryId` trong payload create/update; chế độ sửa pre-fill `categoryId` từ detail.

- [ ] **Step 4 — MasterDataManager + useMasterData:** bỏ cột & ô nhập `value`; `label` là field chính (required); create/update gửi `{label, sortOrder, active}`.

- [ ] **Step 5 — Typecheck:**
  Run: `npm run typecheck` (cwd `mold-profile-fe`)
  Expected: 0 lỗi.

- [ ] **Step 6 — Commit:**
  `git add -A && git commit -m "feat(fe): combobox danh mục read-only theo id + màn Master Data theo label (bỏ value)"`

---

### Task 3: Docs + đồng bộ PR

**Files:**
- Modify: `mold-profile-be/docs/DATABASE.md` (master_data: bỏ value, unique theo label; documents.category_id ghi chú).
- Modify: `mold-profile-be/CLAUDE.md` (nếu overview/master_data note nhắc value/resolveOrCreate → cập nhật: danh mục read-only, không auto-create).
- Modify: `docs/ROADMAP.md` (nếu cần phản ánh trạng thái).
- Modify: spec gốc `2026-06-29-master-data-doc-category-design.md` — thêm note "đã thay bằng 2026-06-29-master-data-drop-value-design.md (bỏ value, read-only)".

- [ ] **Step 1:** Rà & cập nhật các `.md` trên cho khớp hiện trạng (chỉ phần liên quan; không sửa tràn lan).
- [ ] **Step 2 — Commit:** `git add -A && git commit -m "docs: master_data bỏ value + danh mục read-only (DATABASE/CLAUDE/ROADMAP)"`
- [ ] **Step 3 — PR #47:** cập nhật mô tả PR phản ánh thiết kế mới (bỏ value, read-only combobox, document lưu categoryId, bỏ resolveOrCreate/Inserter).

---

## Self-Review

- **Spec coverage:** schema (T1.S1-2), MasterData DTO/service (T1.S3), document categoryId + validate (T1.S4), mapper/projection/view (T1.S4), test (T1.S5), FE api/combobox/form/manager (T2), docs (T3). ✅
- **Type consistency:** `categoryId: Long` (BE) ↔ `number|null` (FE); `MasterDataItem` không còn `value` cả 2 phía; `DocumentCategoryOption {id,label}`. ✅
- **Edge:** categoryId rác→400; danh mục inactive/đã xoá → category=null khi hiển thị (mapper join del_flag=0). ✅
