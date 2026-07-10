# Bàn giao khuôn mới → Khuôn MP (Mold Handover) — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-10.
> **Tiên quyết cho #58 (Sửa chữa).** Nền: main `658e908` (trial conditions + milestone on-time đã xong).

## 0. Bối cảnh & mục tiêu
Khuôn ở nhóm **Khuôn mới** (`stage='develop'`) khi hoàn tất phát triển → bấm **"Bàn giao"**: ghi nhận **hồ sơ bàn giao** (ngày/người nhận/ghi chú/đính kèm) và chuyển `stage` sang `production` → khuôn sang nhóm **Khuôn MP**. Một chiều, 1 lần/khuôn.

## 1. Quyết định thiết kế (đã chốt với user)
| # | Quyết định |
|---|---|
| Luồng stage | **develop → production trực tiếp** (bỏ qua `handover` stage) |
| Hồ sơ | Ngày bàn giao + **người nhận** (free-text) + ghi chú + **đính kèm nhiều file**; 1 bản ghi/khuôn |
| Nút | Trong **tab "Thử khuôn (NMD)"** của modal Sửa, cạnh 4 nút ghi nhận; chỉ hiện khi `stage='develop'` |
| Điều kiện | Bàn giao **bất kỳ lúc nào khi develop** (KHÔNG bắt buộc mốc/thử xong); chặn nếu đã production |
| Chiều | **Một chiều** — bàn giao xong không hoàn tác qua UI |

## 2. Data model
### 2.1 `mold_handovers`
```
id            BIGINT PK identity
mold_id       BIGINT NOT NULL FK molds(mold_id)
handover_date DATE NOT NULL
receiver      VARCHAR(255)          -- người nhận (free-text)
note          TEXT
audit (created_by/at, updated_by/at) + del_flag SMALLINT
```
Unique 1 bản ghi active/khuôn: index `mold_handovers_mold_uidx (mold_id) WHERE del_flag=0` (partial unique — prod; H2 test không cần unique). Service cũng chặn tạo trùng (stage đã production).

### 2.2 `mold_handover_files` (nối, tái dùng `files`)
```
id          BIGINT PK identity
handover_id BIGINT NOT NULL FK mold_handovers(id)
file_id     BIGINT NOT NULL FK files(id)
audit + del_flag
```
Upload **SYNC** (như trial/condition): validate ext/size TOÀN BỘ trước bằng `framework/constants/TrialFile`, path `mold_handover/{moldId}/{uuid}.ext`, `files.status=STORED`, cùng transaction. Serve inline `GET /mold-handover-files/{fileId}` (`mold.view`, verify thuộc `mold_handover_files`).

## 3. API
### 3.1 `POST /molds/{id}/handover` (`mold.edit`, multipart)
REQUEST `HandoverRequest` (@ModelAttribute): `handoverDate` (Date, `@DateTimeFormat("yyyy-MM-dd")`, mặc định BE = hôm nay nếu null), `receiver` (String), `note` (String), `files` (MultipartFile[]). Path `{moldId}` set vào request trước validate. Flow REQUEST→DXO→service.
Service `MoldHandoverServiceImpl.handover(dxo)`:
1. `ensureMoldExists(moldId)` → 404. Load mold; nếu `stage != 'develop'` → `ServiceException(409, "Khuôn không ở trạng thái chờ bàn giao")` (đã bàn giao/không phải khuôn mới).
2. Validate file ext/size (`TrialFile`) toàn bộ trước.
3. Insert `mold_handovers` (mold_id, handover_date, receiver, note) → store files + link `mold_handover_files`.
4. **Update `molds.stage='production'`** (`MoldMapper.updateByPrimaryKeySelective`).
5. Publish `MoldActivityEvent.forMold(...)` (action UPDATE, detail: `{stage: develop→production, handover: true}` qua `MoldDiff`/`JsonUtil`).
6. Trả `HandoverResponse` (bản ghi + files).

### 3.2 `GET /molds/{id}/handover` (`mold.view`)
Trả `HandoverResponse` (`{id, handoverDate, receiver, note, files:[{fileId,originalName,contentType,isImage}]}`) nếu có; 200 với `data:null` (hoặc 404) nếu khuôn chưa bàn giao. **Chọn:** trả `data:null` (FE dễ ẩn/hiện).

### 3.3 Serve file — `GET /mold-handover-files/{fileId}` (`mold.view`, inline)
Mirror serve trial-cond-file: verify file thuộc `mold_handover_files` active → `ContentDisposition.inline`.

