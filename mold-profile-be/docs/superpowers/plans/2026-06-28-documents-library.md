# Thư viện Tài liệu (Documents) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans để thực thi từng task. Steps dùng checkbox `- [ ]`.

**Goal:** Màn "Thư viện tài liệu chung" (route `documents`) với versioning đầy đủ + upload async 2 pha (≤200MB) + Retry, tái dùng hạ tầng file của #30.

**Architecture:** 2 bảng mới `documents` + `document_versions` (trỏ `files` của #30). Upload 2 pha (pha 1 đồng bộ lưu file + tạo version STORED; pha 2 `@Async` checksum → READY/FAILED, kích hoạt sau commit). Processor checksum của #30 được **khái quát hóa** thành bean dùng chung cho cả CAD lẫn Documents. RBAC `document.view/upload/create` + quyền mới `document.delete`.

**Tech Stack:** Spring Boot 3 / Java 21 / MyBatis (generator + migrations) / PostgreSQL 16 (test H2 MODE=PostgreSQL); FE Vue 3 SPA + Vite + TS + Nuxt UI + TanStack Query (Feature-Sliced).

## Global Constraints

- `route_permissions.path_pattern` = **servletPath, KHÔNG prefix `/api/v1`**; mọi route mới seed trong **migration production** (không chỉ test data.sql) — thiếu → 403 thật.
- Migration timestamp phải **monotonic** (lớn hơn mọi migration hiện có: mới nhất là `20260628140000`) → dùng `20260628150000`.
- Feature CRUD pattern 10 mục (`mold-profile-be/CLAUDE.md`): service ở business-implementation; controller SpEL `endpoint.yml` + `@PreAuthorize`; validate REQUEST→DXO qua `bindingResultWithValidate`; soft delete `EDeleteFlag`; order-by qua `Column` enum; generated mapper KHÔNG sửa tay; custom mapper cho join; `ServiceException(HttpStatus, msg)`.
- @Async self-invocation: processor PHẢI bean riêng; pha 2 kích hoạt **sau commit** (`TransactionSynchronization.afterCommit`).
- Generated entity ở `*.generator.*` (cần DB sống: migrate → `mybatis-generator:generate`); mvn nối Postgres kèm `"-Duser.timezone=Asia/Ho_Chi_Minh"`.
- Field DATE trong nhật ký (không áp dụng ở đây — documents không có cột DATE nghiệp vụ).
- FE: KHÔNG axios trong component (qua `httpClient`); server state TanStack Query; KHÔNG `any`; tải file kèm Bearer qua blob; dùng `getApiErrorMessage` hiển thị lỗi BE; **KHÔNG commit** `components.d.ts`.
- KHÔNG commit/sửa: `application.yml`, `docker/codien_mysql/`, `.env*`.
- Whitelist ext tài liệu: `pdf, doc, docx, xls, xlsx, dwg`; size ≤ `200MB` (209_715_200 bytes); multipart limit hiện ~210MB.
- "Hiện hành" = `version_no` lớn nhất trong version active; KHÔNG dùng cờ is_current.

---

## File Structure

**BE**
- Move/rename: `business/.../service/impl/mold/CadUploadProcessor.java` → `business/.../service/impl/file/FileChecksumProcessor.java` (bean dùng chung).
- Modify: `api/config/AsyncConfig.java` (rename executor `cadUploadExecutor` → `fileUploadExecutor`), `service/impl/mold/CadFileServiceImpl.java` (dùng tên mới), `CadFileControllerIntegrationTest.java` nếu tham chiếu.
- Create migration: `mybatis-schema-migration/.../scripts/20260628150000_create_documents.sql`.
- Modify: `mybatis-generator/.../generatorConfig.xml` (+2 table), test `schema.sql` + `data.sql`.
- Generated: `entity/.../generator/{Document,DocumentVersion}.java` (+Criteria) + `persistence/.../dao/generator/{Document,DocumentVersion}Mapper.{java,xml}`.
- Create: `framework/constants/DocFile.java`.
- Create custom mapper: `persistence/.../dao/custom/CustomDocumentMapper.{java,xml}` (join lấy version hiện hành + đếm).
- Create DTO: `dto/document/{request,dxo,response}/...`.
- Create service: `business/business-interface/.../service/document/DocumentService.java` + impl `business-implementation/.../service/impl/document/DocumentServiceImpl.java`.
- Create controller: `application/api/.../api/controller/document/DocumentController.java`; modify `endpoint.yml`.
- Create test: `application/api/src/test/.../api/controller/document/DocumentControllerIntegrationTest.java`.

**FE** (`mold-profile-fe/src`)
- Create: `features/documents/api/documentApi.ts`, `features/documents/model/useDocuments.ts`, `features/documents/model/useDocumentUpload.ts`, `features/documents/ui/DocumentList.vue`, `DocumentRow.vue`, `DocumentFormModal.vue`, `VersionUploadModal.vue`, `features/documents/index.ts`.
- Modify: `pages/DocumentsPage.vue` (đang là placeholder).

---

## Task 1: Prefactor — khái quát hóa processor checksum dùng chung

**Files:**
- Create: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/file/FileChecksumProcessor.java`
- Delete: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/CadUploadProcessor.java`
- Modify: `application/api/src/main/java/vn/htmp/moldprofile/api/config/AsyncConfig.java`
- Modify: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/CadFileServiceImpl.java`
- Modify (nếu tham chiếu tên cũ): `application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/CadFileControllerIntegrationTest.java`

**Interfaces:**
- Produces: `FileChecksumProcessor.process(Long fileId)` — `@Async("fileUploadExecutor")`, logic y hệt `CadUploadProcessor` cũ (PROCESSING → SHA-256 → READY/FAILED, check del_flag). Dùng chung cho CAD + Documents.

- [ ] **Step 1: Tạo `FileChecksumProcessor`** = copy nguyên nội dung `CadUploadProcessor`, đổi `package ...service.impl.file;`, đổi class name `CadUploadProcessor` → `FileChecksumProcessor`, đổi `@Async("cadUploadExecutor")` → `@Async("fileUploadExecutor")`, sửa Javadoc bỏ ngữ cảnh "CAD" (nói "upload file 2 pha dùng chung"). Giữ nguyên `process/sha256Hex/setStatus`.

- [ ] **Step 2: Xóa `CadUploadProcessor.java`.**

- [ ] **Step 3: Rename executor bean** trong `AsyncConfig.java`: phương thức/bean `cadUploadExecutor` → `fileUploadExecutor` (đổi tên method + `@Bean` name nếu set tường minh). Giữ nguyên cấu hình pool.

- [ ] **Step 4: Sửa `CadFileServiceImpl`**: import + field `CadUploadProcessor processor` → `FileChecksumProcessor processor`. Không đổi logic (`triggerProcessingAfterCommit` vẫn gọi `processor.process(fileId)`).

- [ ] **Step 5: Grep còn sót** `grep -rn "CadUploadProcessor\|cadUploadExecutor" mold-profile-be --include=*.java` → 0 kết quả (sửa nốt nếu test/khác còn tham chiếu).

- [ ] **Step 6: Build + test CAD vẫn xanh**

Run: `mvn -f mold-profile-be/pom.xml -q -pl application/api -am test -Dtest=CadFileControllerIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: PASS (checksum READY vẫn chạy qua bean mới).

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "refactor(be): khái quát hóa CadUploadProcessor -> FileChecksumProcessor (dùng chung CAD + Documents)"
```

---

## Task 2: Migration `documents` + `document_versions` + quyền `document.delete` + generate entity

**Files:**
- Create: `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260628150000_create_documents.sql`
- Modify: `application/api/src/test/resources/schema.sql`, `application/api/src/test/resources/data.sql`
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/constants/DocFile.java`
- Generated: `Document`/`DocumentVersion` (+Criteria) + `DocumentMapper`/`DocumentVersionMapper` (.java/.xml)

**Interfaces:**
- Produces: 2 bảng + entity generated; quyền `document.delete` (DB + test); route_permissions cho `/documents*`.

- [ ] **Step 1: Migration** `20260628150000_create_documents.sql`

```sql
-- // create_documents

CREATE TABLE IF NOT EXISTS documents (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    category   VARCHAR(100),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS document_versions (
    id          BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    document_id BIGINT NOT NULL REFERENCES documents(id),
    file_id     BIGINT NOT NULL REFERENCES files(id),
    version_no  INT NOT NULL,
    note        TEXT,
    created_by  VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by  VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag    SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS document_versions_doc_idx ON document_versions (document_id) WHERE del_flag = 0;

-- Quyền mới: document.delete (tách khỏi document.create)
INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT 'document.delete', 'Xóa tài liệu / version', 'Tài liệu', 'system', 'system'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permission_code = 'document.delete');

-- Gán document.* cho role ADMIN (role_code='ADMIN') để có người quản lý tài liệu thật.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r JOIN permissions p ON p.permission_code IN ('document.view','document.upload','document.create','document.delete')
WHERE r.role_code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id);

-- route_permissions (servletPath, không /api/v1)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/documents',                                  'document.view'),
    ('POST',   '/documents',                                  'document.create'),
    ('GET',    '/documents/{id}',                             'document.view'),
    ('PUT',    '/documents/{id}',                             'document.create'),
    ('DELETE', '/documents/{id}',                             'document.delete'),
    ('POST',   '/documents/{id}/versions',                    'document.upload'),
    ('GET',    '/documents/{id}/versions/{vId}/download',     'document.view'),
    ('POST',   '/documents/{id}/versions/{vId}/reprocess',    'document.upload'),
    ('DELETE', '/documents/{id}/versions/{vId}',              'document.delete')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO

DELETE FROM route_permissions WHERE path_pattern LIKE '/documents%';
DELETE FROM role_permissions WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code = 'document.delete');
DELETE FROM permissions WHERE permission_code = 'document.delete';
DROP TABLE document_versions;
DROP TABLE documents;
```

- [ ] **Step 2: Áp migration local + verify**

Run: `cd mold-profile-be/mybatis-schema-migration && mvn migration:up "-Dmigration.env=local" "-Duser.timezone=Asia/Ho_Chi_Minh"` rồi `mvn migration:status "-Dmigration.env=local" "-Duser.timezone=Asia/Ho_Chi_Minh"`
Expected: `20260628150000 ... create documents` applied.

- [ ] **Step 3: Test mirror** `schema.sql` (index thường, không partial):

```sql
CREATE TABLE documents (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(100),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0
);
CREATE TABLE document_versions (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    document_id BIGINT NOT NULL,
    file_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    note TEXT,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX document_versions_doc_idx ON document_versions (document_id);
```

- [ ] **Step 4: Test fixtures** trong `data.sql` — thêm quyền + role/user tài liệu (ids nối tiếp; hiện có perms 1..7, roles 1..4):

```sql
-- Document permissions (ids 8..11 nối tiếp)
INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (8,  'document.view',   'Xem tài liệu',            'system', 'system'),
       (9,  'document.upload', 'Tải lên tài liệu/version','system', 'system'),
       (10, 'document.create', 'Thêm tài liệu mới',       'system', 'system'),
       (11, 'document.delete', 'Xóa tài liệu/version',    'system', 'system');

-- Roles/users RIÊNG cho test tài liệu:
--  DOC_ADMIN  (full document.*), DOC_EDITOR (view/upload/create, KHÔNG delete), DOC_VIEWER (chỉ view)
INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (5, 'DOC_ADMIN',  'Doc admin',  'system', 'system'),
       (6, 'DOC_EDITOR', 'Doc editor', 'system', 'system'),
       (7, 'DOC_VIEWER', 'Doc viewer', 'system', 'system');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    (5, 8), (5, 9), (5, 10), (5, 11),   -- DOC_ADMIN: full
    (6, 8), (6, 9), (6, 10),            -- DOC_EDITOR: không delete
    (7, 8);                             -- DOC_VIEWER: chỉ view

INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPD01', 201, 'Doc Admin',  'docadmin@htmp.vn',  1, 'system', 'system'),
       ('HPD02', 202, 'Doc Editor', 'doceditor@htmp.vn', 1, 'system', 'system'),
       ('HPD03', 203, 'Doc Viewer', 'docviewer@htmp.vn', 1, 'system', 'system');

INSERT INTO user_roles (emp_code, role_id) VALUES ('HPD01', 5), ('HPD02', 6), ('HPD03', 7);

-- route_permissions tài liệu (servletPath, không /api/v1)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/documents',                              8,  'system', 'system'),
    ('POST',   '/documents',                              10, 'system', 'system'),
    ('GET',    '/documents/{id}',                         8,  'system', 'system'),
    ('PUT',    '/documents/{id}',                         10, 'system', 'system'),
    ('DELETE', '/documents/{id}',                         11, 'system', 'system'),
    ('POST',   '/documents/{id}/versions',                9,  'system', 'system'),
    ('GET',    '/documents/{id}/versions/{vId}/download', 8,  'system', 'system'),
    ('POST',   '/documents/{id}/versions/{vId}/reprocess',9,  'system', 'system'),
    ('DELETE', '/documents/{id}/versions/{vId}',          11, 'system', 'system');
```

> Lưu ý: các test bảo mật foundation assert tập quyền của role ADMIN/USER — KHÔNG cấp document.* cho ADMIN/USER trong **test data.sql** (chỉ cấp cho DOC_* roles) để không vỡ assertion (giống cách MOLD_* tách riêng). (Trong **migration production** thì gán cho ADMIN là OK vì test không chạy migration.)

- [ ] **Step 5: generatorConfig** thêm 2 `<table>`:

```xml
<table tableName="documents" domainObjectName="Document" mapperName="DocumentMapper">
  <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
<table tableName="document_versions" domainObjectName="DocumentVersion" mapperName="DocumentVersionMapper">
  <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
```
Generate: `cd mold-profile-be/mybatis-generator && mvn mybatis-generator:generate "-Duser.timezone=Asia/Ho_Chi_Minh"` (tạm comment table khác khi generate nếu cần, rồi KHÔI PHỤC đủ tất cả bảng).

- [ ] **Step 6: `DocFile` constants**

```java
package vn.htmp.moldprofile.framework.constants;

import java.util.Set;

/** Ràng buộc upload tài liệu (thư viện chung). */
public final class DocFile {
    /** 200MB. */
    public static final long MAX_SIZE_BYTES = 209_715_200L;
    /** Whitelist phần mở rộng (lowercase, không dấu chấm). */
    public static final Set<String> ALLOWED_EXT = Set.of("pdf", "doc", "docx", "xls", "xlsx", "dwg");

    private DocFile() {
    }
}
```

- [ ] **Step 7: Build** `mvn -f mold-profile-be/pom.xml -q -pl entity,persistence -am compile` → SUCCESS.

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "feat(be): bảng documents + document_versions + quyền document.delete + generated entity + DocFile"
```

---

## Task 3: DocumentService + controller + custom mapper + DTO + endpoint.yml

**Files:**
- Create: `persistence/.../dao/custom/CustomDocumentMapper.{java,xml}`
- Create DTO: `dto/document/request/{CreateDocumentRequest,UpdateDocumentRequest,AddVersionRequest}.java`, `dto/document/dxo/{CreateDocumentDxo,UpdateDocumentDxo,AddVersionDxo}.java`, `dto/document/response/{DocumentView,DocumentListResponse,DocumentDetailResponse,VersionView}.java`
- Create: `business/business-interface/.../service/document/DocumentService.java` + impl
- Create: `application/api/.../controller/document/DocumentController.java`; modify `endpoint.yml`

**Interfaces:**
- Produces:
  - `DocumentService { List<DocumentView> list(); DocumentDetailResponse get(Long id); DocumentView create(CreateDocumentDxo dxo); void updateMeta(UpdateDocumentDxo dxo); void delete(Long id); VersionView addVersion(AddVersionDxo dxo); Resource download(Long documentId, Long versionId); void reprocess(Long documentId, Long versionId); void deleteVersion(Long documentId, Long versionId); }`
  - Upload (create + addVersion) nhận `MultipartFile` qua DXO field (không validate qua jakarta cho file; validate ext/size trong service như CAD).
- Consumes: `FileChecksumProcessor.process(Long)` (Task 1), `FileStorageService`, `FileEntityMapper`, `DocFile`.

- [ ] **Step 1: `CustomDocumentMapper`** — list tài liệu kèm version hiện hành (join lấy version_no max active + file của nó). Trả projection.

`CustomDocumentMapper.java`:
```java
package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.DocumentListRow;
import java.util.List;

public interface CustomDocumentMapper {
    /** Mỗi tài liệu active + version hiện hành (version_no lớn nhất active) + file của version đó. */
    List<DocumentListRow> findListWithCurrentVersion();

    /** Số version active của 1 tài liệu. */
    int countVersions(@Param("documentId") Long documentId);
}
```

Projection `entity/src/main/java/vn/htmp/moldprofile/entity/projection/DocumentListRow.java` (POJO `@Data`): `Long documentId; String name; String category; Long currentVersionId; Integer currentVersionNo; String originalName; String ext; Long sizeBytes; String status; java.util.Date currentCreatedAt; String currentCreatedBy;`.

`CustomDocumentMapper.xml` (cùng package): resultMap map các cột trên. SQL `findListWithCurrentVersion`:
```sql
SELECT d.id AS documentId, d.name, d.category,
       v.id AS currentVersionId, v.version_no AS currentVersionNo,
       f.original_name AS originalName, f.ext, f.size_bytes AS sizeBytes,
       f.status, v.created_at AS currentCreatedAt, v.created_by AS currentCreatedBy
FROM documents d
LEFT JOIN document_versions v ON v.id = (
    SELECT v2.id FROM document_versions v2
    WHERE v2.document_id = d.id AND v2.del_flag = 0
    ORDER BY v2.version_no DESC LIMIT 1
)
LEFT JOIN files f ON f.id = v.file_id
WHERE d.del_flag = 0
ORDER BY d.category NULLS LAST, d.name
```
`countVersions`: `SELECT COUNT(*) FROM document_versions WHERE document_id=#{documentId} AND del_flag=0`.

- [ ] **Step 2: DTO** — request/dxo/response. Ví dụ:
  - `CreateDocumentRequest` (`@NotBlank @Size(max=255) name`, `@Size(max=100) category`) + `toDxo()`; controller set `MultipartFile` vào DXO sau bind. `CreateDocumentDxo { String name; String category; MultipartFile file; }`.
  - `UpdateDocumentRequest` (`@NotBlank name`, `category`) → `UpdateDocumentDxo { Long documentId; String name; String category; }`.
  - `AddVersionDxo { Long documentId; MultipartFile file; String note; }` (note optional, lấy từ `@RequestParam`).
  - `VersionView { Long versionId; Integer versionNo; String note; String originalName; String ext; Long sizeBytes; String status; String checksum; String errorMessage; java.util.Date createdAt; String createdBy; }` + `of(DocumentVersion, FileEntity)`.
  - `DocumentView` (cho list) = map từ `DocumentListRow` + `Integer versionCount`. Envelope `DocumentListResponse { data: List<DocumentView> }`.
  - `DocumentDetailResponse { data: { documentId, name, category, versions: List<VersionView> } }`.

- [ ] **Step 3: `DocumentServiceImpl`** (logic chính)

```java
@Slf4j @Service @AllArgsConstructor
public class DocumentServiceImpl extends AbstractBaseService implements DocumentService {

    private final DocumentMapper documentMapper;
    private final DocumentVersionMapper versionMapper;
    private final CustomDocumentMapper customDocumentMapper;
    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;
    private final FileChecksumProcessor processor;

    @Override
    public List<DocumentView> list() {
        return customDocumentMapper.findListWithCurrentVersion().stream()
                .map(r -> DocumentView.of(r, customDocumentMapper.countVersions(r.getDocumentId())))
                .collect(Collectors.toList());
    }

    @Override
    public DocumentDetailResponse get(Long id) {
        Document doc = findActiveOrThrow(id);
        List<VersionView> versions = activeVersionsDesc(id).stream()
                .map(v -> VersionView.of(v, fileMapper.selectByPrimaryKey(v.getFileId())))
                .collect(Collectors.toList());
        return DocumentDetailResponse.of(doc, versions);
    }

    @Override @Transactional
    public DocumentView create(CreateDocumentDxo dxo) {
        Document doc = new Document();
        doc.setName(dxo.getName());
        doc.setCategory(dxo.getCategory());
        doc.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        documentMapper.insertSelective(doc);
        Long fileId = storeFile(doc.getId(), dxo.getFile());        // pha 1
        createVersion(doc.getId(), fileId, 1, null);
        log.info("DocumentCreated id={} name={}", doc.getId(), doc.getName());
        triggerProcessingAfterCommit(fileId);                       // pha 2 sau commit
        // Trả view sơ bộ: 1 version STORED
        return list().stream().filter(d -> d.getDocumentId().equals(doc.getId())).findFirst().orElseThrow();
    }

    @Override @Transactional
    public VersionView addVersion(AddVersionDxo dxo) {
        Document doc = findActiveOrThrow(dxo.getDocumentId());
        int next = nextVersionNo(doc.getId());
        Long fileId = storeFile(doc.getId(), dxo.getFile());
        DocumentVersion v = createVersion(doc.getId(), fileId, next, dxo.getNote());
        log.info("DocumentVersionUploaded docId={} versionNo={}", doc.getId(), next);
        triggerProcessingAfterCommit(fileId);
        return VersionView.of(v, fileMapper.selectByPrimaryKey(fileId));
    }

    @Override @Transactional
    public void updateMeta(UpdateDocumentDxo dxo) {
        findActiveOrThrow(dxo.getDocumentId());
        Document patch = new Document();
        patch.setId(dxo.getDocumentId());
        patch.setName(dxo.getName());
        patch.setCategory(dxo.getCategory());
        documentMapper.updateByPrimaryKeySelective(patch);
        log.info("DocumentUpdated id={}", dxo.getDocumentId());
    }

    @Override @Transactional
    public void delete(Long id) {
        findActiveOrThrow(id);
        Document dp = new Document(); dp.setId(id); dp.setDelFlag(EDeleteFlag.DELETED.getCode());
        documentMapper.updateByPrimaryKeySelective(dp);
        // soft-delete tất cả version của tài liệu
        DocumentVersionCriteria c = new DocumentVersionCriteria();
        c.createCriteria().andDocumentIdEqualTo(id).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        DocumentVersion vp = new DocumentVersion(); vp.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByExampleSelective(vp, c);
        log.info("DocumentDeleted id={}", id);
    }

    @Override
    public Resource download(Long documentId, Long versionId) {
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        FileEntity f = fileMapper.selectByPrimaryKey(v.getFileId());
        return new PathResource(storage.resolve(f.getStoragePath()));
    }

    @Override
    public void reprocess(Long documentId, Long versionId) {
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        log.info("DocumentReprocess docId={} versionId={}", documentId, versionId);
        processor.process(v.getFileId());   // không trong transaction -> gọi trực tiếp
    }

    @Override @Transactional
    public void deleteVersion(Long documentId, Long versionId) {
        DocumentVersion v = findVersionOrThrow(documentId, versionId);
        DocumentVersion vp = new DocumentVersion(); vp.setId(v.getId()); vp.setDelFlag(EDeleteFlag.DELETED.getCode());
        versionMapper.updateByPrimaryKeySelective(vp);
        log.info("DocumentVersionDeleted docId={} versionId={}", documentId, versionId);
    }

    // ---- helpers ----
    private Long storeFile(Long docId, org.springframework.web.multipart.MultipartFile file) {
        String original = org.apache.commons.lang3.StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
        int dot = original.lastIndexOf('.');
        String extLower = (dot >= 0 && dot < original.length() - 1) ? original.substring(dot + 1).toLowerCase() : "";
        if (!DocFile.ALLOWED_EXT.contains(extLower))
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng tài liệu không hỗ trợ: ." + extLower + ". Cho phép: " + DocFile.ALLOWED_EXT);
        if (file.getSize() > DocFile.MAX_SIZE_BYTES)
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt giới hạn 200MB (size=" + file.getSize() + ")");
        String relativePath = "documents/" + docId + "/" + java.util.UUID.randomUUID() + "." + extLower;
        long written;
        try (java.io.InputStream in = file.getInputStream()) { written = storage.store(relativePath, in); }
        catch (java.io.IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại: " + e.getMessage()); }
        FileEntity f = new FileEntity();
        f.setOriginalName(original); f.setStoragePath(relativePath); f.setExt(extLower.toUpperCase());
        f.setContentType(file.getContentType()); f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);
        return f.getId();
    }

    private DocumentVersion createVersion(Long docId, Long fileId, int versionNo, String note) {
        DocumentVersion v = new DocumentVersion();
        v.setDocumentId(docId); v.setFileId(fileId); v.setVersionNo(versionNo); v.setNote(note);
        v.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        versionMapper.insertSelective(v);
        return v;
    }

    private int nextVersionNo(Long docId) {
        return activeVersionsDesc(docId).stream().findFirst().map(v -> v.getVersionNo() + 1).orElse(1);
    }

    private List<DocumentVersion> activeVersionsDesc(Long docId) {
        DocumentVersionCriteria c = new DocumentVersionCriteria();
        c.createCriteria().andDocumentIdEqualTo(docId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        c.setOrderByClause(DocumentVersion.Column.versionNo.desc());
        return versionMapper.selectByExample(c);
    }

    private Document findActiveOrThrow(Long id) {
        DocumentCriteria c = new DocumentCriteria();
        c.createCriteria().andIdEqualTo(id).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Document d = documentMapper.selectOneByExample(c);
        if (d == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Document not found: " + id);
        return d;
    }

    private DocumentVersion findVersionOrThrow(Long docId, Long versionId) {
        DocumentVersionCriteria c = new DocumentVersionCriteria();
        c.createCriteria().andIdEqualTo(versionId).andDocumentIdEqualTo(docId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        DocumentVersion v = versionMapper.selectOneByExample(c);
        if (v == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Version not found: " + versionId);
        return v;
    }

    private void triggerProcessingAfterCommit(Long fileId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { processor.process(fileId); }
            });
        } else {
            processor.process(fileId);
        }
    }
}
```

- [ ] **Step 4: `DocumentController`** (multipart cho create/version)

```java
@Tag(name = "DocumentController", description = "Thư viện tài liệu chung")
@RestController @AllArgsConstructor
public class DocumentController extends AbstractBaseController {
    private final DocumentService service;

    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.list}")
    public ResponseEntity<DocumentListResponse> list() {
        return ResponseEntity.ok(DocumentListResponse.of(service.list()));
    }

    @PreAuthorize("hasAuthority('document.create')")
    @PostMapping(value = "${endpoint.document.create}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentView> create(@RequestParam("name") String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam("file") MultipartFile file) {
        CreateDocumentDxo dxo = new CreateDocumentDxo(); dxo.setName(name); dxo.setCategory(category); dxo.setFile(file);
        // validate tối thiểu name (không rỗng) — ngắn gọn, không cần BindingResult cho multipart đơn
        if (name == null || name.isBlank()) throw new ServiceException(HttpStatus.BAD_REQUEST, "Tên tài liệu bắt buộc");
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.create(dxo));
    }

    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.detail}")
    public ResponseEntity<DocumentDetailResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(service.get(id));
    }

    @PreAuthorize("hasAuthority('document.create')")
    @PutMapping("${endpoint.document.update}")
    public ResponseEntity<Void> update(@PathVariable("id") Long id,
            @Valid @RequestBody UpdateDocumentRequest req, BindingResult br) throws BindException {
        req.setDocumentId(id);
        bindingResultWithValidate(br, req, service::updateMetaDxo);   // updateMetaDxo: nhận DXO, gọi updateMeta, trả null
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAuthority('document.delete')")
    @DeleteMapping("${endpoint.document.delete}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) { service.delete(id); return ResponseEntity.noContent().build(); }

    @PreAuthorize("hasAuthority('document.upload')")
    @PostMapping(value = "${endpoint.document.version_add}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VersionView> addVersion(@PathVariable("id") Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "note", required = false) String note) {
        AddVersionDxo dxo = new AddVersionDxo(); dxo.setDocumentId(id); dxo.setFile(file); dxo.setNote(note);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.addVersion(dxo));
    }

    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.version_download}")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, @PathVariable("vId") Long vId) {
        Resource r = service.download(id, vId);
        // tên file: lấy từ detail/version — đơn giản dùng filename của resource; nếu cần originalName thì service trả kèm
        ContentDisposition cd = ContentDisposition.attachment().filename(r.getFilename() != null ? r.getFilename() : "document", java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(r);
    }

    @PreAuthorize("hasAuthority('document.upload')")
    @PostMapping("${endpoint.document.version_reprocess}")
    public ResponseEntity<Void> reprocess(@PathVariable("id") Long id, @PathVariable("vId") Long vId) {
        service.reprocess(id, vId); return ResponseEntity.accepted().build();
    }

    @PreAuthorize("hasAuthority('document.delete')")
    @DeleteMapping("${endpoint.document.version_delete}")
    public ResponseEntity<Void> deleteVersion(@PathVariable("id") Long id, @PathVariable("vId") Long vId) {
        service.deleteVersion(id, vId); return ResponseEntity.noContent().build();
    }
}
```

> Download dùng `originalName` cho đẹp: cho `download` trả về một holder `(Resource, originalName)` hoặc thêm method `service.versionOriginalName(id,vId)`. Đơn giản: thêm `String downloadName(Long docId, Long vId)` vào service trả `files.original_name`, dùng cho Content-Disposition. (Tránh phụ thuộc `r.getFilename()` = tên UUID trên đĩa.)

`endpoint.yml` thêm:
```yaml
  document:
    list:              /documents
    create:            /documents
    detail:            /documents/{id}
    update:            /documents/{id}
    delete:            /documents/{id}
    version_add:       /documents/{id}/versions
    version_download:  /documents/{id}/versions/{vId}/download
    version_reprocess: /documents/{id}/versions/{vId}/reprocess
    version_delete:    /documents/{id}/versions/{vId}
```

- [ ] **Step 5: Build** `mvn -f mold-profile-be/pom.xml -q -pl application/api -am compile -DskipTests` → SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat(be): DocumentService + controller + versioning + reprocess + endpoints"
```

---

## Task 4: Integration test tài liệu

**Files:** Create `application/api/src/test/java/vn/htmp/moldprofile/api/controller/document/DocumentControllerIntegrationTest.java`

**Interfaces:** Consumes endpoint `/documents*`; users HPD01 (DOC_ADMIN), HPD02 (DOC_EDITOR, không delete), HPD03 (DOC_VIEWER).

- [ ] **Step 1: Test** (`@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")`, KHÔNG `@Transactional`; `@AfterEach` dọn documents/document_versions/files theo prefix tên test). Token qua `JwtTokenService.issue("HPD01","Doc Admin",false)`…

Ca kiểm:
- Tạo tài liệu (multipart `name=Tài liệu A`, `category=NMD`, file `a.pdf`) bằng HPD01 → **202**, body có `documentId` + version hiện hành `versionNo=1` status `STORED`.
- `waitReady` poll `GET /documents/{id}` tới version mới nhất `status=READY` (timeout ~5s, 50×100ms) → checksum != null.
- `GET /documents` → có tài liệu, `versionCount=1`, version hiện hành `versionNo=1`.
- Upload version 2 (`POST /documents/{id}/versions`, file `a.pdf`, note "sửa") bằng HPD01 → 202; poll READY; `GET /documents/{id}` → versions length 2, hiện hành `versionNo=2`.
- `GET /documents/{id}/versions/{v1}/download` → 200 + body bytes khớp; header `Content-Disposition` chứa `filename*=UTF-8''`.
- `POST /documents/{id}/versions/{v2}/reprocess` (HPD01) → 202; poll READY lại.
- `DELETE /documents/{id}/versions/{v2}` (HPD01) → 204; `GET /documents/{id}` → versions length 1, hiện hành lùi `versionNo=1`.
- `PUT /documents/{id}` `{name:"Tài liệu A2", category:"MOLD"}` (HPD01) → 204; list thấy tên mới.
- **RBAC tách quyền:** `DELETE /documents/{id}` bằng **HPD02 (DOC_EDITOR, không có document.delete)** → **403**; bằng HPD01 → **204**, list rỗng.
- ext lạ: tạo với file `a.txt` → **400**.
- viewer HPD03 `POST /documents` → **403**.
- not-found: `GET /documents/9999` → 404.

Helper `waitReady` (poll status version hiện hành):
```java
private String waitReady(long docId, String token) throws Exception {
    for (int i = 0; i < 50; i++) {
        String body = mockMvc.perform(get("/documents/" + docId).servletPath("/documents/" + docId)
                .header("Authorization", "Bearer " + token)).andReturn().getResponse().getContentAsString();
        var versions = om.readTree(body).at("/data/versions");
        if (versions.size() > 0) {
            String st = versions.get(0).get("status").asText();   // versions sắp xếp version_no desc -> [0] = hiện hành
            if ("READY".equals(st) || "FAILED".equals(st)) return st;
        }
        Thread.sleep(100);
    }
    throw new AssertionError("timeout READY");
}
```

- [ ] **Step 2: Run** `mvn -f mold-profile-be/pom.xml -q -pl application/api -am test -Dtest=DocumentControllerIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` → PASS. Rồi FULL suite `mvn -f mold-profile-be/pom.xml -q -pl application/api -am test` (báo Tests run).

- [ ] **Step 3: Commit**

```bash
git add -A
git commit -m "test(be): documents CRUD + versioning + reprocess + RBAC document.delete"
```

---

## Task 5: FE — màn Thư viện tài liệu (route documents)

**Files:**
- Create: `features/documents/api/documentApi.ts`, `model/useDocuments.ts`, `model/useDocumentUpload.ts`, `ui/DocumentList.vue`, `ui/DocumentRow.vue`, `ui/DocumentFormModal.vue`, `ui/VersionUploadModal.vue`, `index.ts`
- Modify: `pages/DocumentsPage.vue`

**Interfaces:** Consumes `httpClient`, `getApiErrorMessage`, `useAuthSession().hasPermission`, `ModalShell`.

- [ ] **Step 1: `documentApi.ts`** — types + CRUD + upload progress + download blob.
```ts
import { httpClient } from '@/shared/api/httpClient'

export type DocStatus = 'STORED' | 'PROCESSING' | 'READY' | 'FAILED'
export interface DocVersion {
  versionId: number; versionNo: number; note?: string | null
  originalName: string; ext: string; sizeBytes: number
  status: DocStatus; checksum?: string | null; errorMessage?: string | null
  createdAt: string; createdBy: string
}
export interface DocItem {
  documentId: number; name: string; category?: string | null
  versionCount: number
  currentVersionNo?: number | null; ext?: string | null; sizeBytes?: number | null
  status?: DocStatus | null; currentCreatedAt?: string | null; currentCreatedBy?: string | null
}
export interface DocDetail { documentId: number; name: string; category?: string | null; versions: DocVersion[] }

export async function listDocuments(): Promise<DocItem[]> {
  const { data } = await httpClient.get<{ data: DocItem[] }>('/documents'); return data.data
}
export async function getDocument(id: number): Promise<DocDetail> {
  const { data } = await httpClient.get<{ data: DocDetail }>(`/documents/${id}`); return data.data
}
export async function createDocument(name: string, category: string, file: File, onProgress: (p: number) => void): Promise<DocItem> {
  const form = new FormData(); form.append('name', name); if (category) form.append('category', category); form.append('file', file)
  const { data } = await httpClient.post<{ data: DocItem }>('/documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e) => { if (e.total) onProgress(Math.round((e.loaded / e.total) * 100)) },
  }); return data.data
}
export async function addVersion(id: number, file: File, note: string, onProgress: (p: number) => void): Promise<DocVersion> {
  const form = new FormData(); form.append('file', file); if (note) form.append('note', note)
  const { data } = await httpClient.post<{ data: DocVersion }>(`/documents/${id}/versions`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e) => { if (e.total) onProgress(Math.round((e.loaded / e.total) * 100)) },
  }); return data.data
}
export async function updateDocument(id: number, name: string, category: string): Promise<void> {
  await httpClient.put(`/documents/${id}`, { name, category })
}
export async function deleteDocument(id: number): Promise<void> { await httpClient.delete(`/documents/${id}`) }
export async function deleteVersion(id: number, vId: number): Promise<void> { await httpClient.delete(`/documents/${id}/versions/${vId}`) }
export async function reprocessVersion(id: number, vId: number): Promise<void> { await httpClient.post(`/documents/${id}/versions/${vId}/reprocess`) }
export async function downloadVersion(id: number, vId: number, filename: string): Promise<void> {
  const { data } = await httpClient.get(`/documents/${id}/versions/${vId}/download`, { responseType: 'blob' })
  const url = URL.createObjectURL(data as Blob); const a = document.createElement('a')
  a.href = url; a.download = filename; document.body.appendChild(a); a.click(); a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
```

- [ ] **Step 2: `useDocuments.ts`** — `useQuery(['documents'], listDocuments)` + helper `invalidate` (qc.invalidateQueries ['documents']). Export `documents`, `isLoading`, `isError`, `invalidate`.

- [ ] **Step 3: `useDocumentUpload.ts`** — state machine giống `useCadUpload` nhưng cho document/version: `start(docId, file)` (addVersion) + `create(name, category, file)` + `poll(docId)` (poll `getDocument` tới version hiện hành READY/FAILED, 1s) + `retry(docId, vId)` (reprocessVersion → poll). Dùng `getApiErrorMessage` cho `uploadError`. `onUnmounted(clearTimer)`.

- [ ] **Step 4: Components**
  - `DocumentFormModal.vue` (ModalShell): tạo (name + category với datalist gợi ý vài category + chọn file → createDocument có % ) / sửa (name + category, gọi updateDocument). Validate name không rỗng, ext theo whitelist (hiển thị lỗi sớm), size ≤200MB.
  - `VersionUploadModal.vue` (ModalShell): chọn file + note → addVersion có % + poll.
  - `DocumentRow.vue`: 1 tài liệu — badge ext (màu theo loại), tên, version hiện hành (vN · ngày · người), badge status (STORED/PROCESSING/READY/FAILED), nút Tải (downloadVersion current), "Lịch sử (N)" toggle → bảng versions (vN/ngày/note/người/size/tag Hiện hành + nút tải + nút xóa version), nút Sửa (mở form edit), nút Xóa tài liệu (ModalShell xác nhận). Retry khi version hiện hành FAILED. Ẩn nút theo `hasPermission('document.upload'/'create'/'delete')`.
  - `DocumentList.vue`: nhận `documents`, **nhóm theo `category`** (Map category→items, nhóm "Khác" cho null), render heading category + `DocumentRow` từng item.
- [ ] **Step 5: `DocumentsPage.vue`** — thanh công cụ (input tìm theo tên, client-side filter) + nút "＋ Thêm tài liệu" (mở DocumentFormModal create). Dùng `useDocuments`; truyền filtered list xuống `DocumentList`. Loading/empty/error states. Invalidate ['documents'] sau mọi mutation.

- [ ] **Step 6: Verify** `cd mold-profile-fe && npm run typecheck` → 0 lỗi.

- [ ] **Step 7: Commit**

```bash
git add src/features/documents src/pages/DocumentsPage.vue
git commit -m "feat(fe): màn Thư viện tài liệu (list nhóm category + versioning + upload %/poll + Retry)"
```

---

## Verify toàn cục (sau Task 5)

- [ ] BE: `mvn -f mold-profile-be/pom.xml clean test -pl application/api -am` (+ `-Duser.timezone=...` nếu cần) → tất cả integration test xanh.
- [ ] FE: `npm run typecheck && npm run build` → 0 lỗi.
- [ ] Cập nhật docs trước PR: `DATABASE.md` (2 bảng + quyền document.delete + migration history), `ROADMAP.md` (đánh dấu màn Tài liệu kéo sớm khỏi P6), `mold-profile-be/CLAUDE.md` (overview: thêm domain documents; ghi chú processor dùng chung `FileChecksumProcessor`).

## Self-review (đối chiếu spec)

- §Phạm vi (thư viện chung + versioning + CRUD đầy đủ) → Task 2–5. ✓
- §Async 2 pha + Retry/reprocess → Task 1 (processor chung), Task 3 (trigger after-commit + reprocess), Task 5 (poll + Retry). ✓
- §Quyền document.delete tách → Task 2 (seed + role) + Task 3 (@PreAuthorize) + Task 4 (test DOC_EDITOR 403). ✓
- §Category linh hoạt + nhóm theo category → Task 3 (order by category) + Task 5 (DocumentList nhóm). ✓
- §Whitelist ext / ≤200MB → Task 2 (DocFile) + Task 3 (storeFile validate). ✓
- §servletPath route + migration prod seed → Task 2. ✓
- §Tái dùng files/FileStorageService → Task 3 (storeFile dùng FileEntity + storage). ✓

## Lưu ý thực thi (gotchas)

- **Prefactor (Task 1) TRƯỚC**: generalize processor để Task 3 tái dùng — "make the change easy, then make the easy change".
- **Migration monotonic** `20260628150000` (sau 20260628140000) tránh out-of-order; áp local rồi mới generate entity.
- **Test data.sql KHÔNG cấp document.* cho ADMIN/USER** (chỉ DOC_* roles) để không vỡ Effective*PermissionsIntegrationTest.
- **Async trong test**: KHÔNG mock `FileChecksumProcessor`; poll tới READY; test class KHÔNG `@Transactional` (cần commit để afterCommit chạy).
- **Content-Disposition UTF-8** (tên tài liệu có thể tiếng Việt) — dùng `ContentDisposition` builder, lấy `originalName` (không phải tên UUID trên đĩa).
- **multipart >210MB** → `MaxUploadSizeExceededException` đã map 413 ở `ExceptionControllerAdvice` (#30) — dùng lại, không cần thêm.

## Execution Handoff

Sau khi lưu plan, chọn cách thực thi (Subagent-Driven khuyến nghị).
