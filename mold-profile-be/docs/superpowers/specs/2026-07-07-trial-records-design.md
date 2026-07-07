# Thử khuôn (NMD) — Slice 2: Kế hoạch + ghi nhận thử khuôn + đính kèm — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-07. Slice 2/4 của nghiệp vụ Thử khuôn (NMD). Fullstack LỚN (~15–18 task). Slice 1 (tab hóa modal) đã xong (PR #77).

## 0. Bối cảnh & nguồn nghiệp vụ

Nghiệp vụ **Nhóm khuôn mới** (Bộ phận khuôn) — nguồn: `nghiep_vu/Các nội dung công việc BD.pptx` (slide 1) + `nghiep_vu/Nhom_khuon_moi/` (file quản lý, file BC, tgian bảo trì, checksheet). Quy trình: nhận **kế hoạch chạy MP** + khuôn từ NMK/NMD → nhập **lịch kiểm tra** → kiểm tra theo **checksheet** + làm **báo cáo hiện trạng (ảnh NG)** → vòng **thử khuôn OK/NG** (NG→gửi NMK sửa→thử lại, loop T1/T2/T3) → OK → **bàn giao sang MP**.

**Phát hiện (đối chiếu với user):** dashboard block "Khuôn mới" (đúng kế hoạch / bị chậm / chart khuôn bị chậm / thử nhiều lần nhất) hiện placeholder — các số này phái sinh từ **ngày kế hoạch** (chưa có) + **bản ghi thử khuôn** (chưa có). → mở rộng lộ trình Thử khuôn từ 3 → 4 slice.

