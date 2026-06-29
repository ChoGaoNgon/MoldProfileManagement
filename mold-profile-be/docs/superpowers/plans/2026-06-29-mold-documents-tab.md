# Tab Tài liệu theo khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:subagent-driven-development (khuyến nghị) hoặc executing-plans. Steps dùng checkbox.

**Goal:** Tab "Tài liệu" trong chi tiết khuôn — tài liệu gắn theo khuôn, versioning + upload async + Retry, quyền riêng `mold.document.*`. Tái dùng tối đa hạ tầng documents #42.

**Architecture:** Thêm `documents.mold_id` (nullable). Global library (#42) = `mold_id IS NULL`; tab khuôn = `mold_id = {moldId}`. Bộ endpoint song song `/molds/{moldId}/documents/*` (RBAC `mold.document.view/edit`), service verify quyền-sở-hữu (doc thuộc đúng khuôn). FE tham số hóa `features/documents` với `moldId?` để dùng lại cho cả 2 nơi.

**Tech Stack:** Spring Boot 3 / Java 21 / MyBatis (generator + migrations) / PostgreSQL 16 (test H2); FE Vue 3 SPA + TanStack Query.

## Global Constraints
- `route_permissions.path_pattern` = servletPath, KHÔNG prefix `/api/v1`; route mới seed trong **migration production**.
- Migration monotonic: mới nhất `20260628150000` → dùng `20260629000000`.
- Feature CRUD pattern; soft delete `EDeleteFlag`; Column enum; generated mapper không sửa tay (regenerate khi đổi cột); custom mapper cho join.
- Upload async 2 pha: `FileChecksumProcessor` (bean chung) + pha 2 sau commit (`TransactionSynchronization.afterCommit`); KHÔNG mock processor trong test.
- Service mold-scoped: mọi thao tác theo docId verify `document.mold_id == moldId` (404 nếu lệch).
- Test schema.sql: bảng có `DROP TABLE IF EXISTS`; (documents đã có; chỉ ALTER thêm cột → cập nhật CREATE trong schema.sql thêm cột mold_id).
- FE: KHÔNG axios trong component; TanStack Query; KHÔNG `any`; tải blob kèm Bearer; `getApiErrorMessage`; KHÔNG commit `components.d.ts`.
- KHÔNG commit/sửa: `application.yml`, `docker/codien_mysql/`, `.env*`.
- ext whitelist `pdf/doc/docx/xls/xlsx/dwg` (`DocFile`); ≤200MB.

---

## Task 1: Migration mold_id + quyền mold.document.* + scope global #42 + regenerate entity

**Files:**
- Create: `mybatis-schema-migration/.../scripts/20260629000000_mold_documents.sql`
- Modify: test `schema.sql` (thêm cột mold_id + index), `data.sql` (perms + roles/users + routes)
- Modify (#42 global scope): `persistence/.../dao/custom/CustomDocumentMapper.xml` (findListWithCurrentVersion thêm `AND d.mold_id IS NULL`), `business/.../service/impl/document/DocumentServiceImpl.java` (create set mold_id null)
- Regenerate: `Document` + `DocumentMapper.{java,xml}` + `DocumentCriteria` (cột mới mold_id)

- [ ] **Step 1: Migration**
```sql
-- // mold_documents

ALTER TABLE documents ADD COLUMN IF NOT EXISTS mold_id BIGINT REFERENCES molds(mold_id);
CREATE INDEX IF NOT EXISTS documents_mold_idx ON documents (mold_id) WHERE del_flag = 0;

-- Quyền tài liệu theo khuôn (tách khỏi document.* và mold.edit)
INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT c, n, 'Tài liệu', 'system', 'system'
FROM (VALUES
    ('mold.document.view', 'Xem tài liệu khuôn'),
    ('mold.document.edit', 'Quản lý tài liệu khuôn (thêm/sửa/xóa/upload)')
) AS x(c, n)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.permission_code = x.c);

-- Gán cho ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r JOIN permissions p ON p.permission_code IN ('mold.document.view','mold.document.edit')
WHERE r.role_code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id);

-- route_permissions (servletPath, không /api/v1)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/molds/{moldId}/documents',                                   'mold.document.view'),
    ('POST',   '/molds/{moldId}/documents',                                   'mold.document.edit'),
    ('GET',    '/molds/{moldId}/documents/{docId}',                           'mold.document.view'),
    ('PUT',    '/molds/{moldId}/documents/{docId}',                           'mold.document.edit'),
    ('DELETE', '/molds/{moldId}/documents/{docId}',                           'mold.document.edit'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions',                  'mold.document.edit'),
    ('GET',    '/molds/{moldId}/documents/{docId}/versions/{vId}/download',   'mold.document.view'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions/{vId}/reprocess',  'mold.document.edit'),
    ('DELETE', '/molds/{moldId}/documents/{docId}/versions/{vId}',            'mold.document.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern LIKE '/molds/{moldId}/documents%';
DELETE FROM role_permissions WHERE role_id = (SELECT role_id FROM roles WHERE role_code='ADMIN')
  AND permission_id IN (SELECT permission_id FROM permissions WHERE permission_code IN ('mold.document.view','mold.document.edit'));
DELETE FROM permissions WHERE permission_code IN ('mold.document.view','mold.document.edit');
DROP INDEX IF EXISTS documents_mold_idx;
ALTER TABLE documents DROP COLUMN IF EXISTS mold_id;
```

- [ ] **Step 2: Áp local + verify** `cd mold-profile-be/mybatis-schema-migration && mvn migration:up "-Dmigration.env=local" "-Duser.timezone=Asia/Ho_Chi_Minh"` → `migration:status` thấy `20260629000000` applied.

- [ ] **Step 3: Test schema.sql** — sửa khối `CREATE TABLE documents` thêm `mold_id BIGINT,` + sau đó `CREATE INDEX documents_mold_idx ON documents (mold_id);` (giữ DROP IF EXISTS hiện có).

- [ ] **Step 4: Test data.sql** — thêm:
```sql
-- Quyền tài liệu khuôn (ids 12,13 nối tiếp; hiện có 1..11)
INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (12, 'mold.document.view', 'Xem tài liệu khuôn',     'system','system'),
       (13, 'mold.document.edit', 'Quản lý tài liệu khuôn',  'system','system');
-- Roles riêng: MDOC_EDITOR (view+edit), MDOC_VIEWER (chỉ view). users HPMD01/HPMD02.
INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (8, 'MDOC_EDITOR','Mold doc editor','system','system'),
       (9, 'MDOC_VIEWER','Mold doc viewer','system','system');
INSERT INTO role_permissions (role_id, permission_id) VALUES (8,12),(8,13),(9,12);
INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPMD01',301,'MDoc Editor','mde@htmp.vn',1,'system','system'),
       ('HPMD02',302,'MDoc Viewer','mdv@htmp.vn',1,'system','system');
INSERT INTO user_roles (emp_code, role_id) VALUES ('HPMD01',8),('HPMD02',9);
-- route_permissions tài liệu khuôn (servletPath)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET','/molds/{moldId}/documents',12,'system','system'),
    ('POST','/molds/{moldId}/documents',13,'system','system'),
    ('GET','/molds/{moldId}/documents/{docId}',12,'system','system'),
    ('PUT','/molds/{moldId}/documents/{docId}',13,'system','system'),
    ('DELETE','/molds/{moldId}/documents/{docId}',13,'system','system'),
    ('POST','/molds/{moldId}/documents/{docId}/versions',13,'system','system'),
    ('GET','/molds/{moldId}/documents/{docId}/versions/{vId}/download',12,'system','system'),
    ('POST','/molds/{moldId}/documents/{docId}/versions/{vId}/reprocess',13,'system','system'),
    ('DELETE','/molds/{moldId}/documents/{docId}/versions/{vId}',13,'system','system');
```
> KHÔNG cấp mold.document.* cho ADMIN/USER trong test data.sql (tránh vỡ Effective*PermissionsIntegrationTest) — chỉ MDOC_* roles.

- [ ] **Step 5: Regenerate Document entity** — `cd mold-profile-be/mybatis-generator && mvn mybatis-generator:generate "-Duser.timezone=Asia/Ho_Chi_Minh"` (Document/DocumentMapper/DocumentCriteria có thêm `moldId`). Xác nhận `Document` có getter/setter `moldId` + `Column.moldId`.

- [ ] **Step 6: Scope global #42** — `CustomDocumentMapper.xml` `findListWithCurrentVersion`: thêm `AND d.mold_id IS NULL` vào WHERE. `DocumentServiceImpl.create` (global): set `doc.setMoldId(null)` tường minh (rõ ràng). (Các thao tác global khác theo id không cần đổi.)

- [ ] **Step 7: Build** `mvn -f mold-profile-be/pom.xml -q -pl entity,persistence,business/business-implementation -am compile` → SUCCESS.

- [ ] **Step 8: Commit** `git commit -m "feat(be): documents.mold_id + quyền mold.document.* + scope thư viện chung IS NULL"`

---

## Task 2: Service mold-scoped + MoldDocumentController + endpoints

**Files:**
- Modify: `CustomDocumentMapper.{java,xml}` (thêm `findListWithCurrentVersionByMold(@Param("moldId") Long)`)
- Modify: `DocumentService` + `DocumentServiceImpl` (thêm method scope khuôn)
- Create: `application/api/.../api/controller/document/MoldDocumentController.java`; modify `endpoint.yml`

**Interfaces:**
- Produces (DocumentService thêm): `List<DocumentView> listByMold(Long moldId)`; `DocumentView createForMold(Long moldId, CreateDocumentDxo)`; và các thao tác theo docId nhận thêm `moldId` để verify sở hữu: `getScoped(Long moldId, Long docId)`, `updateMetaScoped(...)`, `deleteScoped(Long moldId, Long docId)`, `addVersionScoped(Long moldId, AddVersionDxo)`, `downloadScoped(Long moldId, Long docId, Long vId)` + `downloadNameScoped(...)`, `reprocessScoped(Long moldId, Long docId, Long vId)`, `deleteVersionScoped(Long moldId, Long docId, Long vId)`.

- [ ] **Step 1: CustomDocumentMapper.findListWithCurrentVersionByMold** — copy SQL `findListWithCurrentVersion` nhưng `WHERE d.mold_id = #{moldId} AND d.del_flag = 0` (thay `d.mold_id IS NULL`). Cùng resultMap (`DocumentListRow`).

- [ ] **Step 2: DocumentServiceImpl scope khuôn**
```java
// helper: lấy document active thuộc đúng khuôn, 404 nếu không
private Document findActiveOrThrowScoped(Long moldId, Long docId) {
    DocumentCriteria c = new DocumentCriteria();
    c.createCriteria().andIdEqualTo(docId).andMoldIdEqualTo(moldId)
        .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    Document d = documentMapper.selectOneByExample(c);
    if (d == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Document not found in mold: " + docId);
    return d;
}

public List<DocumentView> listByMold(Long moldId) {
    ensureMoldExists(moldId);   // reuse 404 check (tự query molds như CAD/products)
    return customDocumentMapper.findListWithCurrentVersionByMold(moldId).stream()
        .map(r -> DocumentView.of(r)).collect(Collectors.toList());
}

@Transactional
public DocumentView createForMold(Long moldId, CreateDocumentDxo dxo) {
    ensureMoldExists(moldId);
    Document doc = new Document();
    doc.setName(dxo.getName()); doc.setCategory(dxo.getCategory());
    doc.setMoldId(moldId);                              // gắn khuôn
    doc.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
    documentMapper.insertSelective(doc);
    Long fileId = storeFile(doc.getId(), dxo.getFile());
    createVersion(doc.getId(), fileId, 1, null);
    triggerProcessingAfterCommit(fileId);
    return DocumentView.of(customDocumentMapper.findOneWithCurrentVersion(doc.getId()));
}
// Các *Scoped khác: gọi findActiveOrThrowScoped(moldId, docId) trước rồi dùng lại logic hiện có
// (addVersion/get/updateMeta/delete/download/reprocess/deleteVersion) — verify version thuộc docId như #42.
```
> `ensureMoldExists(moldId)`: tự query `molds` (del_flag=0), 404 nếu không (như CAD/products). storeFile lưu `documents/{docId}/{uuid}.ext` (đã có ở #42).

- [ ] **Step 3: MoldDocumentController** — 9 handler dưới `${endpoint.mold_document.*}`, `@PreAuthorize("hasAuthority('mold.document.view'|'mold.document.edit')")` đúng bảng API trong spec; multipart cho create/addVersion (202); download Content-Disposition UTF-8 dùng originalName (downloadNameScoped). `endpoint.yml` thêm nhóm:
```yaml
  mold_document:
    list:               /molds/{moldId}/documents
    create:             /molds/{moldId}/documents
    detail:             /molds/{moldId}/documents/{docId}
    update:             /molds/{moldId}/documents/{docId}
    delete:             /molds/{moldId}/documents/{docId}
    version_add:        /molds/{moldId}/documents/{docId}/versions
    version_download:   /molds/{moldId}/documents/{docId}/versions/{vId}/download
    version_reprocess:  /molds/{moldId}/documents/{docId}/versions/{vId}/reprocess
    version_delete:     /molds/{moldId}/documents/{docId}/versions/{vId}
```
Validate name ≤255, category ≤100 → 400 (như #42 create).

- [ ] **Step 4: Build** `mvn -f mold-profile-be/pom.xml -q -pl application/api -am compile -DskipTests` → SUCCESS.

- [ ] **Step 5: Commit** `git commit -m "feat(be): mold-scoped document service + MoldDocumentController + endpoints"`

---

## Task 3: Integration test tài liệu khuôn

**Files:** Create `application/api/src/test/.../api/controller/document/MoldDocumentControllerIntegrationTest.java`

- [ ] **Step 1: Test** (`@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")`, KHÔNG `@Transactional`, `@AfterEach` dọn theo prefix). Users: **HPMD01** (MDOC_EDITOR view+edit), **HPMD02** (MDOC_VIEWER chỉ view). Khuôn dùng mold_id=1 (seed sẵn). Helper `waitReady(moldId, docId, token)` poll `GET /molds/{moldId}/documents/{docId}` versions[0].status.

Ca kiểm:
- HPMD01 tạo (multipart name/category/file `.pdf`) → 202 + version STORED → poll READY + checksum.
- `GET /molds/1/documents` → có tài liệu (versionCount=1).
- upload version 2 → hiện hành v2; download v1 bytes khớp + Content-Disposition UTF-8; reprocess v2 → READY; xóa v2 → hiện hành lùi v1; sửa metadata; xóa tài liệu → list rỗng.
- ext `.txt` → 400.
- **RBAC**: HPMD02 (chỉ view) POST/DELETE → 403; GET → 200.
- **Scope isolation**: tạo doc cho mold 1, GET `/molds/2/documents/{docId}` → 404 (mold 2 cũng cần seed 1 khuôn id=2 trong data.sql nếu chưa có — kiểm tra; nếu chỉ có mold 1 thì test truy cập docId của mold1 qua moldId khác = 9999 → 404).
- **Global tách biệt**: tạo doc khuôn (mold_id=1) rồi `GET /documents` (thư viện chung, token có document.view = HPD01 từ #42) KHÔNG chứa doc khuôn đó.

- [ ] **Step 2: Run** targeted `-Dtest=MoldDocumentControllerIntegrationTest` PASS; rồi FULL suite `mvn -f mold-profile-be/pom.xml -q -pl application/api -am test` (Tests run, 0 fail). Nếu fail → DỪNG, báo rõ (đừng đoán pre-existing).

- [ ] **Step 3: Commit** `git commit -m "test(be): mold documents CRUD + version + RBAC mold.document.* + scope isolation"`

---

## Task 4: FE tham số hóa documents + DocsTab trong chi tiết khuôn

**Files:**
- Modify: `features/documents/api/documentApi.ts` (mỗi hàm nhận `moldId?`), `model/useDocuments.ts` (`useDocuments(moldId?)`), `model/useDocumentUpload.ts` (methods nhận `moldId?`), `ui/DocumentList.vue`/`DocumentRow.vue`/`DocumentFormModal.vue`/`VersionUploadModal.vue` (prop `moldId?` truyền xuống), `pages/DocumentsPage.vue` (gọi không moldId — global, không đổi hành vi)
- Create: `features/mold-detail/ui/DocsTab.vue`
- Modify: `pages/MoldDetailPage.vue` (render DocsTab ở tab `docs`)

- [ ] **Step 1: documentApi tham số hóa** — helper `base(moldId?) = moldId != null ? \`/molds/${moldId}/documents\` : '/documents'`. Mọi hàm (listDocuments/getDocument/createDocument/addVersion/updateDocument/deleteDocument/deleteVersion/reprocessVersion/downloadVersion) nhận `moldId?` cuối tham số và dùng `base(moldId)`. Giữ shape raw cho create/addVersion (BE per-mold cũng trả raw View — controller mirror #42).

- [ ] **Step 2: useDocuments(moldId?)** — query key `['documents', moldId ?? 'global']`, queryFn `() => listDocuments(moldId)`. `useDocumentUpload`: `create/start/poll/retry` nhận `moldId?` và truyền vào api + dùng key tương ứng để invalidate.

- [ ] **Step 3: Components nhận `moldId?`** — `DocumentList`/`DocumentRow`/`DocumentFormModal`/`VersionUploadModal` thêm prop `moldId?: number`, truyền xuống api/composable. Quyền: trong tab khuôn dùng `hasPermission('mold.document.edit'/'view')`; ở global dùng `document.*`. → Để gọn: component nhận prop `editPerm`/`viewPerm` (string) HOẶC `moldId` quyết định bộ quyền. Đơn giản: nếu `moldId` set → kiểm `mold.document.*`, ngược lại `document.*`.

- [ ] **Step 4: DocsTab.vue** (mold-detail) — render thanh tìm kiếm + nút Thêm + `DocumentList :mold-id="moldId"`; dùng `useDocuments(moldId)`. Tương tự DocumentsPage nhưng scope khuôn.

- [ ] **Step 5: MoldDetailPage** — `<DocsTab v-if="activeTab === 'docs'" :mold-id="mold.moldId" />`.

- [ ] **Step 6: Verify** `cd mold-profile-fe && npm run typecheck` → 0 lỗi. Kiểm global DocumentsPage vẫn hoạt động (gọi không moldId).

- [ ] **Step 7: Commit** `git commit -m "feat(fe): tham số hóa documents theo moldId + tab Tài liệu trong chi tiết khuôn"`

---

## Verify toàn cục
- [ ] BE full suite `application/api` xanh; FE `npm run typecheck && npm run build` 0 lỗi.
- [ ] Docs trước PR: DATABASE.md (cột mold_id + quyền mold.document.* + migration history), ROADMAP.md (P6 documents: tab theo khuôn xong), CLAUDE.md (overview).

## Self-review (đối chiếu spec)
- mold_id nullable + global IS NULL → Task 1. ✓
- quyền mold.document.view/edit → Task 1 (seed) + Task 2 (@PreAuthorize) + Task 3 (RBAC test). ✓
- endpoint scope + verify sở hữu → Task 2 (findActiveOrThrowScoped) + Task 3 (scope isolation test). ✓
- FE tham số hóa moldId? + DocsTab → Task 4. ✓
- async/version/reprocess tái dùng #42 → Task 2 (FileChecksumProcessor + afterCommit + versioning). ✓

## Lưu ý thực thi (gotchas)
- **Đổi cột documents → PHẢI regenerate** Document entity/mapper (Task 1 Step 5) trước khi service dùng `setMoldId`/`Column.moldId`.
- **Scope global #42** (Task 1 Step 6) — quên thì tài liệu khuôn lọt vào thư viện chung.
- **Verify sở hữu** mọi thao tác scoped (chống truy cập chéo khuôn) — bảo mật, có test.
- Migration `20260629000000` monotonic; áp local rồi mới generate.
- Test KHÔNG cấp mold.document.* cho ADMIN/USER (chỉ MDOC_* roles).

## Execution Handoff
Subagent-Driven (khuyến nghị).
