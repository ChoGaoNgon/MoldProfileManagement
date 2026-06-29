# Tab Tài liệu theo khuôn (Mold Documents) — Thiết kế

> **Trạng thái:** spec đã chốt qua brainstorm 2026-06-29. Phần còn lại của P6 documents sau thư viện chung (#42). Tái dùng tối đa hạ tầng documents/version/upload async của #42.
> **Nguồn:** CONTEXT §2 (#4 Tài liệu), Tab 6 (chi tiết khuôn · `docs`), §3.5, §4.2.

## Mục tiêu

Hiện thực **tab "Tài liệu" trong màn chi tiết khuôn** (tab `docs` đã có sẵn placeholder): mỗi khuôn có danh sách tài liệu riêng, **versioning đầy đủ** + upload **async 2 pha** + lịch sử version — y hệt thư viện chung nhưng **gắn theo khuôn**. Quyền **riêng** `mold.document.*` (tách khỏi `document.*` chung và `mold.edit`).

## Phạm vi (đã chốt qua brainstorm)
- Tài liệu **gắn theo từng khuôn** (1 tài liệu thuộc đúng 1 khuôn).
- CRUD đầy đủ + versioning (tái dùng cơ chế #42): list, tạo, sửa metadata, xóa tài liệu, upload version, tải (current + cũ), xóa version, reprocess (Retry).
- Quyền **2 mức**: `mold.document.view` (xem/tải) + `mold.document.edit` (mọi thao tác ghi: thêm/upload/xóa).
- KHÔNG thuộc phạm vi: chia sẻ 1 tài liệu giữa nhiều khuôn (chọn mô hình 1-khuôn/tài liệu).

## Kiến trúc dữ liệu

Tái dùng bảng `documents` + `document_versions` + `files` (#42). Thêm **1 cột**:

- `documents.mold_id BIGINT NULL` (FK → `molds(mold_id)`).
  - `mold_id IS NULL` → tài liệu **thư viện chung** (#42, route `documents`).
  - `mold_id = {moldId}` → tài liệu **của khuôn đó** (tab chi tiết).
- Index `documents(mold_id) WHERE del_flag = 0` để lọc theo khuôn nhanh.

**Blast radius #42 (BẮT BUỘC sửa):** thư viện chung hiện list/create MỌI documents → phải scope `mold_id IS NULL`:
- `CustomDocumentMapper.findListWithCurrentVersion` (global) thêm điều kiện `d.mold_id IS NULL`.
- `findOneWithCurrentVersion` (dùng sau create global) giữ nguyên (theo id).
- `DocumentServiceImpl.create` (global) set `mold_id = null` tường minh.
- → tài liệu khuôn KHÔNG lọt vào thư viện chung và ngược lại.

## Quyền (RBAC)

Seed 2 quyền mới (category "Tài liệu"):
- `mold.document.view` — Xem/tải tài liệu khuôn.
- `mold.document.edit` — Thêm/sửa/upload/xóa tài liệu & version của khuôn.

Migration production seed 2 quyền (NOT EXISTS) + gán role ADMIN + seed `route_permissions` cho các route `/molds/{moldId}/documents*` (servletPath, không prefix). Test data.sql tạo role/user riêng (xem Test).

## API (servletPath, không prefix `/api/v1`)

Bộ endpoint **song song** với thư viện chung, scope theo khuôn, RBAC `mold.document.*`:

| Method | Path | Quyền |
|---|---|---|
| GET | `/molds/{moldId}/documents` | `mold.document.view` |
| POST | `/molds/{moldId}/documents` (multipart name, category?, file) → 202 | `mold.document.edit` |
| GET | `/molds/{moldId}/documents/{docId}` (chi tiết + versions) | `mold.document.view` |
| PUT | `/molds/{moldId}/documents/{docId}` (name, category) | `mold.document.edit` |
| DELETE | `/molds/{moldId}/documents/{docId}` | `mold.document.edit` |
| POST | `/molds/{moldId}/documents/{docId}/versions` (multipart) → 202 | `mold.document.edit` |
| GET | `/molds/{moldId}/documents/{docId}/versions/{vId}/download` | `mold.document.view` |
| POST | `/molds/{moldId}/documents/{docId}/versions/{vId}/reprocess` | `mold.document.edit` |
| DELETE | `/molds/{moldId}/documents/{docId}/versions/{vId}` | `mold.document.edit` |

**Service mold-scoped (bảo mật):** mọi thao tác theo `{docId}` PHẢI verify `document.mold_id == {moldId}` (404 nếu không thuộc) — chống truy cập chéo khuôn / truy cập tài liệu chung qua route khuôn. `create`/`addVersion` set `mold_id = {moldId}`. Tái dùng `DocumentServiceImpl` (thêm các method/scope khuôn delegate logic hiện có) + `FileChecksumProcessor` (async, after-commit) + versioning (version hiện hành = max active).

## Frontend

**Tái dùng `features/documents` (#42) bằng cách tham số hóa `moldId?`** (hướng A đã chốt):
- `documentApi.ts`: mỗi hàm nhận `moldId?: number` → base path `moldId ? '/molds/'+moldId+'/documents' : '/documents'`.
- `useDocuments(moldId?)`, `useDocumentUpload` (methods nhận moldId?), query key kèm moldId (`['documents', moldId ?? 'global']`).
- `DocumentList`/`DocumentRow`/`DocumentFormModal`/`VersionUploadModal`: thêm prop `moldId?` và truyền xuống api/composable.
- Tạo `features/mold-detail/ui/DocsTab.vue` (hoặc trong mold-detail) dùng các component documents với `:mold-id="mold.moldId"`; gắn vào tab `docs` trong `MoldDetailPage` (`v-if="activeTab === 'docs'"`).
- Badge "bộ phận" = `category` (free-text, như #42). Tìm kiếm theo tên (client-side) trong tab.

## Lỗi & log
BE `ServiceException` envelope chuẩn (400/403/404/413); FE `getApiErrorMessage`. Log INFO MoldDocumentCreated/VersionUploaded/Deleted… kèm moldId.

## Test
- BE integration (H2, không mock processor): tạo tài liệu khuôn (202→READY thật) → list theo khuôn → upload version 2 → download bytes khớp → reprocess → xóa version (lùi hiện hành) → sửa metadata → xóa tài liệu → ext lạ 400.
- **RBAC `mold.document.*`**: user chỉ `mold.document.view` → POST/DELETE → 403; user `mold.document.edit` → 2xx.
- **Scope isolation**: tài liệu của khuôn A truy cập qua `/molds/{B}/documents/{docA}` → 404; thư viện chung `GET /documents` KHÔNG chứa tài liệu khuôn (và ngược lại).
- FE: typecheck 0 lỗi.

## Quyết định đã chốt (brainstorm)
1. Mô hình: thêm `mold_id` nullable vào `documents` (1 tài liệu thuộc 1 khuôn).
2. Quyền: namespace riêng `mold.document.*`, gồm **view + edit** (edit = mọi thao tác ghi).
3. FE: tham số hóa `features/documents` với `moldId?` để tái dùng (hướng A).
4. Thư viện chung (#42) scope `mold_id IS NULL`.