**Lộ trình 4 slice (chốt với user):**
1. **Slice 1 ✅** — tab hóa modal Sửa (`2026-07-07-trial-modal-tabs-design.md`, PR #77).
2. **Slice 2 (spec này)** — **kế hoạch (ngày) + ghi nhận thử khuôn + đính kèm ảnh/file inline**.
3. **Slice 3** — bàn giao → MP (chuyển stage `develop`→`handover`→`production`).
4. **Slice 4** — Dashboard KPI Khuôn mới (đúng kế hoạch/bị chậm + 2 chart), thay placeholder.

**Quyết định chốt (mức A — gọn):**
- Kế hoạch = **vài mốc ngày** (`plan_inspect_date`, `plan_mp_date`), suy "đúng kế hoạch/bị chậm" (không lưu trạng thái).
- Checksheet (~100 mục) + báo cáo hiện trạng chi tiết → **đính kèm dạng FILE**, KHÔNG số hóa.
- Ghi nhận thử khuôn **append-only** (không sửa/xóa event v1).
- Đính kèm **nhiều ảnh/file**, ảnh **xem inline** trên browser (tái dùng hạ tầng file CAD).
- KHÔNG thêm permission code mới — dùng lại `mold.view`/`mold.edit`.

## 1. Data model (Backend)

### 1.1 Cột kế hoạch trên `molds` (migration)
Thêm: `plan_inspect_date DATE` (hạn kiểm tra/đánh giá), `plan_mp_date DATE` (hạn bàn giao/chạy MP). Nhập/sửa qua create/update sẵn có. "Bị chậm" (suy ở slice 4) = `plan_mp_date < CURRENT_DATE AND stage <> 'production'`.

### 1.2 Bảng `mold_trials`
```
id            BIGINT IDENTITY PK
mold_id       BIGINT NOT NULL REFERENCES molds(mold_id)
seq           INT NOT NULL                       -- thứ tự event trong 1 khuôn (1,2,3…)
type          VARCHAR(20) NOT NULL               -- EMoldTrialType: receive|trial|send|fixed
result        VARCHAR(10)                         -- OK|NG (chỉ khi type=trial)
trial_no      INT                                 -- số lần thử T (chỉ khi type=trial; = số event type=trial trước đó + 1)
defects       TEXT                                -- list lỗi NG (mỗi dòng 1 lỗi), khi result=NG
place         VARCHAR(255)                        -- nơi sửa (khi type=send)
note          TEXT
event_date    DATE NOT NULL DEFAULT CURRENT_DATE
created_by/at, updated_by/at, del_flag SMALLINT NOT NULL DEFAULT 0
```
Index: `mold_trials_mold_idx ON (mold_id) WHERE del_flag=0`.

### 1.3 Đính kèm — tái dùng `files` (đã có từ CAD) + bảng nối
```
mold_trial_files
  trial_id  BIGINT NOT NULL REFERENCES mold_trials(id)
  file_id   BIGINT NOT NULL REFERENCES files(id)
  created_by/at, del_flag
  UNIQUE (trial_id, file_id) WHERE del_flag=0
```
File lưu qua `FileStorageService` (đường dẫn `mold_trial/{moldId}/{uuid}.ext`), whitelist ext ảnh (jpg/png/webp) + pdf + office. Upload **đồng bộ** (ảnh nhẹ, không cần 2 pha async như CAD). `files.content_type` lưu để serve inline.

### 1.4 Enum + activity
- `EMoldTrialType` (framework/enums): `RECEIVE("receive")`, `TRIAL("trial")`, `SEND("send")`, `FIXED("fixed")` + `isValid`.
- `EActivityEntityType` thêm `MOLD_TRIAL("MOLD_TRIAL")`. Service publish `MoldActivityEvent` khi ghi nhận (summary vd "Thử khuôn lần T2 — NG" / "Gửi nhà máy sửa") → tab Lịch sử thấy mốc.

## 2. Backend API

`endpoint.yml` block `mold.trial.*`. Path servletPath (không /api/v1). Seed route_permissions (migration prod + `data.sql` test).

| Method | Path | Quyền | Mô tả |
|---|---|---|---|
| GET | `/molds/{id}/trials` | `mold.view` | `MoldTrialListResponse` — list event (order `seq` ASC = cũ→mới) kèm `files[]` metadata. Batch lấy files theo tập trialId (`CustomMoldTrialFileMapper`, KHÔNG N+1) |
| POST | `/molds/{id}/trials` | `mold.edit` | **multipart/form-data**: `RecordTrialRequest` (type, result?, defects?, place?, note?, eventDate?) + `MultipartFile[] files`. Tạo event (service tính `seq` = max+1, `trial_no` = count(type=trial)+1 khi type=trial) + lưu file + link + publish activity. Trả event vừa tạo |
| GET | `/mold-trial-files/{fileId}` | `mold.view` | **stream bytes**: content-type theo `files.content_type`, `Content-Disposition: inline`. Service verify fileId thuộc 1 `mold_trial_files` active (chặn đọc file ngoài trial) |

- `RecordTrialRequest extends REQUEST` (`@ModelAttribute`, `consumes=MULTIPART_FORM_DATA`): jakarta validate `type @NotBlank` (+ service check ∈ enum), `result` bắt buộc khi type=trial (validate ở service/DXO). `moldId`/path set trước validate. Rule ext/size file ở service qua hằng `framework/constants`.
- create/update: `MoldCreateRequest`/`MoldUpdateRequest` + DXO thêm `planInspectDate`/`planMpDate` (BeanUtils map); `MoldResponse.MoldData` + list (nếu cần) trả 2 field.
- **KHÔNG** endpoint chuyển stage/bàn giao (slice 3).

**Artifact BE mới:** `EMoldTrialType`; entity `MoldTrial` (generate) + `mold_trials`/`mold_trial_files` migration; projection `MoldTrialFileRow{trialId, fileId, originalName, contentType}`; `CustomMoldTrialMapper`/`CustomMoldTrialFileMapper` + XML; `MoldTrialService`/impl; `MoldTrialController`; DTO `RecordTrialRequest`/`RecordTrialDxo`/`MoldTrialListResponse`; endpoint.yml + migration seed quyền + `EActivityEntityType.MOLD_TRIAL`.

## 3. Frontend

### 3.1 entities/trial + feature `mold-trial`
- `entities/trial/model/trial.ts`: `TrialType='receive'|'trial'|'send'|'fixed'`; `TrialResult='OK'|'NG'`; interface `MoldTrial { id, seq, type, result?, trialNo?, defects?, place?, note?, eventDate, createdBy, files: TrialFile[] }`; `TrialFile { fileId, originalName, contentType, isImage }`; label maps (`TRIAL_TYPE_LABEL`, badge color theo result).
- `features/mold-trial/`:
  - `api/moldTrialApi.ts`: `fetchTrials(moldId)`; `recordTrial(moldId, FormData)` (multipart); `fetchTrialFileBlob(fileId): Promise<Blob>` (GET `/mold-trial-files/{id}` responseType blob).
  - `model/useMoldTrials.ts`: `useQuery(['mold-trials', moldId])` + mutation `recordTrial` → invalidate `['mold-trials', moldId]` + `['mold-activities', moldId]`.
  - `ui/MoldTrialTab.vue`, `ui/TrialRecordModal.vue`, `ui/TrialTimeline.vue`, `ui/TrialFileThumb.vue`.

### 3.2 `MoldTrialTab.vue` (props `moldId`, `stage`)
- **Toolbar 4 nút** (`AppButton`): "＋ Nhận bàn giao từ nhà máy" (receive) · "＋ Ghi nhận thử khuôn (OK/NG)" (trial) · "＋ Gửi nhà máy sửa" (send) · "＋ Nhà máy sửa xong" (fixed). Mỗi nút mở `TrialRecordModal` với `type` tương ứng. **Chỉ hiện khi `stage==='develop' || stage==='handover'`**; khác → chỉ xem.
- `TrialTimeline` bên dưới.

### 3.3 `TrialRecordModal.vue` (ModalShell lồng)
- Field theo `type`: `result` (AppSelect OK/NG) + `defects` (textarea, mỗi dòng 1 lỗi) **chỉ khi type=trial**; `place` (AppInput) **chỉ khi type=send**; `note` (textarea) luôn; `eventDate` (date, mặc định hôm nay).
- **Upload nhiều file:** `<input type=file multiple accept=image/*,.pdf,...>` → gom `File[]` local, **preview thumbnail client-side** (ảnh dùng `URL.createObjectURL`), bỏ được từng cái. Submit: build `FormData` (fields + files[]) → `recordTrial`. Loading + lỗi toast. Đóng + invalidate khi xong.

### 3.4 `TrialTimeline.vue` (props `trials`, `loading`)
- Mỗi event (cũ→mới): dòng tiêu đề = (type=trial → **T{trialNo}**) + `TRIAL_TYPE_LABEL[type]` + **badge kết quả** (OK xanh `#27ae60` / NG đỏ `#c0392b`) + `eventDate` + `createdBy`; body = `defects` (list), `place`, `note`; **đính kèm** = grid `TrialFileThumb` (ảnh) + chip tải (file khác).

### 3.5 `TrialFileThumb.vue` (props `file: TrialFile`) — xem ảnh inline auth
- Nếu `isImage`: on mount `fetchTrialFileBlob(fileId)` → `URL.createObjectURL` → `<img>` thumbnail; **revoke on unmount**. Click → **lightbox** (overlay xem lớn, cùng blob). Lỗi → icon "ảnh lỗi".
- Nếu không phải ảnh: chip tên file, click tải (fetch blob → download).

### 3.6 Kế hoạch (ngày) trong form + gate stage
- `moldSchema` + `emptyMoldForm` + `mapMoldToForm`: thêm `planInspectDate`/`planMpDate` (optText/date). `MoldFormModal` tab Thông tin thêm khu "Kế hoạch" (2 date field).
- `MoldFormModal` thêm prop optional **`stage?`** (additive); `MoldListPage.openEdit` truyền `detail.stage`. Tab thử khuôn nhận `stage` → gate 4 nút. Thay placeholder tab trial bằng `<MoldTrialTab :mold-id="moldId" :stage="stage" />`.

## 4. Testing

- **BE integration (H2):** record trial (multipart) → seq/trial_no đúng (2 trial → T1,T2; receive/send không tăng), NG lưu defects, nhiều file link; list trả kèm files (không N+1); GET file → bytes + content-type + inline + verify thuộc trial (403/404 file ngoài); create/update lưu plan dates; activity_log MOLD_TRIAL ghi; RBAC (POST mold.edit, GET mold.view → 403); validate type/result (400).
- **FE (vitest):** `useMoldTrials`/api unwrap; `TrialRecordModal` field theo type + preview multi-file add/remove; `TrialTimeline` T{n}+badge+defects+thumb; `MoldTrialTab` 4 nút gate stage; `TrialFileThumb` fetch blob (mock httpClient)→objectURL; `moldSchema` plan dates. `typecheck`+`build`.

## 5. Ngoài phạm vi (→ slice khác)
Bàn giao→MP chuyển stage (slice 3); Dashboard KPI Khuôn mới (slice 4); số hóa checksheet 100 mục/báo cáo hiện trạng (chỉ đính kèm file); sửa/xóa event (append-only); upload 2 pha async (dùng đồng bộ); field NMK/nhà làm khuôn (cân nhắc slice sau nếu cần).

## Đọc lại
Prototype luồng: `mold-profile-fe/design/mold-profile.html` (tab trial: 4 nút, T1/T2/T3, OK/NG, issues[], place). Nguồn nghiệp vụ: `nghiep_vu/` (đã trích). Hạ tầng file tái dùng: `FileStorageService` + bảng `files` (CAD upload, `mold-profile-be/CLAUDE.md` mục file storage). Modal đã tab hóa: `MoldFormModal.vue` (tab `trial` placeholder cần thay).
