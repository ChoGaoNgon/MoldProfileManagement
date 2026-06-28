# Thư viện Tài liệu (Documents) — Thiết kế

> **Trạng thái:** spec đã chốt qua brainstorm 2026-06-28. Kéo sớm 1 phần của P6 (Tài liệu/version), độc lập nghiệp vụ khuôn.
> **Nguồn:** CONTEXT §2 (#4 Tài liệu), §3.5 (thư viện chung), §3.8 (#11 docType), §4.2 (RBAC Tài liệu).

## Mục tiêu

Màn hình **Thư viện tài liệu chung** (route `documents`): quản lý tài liệu (PDF/Office/DWG…) có **versioning đầy đủ** — mỗi tài liệu nhiều phiên bản, upload version mới, xem lịch sử, đánh dấu hiện hành. Upload **bất đồng bộ 2 pha** (file tới ~200MB) tái dùng hạ tầng #30.

**KHÔNG thuộc phạm vi issue này** (để issue/giai đoạn sau): tab Tài liệu *theo từng khuôn* (CONTEXT Tab 6), Master Data cho category (P1a), tích hợp tài liệu vào form tạo khuôn.

## Phạm vi (đã chốt)

- Thư viện **chung** + **versioning đầy đủ**.
- **CRUD đầy đủ**: list, tạo tài liệu, sửa metadata (tên/category), xóa tài liệu, upload version mới, tải về (current + version cũ), xóa 1 version.
- **Category linh hoạt** (free-text + gợi ý), danh sách **nhóm theo category**. (Chưa dùng Master Data.)

## Kiến trúc dữ liệu

Tái dùng bảng `files` + `FileStorageService` (#30). Thêm 2 bảng:

### `documents` — tài liệu logic
| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | PK, identity | |
| `name` | VARCHAR(255) | NOT NULL | Tên tài liệu |
| `category` | VARCHAR(100) | null | Nhóm hiển thị (free-text, vd "NMD", "Bảo trì") |
| audit + `del_flag` | | | quy ước chung |

### `document_versions` — phiên bản
| Cột | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | BIGINT | PK, identity | |
| `document_id` | BIGINT | NOT NULL, FK → `documents(id)` | |
| `file_id` | BIGINT | NOT NULL, FK → `files(id)` | Trỏ file thật (storage_path/ext/size/status/checksum) |
| `version_no` | INT | NOT NULL | Số phiên bản (1,2,3…) |
| `note` | TEXT | null | Ghi chú phiên bản |
| audit + `del_flag` | | | quy ước chung |

**Index:** `document_versions(document_id) WHERE del_flag=0`.

- **Version hiện hành = `version_no` lớn nhất trong các version active** (không dùng cờ `is_current` → xóa version hiện hành tự lùi về version trước).
- `version_no` của version mới = `max(version_no active) + 1` (tính trong transaction tạo).
- `docType` hiển thị suy từ `files.ext` (đã lưu HOA ở #30), không lưu trùng.
- File vật lý: `documents/{documentId}/{uuid}.{ext}` qua `FileStorageService` (chống path-traversal).

## Upload 2 pha (tái dùng #30)

Giống CAD: **pha 1** (đồng bộ, `@Transactional`) validate ext (whitelist) + size ≤200MB → stream ra đĩa → tạo `files(STORED)` + (với version) tạo `document_versions` → trả ngay. **Pha 2** (`@Async`) PROCESSING → SHA-256 → READY/FAILED. Pha 2 kích hoạt **sau khi commit** (`TransactionSynchronization.afterCommit`) để thread async thấy row.

**Khái quát hóa processor:** đổi tên/di chuyển `CadUploadProcessor` (#30) → processor checksum dùng chung (vd `business/service/impl/file/FileChecksumProcessor`) và cho cả CAD lẫn Documents dùng. Blast radius: `CadFileServiceImpl` + `CadFileControllerIntegrationTest` tham chiếu bean này (cập nhật import/tên). Logic giữ nguyên.

Whitelist ext tài liệu: `pdf, doc, docx, xls, xlsx, dwg` (hằng số `framework/constants`, tách khỏi `CadFile`). Giới hạn ≤200MB (multipart limit hiện ~210MB đủ).

## API (servletPath, không prefix `/api/v1`)

| Method | Path | Quyền | Ghi chú |
|---|---|---|---|
| GET | `/documents` | `document.view` | List tài liệu + version hiện hành (cho nhóm theo category) |
| POST | `/documents` | `document.create` | multipart `{name, category, file}` → tạo doc + version 1 (202) |
| GET | `/documents/{id}` | `document.view` | Chi tiết + danh sách version (lịch sử) |
| PUT | `/documents/{id}` | `document.create` | Sửa `{name, category}` |
| DELETE | `/documents/{id}` | `document.delete` | Xóa mềm tài liệu (+ các version + link) |
| POST | `/documents/{id}/versions` | `document.upload` | multipart `{file, note}` → version mới (202) |
| GET | `/documents/{id}/versions/{vId}/download` | `document.view` | Tải file của 1 version (Content-Disposition UTF-8) |
| POST | `/documents/{id}/versions/{vId}/reprocess` | `document.upload` | Chạy lại pha 2 (checksum) trên file đã lưu — KHÔNG re-upload (cho nút Retry khi FAILED) |
| DELETE | `/documents/{id}/versions/{vId}` | `document.delete` | Xóa mềm 1 version |

- Tài liệu/version không tồn tại → 404; ext ngoài whitelist → 400; >200MB → 413; viewer thao tác ghi → 403.
- **Quyền mới `document.delete`**: seed vào `permissions` (category "Tài liệu") + gán cho role phù hợp (ADMIN; test role MOLD_ADMIN). Migration seed.

## Frontend (route `documents`)

`pages/DocumentsPage.vue` + feature `features/documents` (Feature-Sliced):
- **Thanh công cụ:** input tìm kiếm (lọc theo tên, client-side) + nút "＋ Thêm tài liệu" (modal: tên, category với gợi ý, chọn file → upload).
- **Danh sách nhóm theo category:** mỗi tài liệu 1 hàng/thẻ: badge loại file (theo ext, màu), tên, version hiện hành (vN · ngày · người upload), trạng thái version mới nhất (PROCESSING/READY/FAILED badge), nút **Tải lên version** (modal: file + note), **Lịch sử (N)** (expand: bảng vN/ngày/ghi chú/người/dung lượng/tag Hiện hành + nút tải + xóa version), nút **Sửa** (metadata), **Xóa** (tài liệu, có popup xác nhận).
- **Upload UX:** thanh % (`onUploadProgress`) + **poll 1s** trạng thái version tới READY/FAILED (tái dùng pattern `useCadUpload`), badge trạng thái, **nút Retry khi FAILED** (gọi reprocess version rồi poll lại).
- Tải file **kèm Bearer** qua `httpClient` blob (như CAD). Ẩn nút ghi/xóa theo quyền (`document.upload/create/delete`).
- Component: `documentsApi`, `useDocuments` (list), `useDocumentUpload` (state machine upload+poll), `DocumentList.vue` (nhóm), `DocumentRow.vue` (+ lịch sử), `DocumentFormModal.vue` (tạo/sửa), `VersionUploadModal.vue`.

## Lỗi & log

- BE: `ServiceException` + envelope chuẩn (400/403/404/409/413); FE dùng `getApiErrorMessage` hiển thị message BE rõ ràng. Log INFO business event (DocumentCreated/VersionUploaded/DocumentDeleted…).

## Test

- BE integration (H2, không mock processor): tạo tài liệu+version (202, READY sau poll) → list (version hiện hành đúng) → upload version 2 (hiện hành=v2) → download bytes khớp → reprocess version → READY lại → xóa version 2 (hiện hành lùi v1) → sửa metadata → xóa tài liệu (list rỗng) → ext lạ 400 → viewer 403 → not-found 404. Quyền `document.delete` enforce đúng.
- FE: typecheck 0 lỗi; (tùy) unit cho state machine upload.

## Quyết định đã chốt (brainstorm)

1. Phạm vi: thư viện chung + versioning đầy đủ (không tab-theo-khuôn).
2. Category: linh hoạt (free-text + gợi ý), nhóm theo category.
3. Thao tác: CRUD đầy đủ (xóa tài liệu, xóa version, sửa metadata).
4. Quyền: **tạo `document.delete` riêng** (tách khỏi create).
5. Upload: **async 2 pha** như CAD (file ≤200MB) + **nút Retry khi FAILED** (endpoint reprocess version).
