# Master Data — bỏ cột `value`, danh mục chỉ chọn (read-only combobox)

> Tinh chỉnh thiết kế #46 (PR #47, **chưa merge**). Thay thế phần liên quan `value` + combobox tạo-mới trong spec gốc `2026-06-29-master-data-doc-category-design.md`. Amend thẳng branch `feat/master-data-doc-category`.

## Bối cảnh & vấn đề

#46 thiết kế `master_data(id, category_code, value, label, …)` với:
- `documents.category_id` FK → `master_data.id`.
- Combobox **tự tạo** danh mục khi gõ mới (`resolveOrCreate` keyed theo `value`).

Hai vấn đề phát sinh khi test thực tế:
1. **`value` thừa.** `documents` đã FK theo `id` → `id` định danh, `label` hiển thị. Hai cột text (`value` + `label`) mà người dùng chỉ điền một → nguồn gốc 2 bug (`SelectItem` value rỗng crash; combobox hiện value thay label).
2. **Tạo-mới khi đang soạn tài liệu** kéo theo `resolveOrCreate` + nhu cầu endpoint tạo danh mục dưới quyền ghi tài liệu — vướng RBAC (`route_permissions` map 1 route → đúng 1 permission, `RoutePermissionCoverageVerifier` fail-fast; không diễn đạt được "OR 2 quyền").

## Quyết định

1. **Bỏ cột `value`.** `master_data` còn `id · category_code · label · sort_order · active · audit · del_flag`. `id` = khóa định danh + lưu trữ; `label` = text người dùng nhập/hiển thị (gộp vai trò value+label cũ); `category_code` = loại danh mục, **do dev seed, người dùng không bao giờ gõ**. Cột `code` máy (ổn định, tham chiếu nơi khác) **để sau** — thêm `code` nullable khi (và nếu) một danh mục §3.8 thực sự cần; YAGNI ở đây.
2. **Danh mục chỉ tạo/sửa ở màn Master Data** (`master.manage`). Các màn dùng (form tài liệu chung + theo khuôn) **chỉ chọn** từ danh sách có sẵn — **bỏ tạo-mới tại chỗ**.
   - ⇒ **Bỏ hẳn** `resolveOrCreate`, `MasterDataInserter`, và mọi resolve trong DocumentService. Document chỉ lưu `categoryId`.
   - ⇒ Không cần endpoint tạo danh mục mới, không đụng RBAC OR.
3. **Combobox lưu/định danh bằng `id`, hiển thị `label`.** Bỏ `:create-item`. Document payload: `categoryId` thay cho `category` (string).

## Schema

```sql
master_data(
  id            BIGINT PK identity,
  category_code VARCHAR(50)  NOT NULL,
  label         VARCHAR(255) NOT NULL,
  sort_order    INT  NOT NULL DEFAULT 0,
  active        SMALLINT NOT NULL DEFAULT 1,
  created_by/at, updated_by/at,
  del_flag      SMALLINT NOT NULL DEFAULT 0
)
UNIQUE INDEX (category_code, label) WHERE del_flag = 0      -- thay (category_code, value)
INDEX (category_code) WHERE del_flag = 0
```