### 3.4 Seed route (migration)
3 route: `POST /molds/{id}/handover`→mold.edit, `GET /molds/{id}/handover`→mold.view, `GET /mold-handover-files/{fileId}`→mold.view. Prod `WHERE NOT EXISTS`; test `data.sql` (perm 4=view, 6=edit).

## 4. Frontend
### 4.1 `MoldTrialTab` — nút Bàn giao
- Thêm nút **"Bàn giao"** (variant nổi bật, vd primary) cạnh 4 nút ghi nhận; **`v-if="stage === 'develop'`** (khuôn mới chưa bàn giao). Click → mở `HandoverModal`.
- Sau bàn giao: `stage` prop từ parent chưa đổi realtime (modal Sửa) → invalidate `['molds']` (list) + đóng modal Sửa hoặc refetch; nút ẩn khi mở lại (stage=production).

### 4.2 `HandoverModal` (feature `mold-handover` hoặc trong `mold-trial`)
- Fields: **Ngày bàn giao** (`AppInput type=date`, mặc định hôm nay) · **Người nhận** (`AppInput` text) · **Ghi chú** (textarea) · **Đính kèm** (nút chọn tệp có icon `upload_file` + preview thumbnail, như refine). Nút "Bàn giao" (submit) + "Hủy".
- `onSubmit`: build FormData (`handoverDate`, `receiver`, `note`, `files[]`) → `POST /molds/{id}/handover` → onSuccess: toast "Đã bàn giao khuôn", invalidate `['molds']`/`['mold-trials',id]`, đóng modal.

### 4.3 Hiển thị sau bàn giao
- `MoldTrialTab` gọi `useMoldHandover(moldId)` (GET); nếu có bản ghi → hiện **thẻ "Đã bàn giao"** (ngày · người nhận · ghi chú · thumbnail file) phía trên/dưới timeline; ẩn các nút ghi nhận + Bàn giao (stage=production nên đã ẩn theo gate cũ).

### 4.4 api/model
- `moldHandoverApi.ts`: `fetchHandover(moldId)`, `postHandover(moldId, FormData)`, `fetchHandoverFileBlob(fileId)`.
- `useMoldHandover(moldId)` (TanStack, key `['mold-handover', moldId]`) + mutation.
- `entities/mold` (hoặc `entities/handover`): type `MoldHandover{id, handoverDate, receiver, note, files:TrialFile[]}`.

## 5. Chẻ slice (cho writing-plans)
1 slice (~4 task):
1. **BE model**: 2 bảng + generate + seed route + test schema.
2. **BE handover**: `POST /handover` (record + stage→production + activity log + validate) + `GET /handover` + serve file + test.
3. **FE**: `HandoverModal` + api/model + nút Bàn giao trong `MoldTrialTab` + invalidate + test.
4. **FE**: thẻ "Đã bàn giao" hiển thị + verify cuối.

## 6. Testing
- **BE**: handover khi develop → tạo bản ghi + stage='production' + activity log; handover khi đã production → 409; file lưu + serve inline (verify thuộc handover); GET trả bản ghi/null; RBAC. H2-safe.
- **FE**: nút Bàn giao chỉ hiện khi develop; HandoverModal submit build FormData đúng; sau submit invalidate; thẻ "Đã bàn giao" render khi có dữ liệu.

## 7. Ngoài phạm vi
- Hoàn tác bàn giao (một chiều). Người nhận = user picker (v1 free-text). Bắt buộc điều kiện (mốc/thử xong) trước bàn giao. Bàn giao nhiều lần/khuôn. Dùng stage `handover` trung gian.

## 8. File đụng tới (dự kiến)
**BE:** migration (2 bảng + seed route) · generatorConfig (+2 table) + generate · `entity/projection` (handover view/file) · `dto/.../mold/handover/{request,dxo,response}` · `business/.../mold/MoldHandoverService`+impl · `persistence/.../dao/custom/CustomMoldHandoverMapper.{java,xml}` · `application/api/.../controller/mold/MoldHandoverController` · `endpoint.yml` · test schema/data + `MoldHandoverControllerIntegrationTest`.
**FE:** `features/mold-handover` (api `moldHandoverApi`, model `useMoldHandover`, ui `HandoverModal`, `HandoverCard`) · `entities/mold` hoặc `entities/handover` (+MoldHandover) · `features/mold-trial/ui/MoldTrialTab.vue` (nút + thẻ).