`documents.category_id BIGINT REFERENCES master_data(id)` — **giữ nguyên** (#46 đã có).

**Migration**: PR #47 chưa merge nên **sửa thẳng** `20260629120000_master_data_doc_category.sql` (không tạo migration mới):
- Bỏ cột `value` khỏi `CREATE TABLE`; `label` thành `NOT NULL`.
- Unique index theo `(category_code, label)`.
- Backfill: seed distinct `documents.category` (text cũ) vào `master_data(documentCategory, label=<text>)`; set `documents.category_id`; `DROP COLUMN category`.
- Seed `route_permissions`: giữ `/master-data/*` (master.manage) + `/document-categories` GET (document.view). **Không** thêm route POST nào.
- `@UNDO` round-trip đối xứng (khôi phục `documents.category` từ `label`).

Local: drop/recreate `master_data` + re-set `documents.category_id` qua migrate down→up.

## Backend

| File | Thay đổi |
|---|---|
| `entity/.../MasterData.java` + `MasterDataCriteria.java` + `MasterDataMapper.{java,xml}` | Regenerate **an toàn** (chỉ `documents` + `master_data`; xoá XML trước, restore config) → bỏ field `value`. Verify mỗi mapper đúng 1 `BaseResultMap`, `git diff --stat main` chỉ đụng `Document*`/`MasterData*`. |
| `dto/.../masterdata/response/MasterDataItem.java` | Bỏ `value`. Field: `id, categoryCode, label, sortOrder, active`. |
| `dto/.../masterdata/dxo/CreateMasterDataDxo.java` + `request/CreateMasterDataRequest.java` | `value` → `label` (NotBlank, max 255). Bỏ field value. |
| `dto/.../masterdata/dxo/UpdateMasterDataDxo.java` + `request/UpdateMasterDataRequest.java` | Bỏ `value`; còn `label, sortOrder, active`. |
| `business-interface/.../MasterDataService.java` | **Bỏ** `resolveOrCreate`. CRUD theo `label`. |
| `business-implementation/.../MasterDataServiceImpl.java` | Create/update/checkDuplicate theo `label` (trim); 409 khi trùng `(category_code, label)`. **Bỏ** `resolveOrCreate`. |
| `business-implementation/.../masterdata/MasterDataInserter.java` | **Xoá file** (chỉ phục vụ resolveOrCreate). |
| `dto/.../document/{request,dxo}/CreateDocumentRequest+Dxo`, `UpdateDocumentRequest+Dxo` | `category: String` → `categoryId: Long` (nullable). |
| `business-implementation/.../document/DocumentServiceImpl.java` | 4 chỗ `resolveOrCreate(...)` → `doc.setCategoryId(dxo.getCategoryId())`. **Validate**: nếu `categoryId != null` mà không phải `master_data` active `category_code='documentCategory'` → 400. `resolveCategoryValue` giữ (đổi đọc `label`). |
| `persistence/.../custom/CustomDocumentMapper.xml` | `mc.value AS category` → `mc.label AS category`; **thêm** `d.category_id AS categoryId`. ORDER BY `mc.label`. |
| `entity/.../projection/DocumentListRow.java` | Thêm `Long categoryId`. |
| `dto/.../document/response/DocumentView.java` | Thêm `categoryId` (từ row). |
| `dto/.../document/response/DocumentDetailResponse.java` + DocumentServiceImpl `get()` | Thêm `categoryId` vào `Detail` (để form sửa pre-select). |
| `DocumentController.java` `GET /document-categories` | Không đổi logic; response item nay `{id, label}` (bỏ value tự nhiên theo MasterDataItem). |

**RBAC**: không thêm/bớt route. `MoldDocumentController` dùng chung DocumentService → tự hưởng `categoryId`.

## Frontend

| File | Thay đổi |
|---|---|
| `features/master-data/api/masterDataApi.ts` | `MasterDataItem`: bỏ `value`, `label: string`. `DocumentCategoryOption {id:number, label:string}`. `fetchDocumentCategories` → `{id,label}[]` (lọc label rỗng). `Create/UpdateMasterDataBody`: `value`→`label`. |
| `features/documents/ui/CategoryCombobox.vue` | `modelValue: number \| null` (id). `UInputMenu value-key="id" label-key="label"`, **bỏ** `:create-item` + `@create`. Giữ `:ui="{content:'z-[60]'}"`. Emit `id`. |
| `features/documents/ui/DocumentFormModal.vue` | State category `categoryId: number \| null`; submit `categoryId`; sửa → pre-fill từ `detail.categoryId`. |
| `features/master-data/ui/MasterDataManager.vue` + `model/useMasterData.ts` | Bỏ cột/ô nhập `value`; `label` là field chỉnh sửa chính. |
| Document list/detail hiển thị | Vẫn dùng `category` (= label) — không đổi phần hiển thị. |

## Edge cases

- **Danh mục inactive/đã xoá nhưng tài liệu cũ còn trỏ tới**: list/detail vẫn LEFT JOIN `del_flag=0` → tài liệu trỏ danh mục đã xoá hiện `category=null`. Combobox (`GET /document-categories`) chỉ trả `active=1` → danh mục inactive không xuất hiện để chọn mới. Nếu sửa tài liệu đang gắn danh mục inactive: combobox không có option đó → hiện rỗng, người dùng chọn lại. Chấp nhận (minor).
- **`categoryId` không hợp lệ** (không tồn tại / sai category_code / inactive): BE trả 400 — chặn FK rác.

## Test

- `MasterDataControllerIntegrationTest`: CRUD theo `label`, 409 trùng `(category_code,label)`, RBAC `master.manage` (403), bỏ test resolveOrCreate.
- Document/MoldDocument category tests: tạo/sửa với `categoryId` hợp lệ → set đúng; `categoryId` null → null; `categoryId` rác → 400; list/detail trả `categoryId` + `category`(label).
- Full suite `application/api` xanh; FE typecheck 0 lỗi.

## Phạm vi

1 branch `feat/master-data-doc-category` (amend **PR #47**), không tách issue mới.
