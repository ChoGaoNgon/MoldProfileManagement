# Ghi nhận hiện trạng thử khuôn (Trial Conditions) — Design

> Trạng thái: **spec** (chờ user duyệt → writing-plans). Ngày: 2026-07-08.

## 0. Bối cảnh & mục tiêu

Trong tab **"Thử khuôn (NMD)"** (modal ghi nhận thử `TrialRecordModal`), thêm mục **"Ghi nhận hiện trạng"** — bảng động ghi từng hạng mục lỗi/hiện trạng phát hiện khi thử khuôn, với cột: **STT | Hạng mục | Mô tả thực tế | Hình ảnh/tài liệu | Mã lỗi | Nguyên nhân | Tình hình giải quyết (checkbox)**. Thêm dòng không giới hạn. Đặt ngay dưới "Ứng với mốc". Checkbox "đã giải quyết" mặc định chưa xong, tick về sau khi đã xử lý.

**Bổ sung** cho luồng thử khuôn slice 2 (`mold_trials` + `mold_trial_files`) — KHÔNG thay thế "Các lỗi NG" (free-text) và "Ảnh/file đính kèm" chung sẵn có (giữ cả hai).

## 1. Quyết định thiết kế (đã chốt với user)

| # | Quyết định |
|---|---|
| Phạm vi | Hiện trạng **thuộc từng lần ghi nhận thử** (gắn `trial_id`) — KHÔNG mold-level |
| Trùng lặp | **Giữ cả** "Các lỗi NG" + file chung; thêm bảng hiện trạng riêng bên dưới |
| Ảnh per-dòng | **Nhiều ảnh/dòng, đính kèm lúc ghi nhận** |
| Resolve | Checkbox "Tình hình giải quyết" default chưa xong; **toggle sau ở timeline** qua PATCH |
| Hạng mục | Free text (không danh mục cố định) |
| Hiển thị bảng | Cho MỌI loại ghi nhận (receive/trial/send/fixed) |

## 2. Data model

### 2.1 Bảng `mold_trial_conditions`
```
id          BIGINT PK identity
trial_id    BIGINT NOT NULL FK mold_trials(id)
seq         INT NOT NULL              -- STT (thứ tự dòng)
category    VARCHAR(255)              -- Hạng mục
description TEXT                      -- Mô tả thực tế
error_code  VARCHAR(100)             -- Mã lỗi
cause       TEXT                      -- Nguyên nhân
resolved    SMALLINT NOT NULL DEFAULT 0  -- Tình hình giải quyết (0=chưa, 1=đã)
audit (created_by/at, updated_by/at) + del_flag SMALLINT
```
Index `mold_trial_conditions_trial_idx (trial_id) WHERE del_flag=0`.

### 2.2 Bảng nối `mold_trial_condition_files`
```
id           BIGINT PK identity
condition_id BIGINT NOT NULL FK mold_trial_conditions(id)
file_id      BIGINT NOT NULL FK files(id)
audit + del_flag
```
Index `(condition_id) WHERE del_flag=0`. **Tái dùng bảng `files`** (như `mold_trial_files`); path lưu `mold_trial_cond/{trialId}/{uuid}.ext`, upload SYNC (như trial file), whitelist ext/size dùng `framework/constants/TrialFile`.

## 3. API

### 3.1 Ghi nhận thử — mở rộng `POST /molds/{id}/trials` (multipart)
`RecordTrialRequest` thêm 2 field:
- `conditions` (String — **JSON** `[{category, description, errorCode, cause, fileCount}]`, phần text + số file mỗi dòng; parse ở service qua `ObjectMapper`).
- `conditionFiles` (`MultipartFile[]` — **tất cả file các dòng gộp phẳng theo thứ tự dòng**).

Service `record()` (sau khi tạo trial + xử lý file chung):
1. Nếu `conditions` không rỗng: parse JSON → list `ConditionInput{category, description, errorCode, cause, fileCount}`.
2. Validate tổng `fileCount` = độ dài `conditionFiles` (400 nếu lệch). Validate mỗi file ext/size (`TrialFile`).
3. Với mỗi dòng: insert `mold_trial_conditions` (trial_id, seq=index, các field text, resolved=0) → lấy N=`fileCount` file kế tiếp từ `conditionFiles` → store + insert `files` + link `mold_trial_condition_files`.
4. Trả `TrialData` kèm `conditions[]` (mỗi condition có `files[]`).

> Multipart: FE gửi `conditions` (1 field text JSON) + nhiều part cùng key `conditionFiles`. Bind qua `@ModelAttribute` (`MultipartFile[]` + String) — KHÔNG cần truy cập raw request. Chia file theo `fileCount` tuần tự.

### 3.2 Toggle resolved — `PATCH /mold-trial-conditions/{conditionId}` (`mold.edit`)
Body `{ "resolved": true/false }`. Verify condition thuộc trial hợp lệ (active). Set `resolved`. Trả condition sau cập nhật. Route seed servletPath `/mold-trial-conditions/{conditionId}` PATCH → mold.edit.

### 3.3 Response
- `MoldTrialListResponse.TrialData` thêm `conditions: List<ConditionData>`; `ConditionData{ id, seq, category, description, errorCode, cause, resolved(boolean), files: List<TrialFileData> }` (tái dùng `TrialFileData` của trial file — `{fileId, originalName, contentType, isImage}`).
- `GET /molds/{id}/trials` (list) trả conditions kèm files (batch theo tập trialId/conditionId, KHÔNG N+1 — custom mapper).
- Serve ảnh condition: **tái dùng** `GET /mold-trial-files/{fileId}` hiện có? → KHÔNG: file condition không nằm `mold_trial_files`. Thêm endpoint serve `GET /mold-trial-cond-files/{fileId}` (`mold.view`, inline, verify file thuộc `mold_trial_condition_files`) — HOẶC mở rộng verify của `/mold-trial-files` sang cả 2 bảng nối. **Chọn:** endpoint riêng `/mold-trial-cond-files/{fileId}` (rõ ràng, không đụng logic serve cũ).

## 4. Frontend

### 4.1 Ghi nhận — `TrialRecordModal` (feature `mold-trial`)
- Section mới **"Ghi nhận hiện trạng"** dưới block "Ứng với mốc". Component `ConditionEditor.vue` (editor bảng động): state `conditions: ConditionRow[]` (`{category, description, errorCode, cause, files: File[]}`); nút **"＋ Thêm hiện trạng"** thêm dòng; mỗi dòng: STT (index+1) + input Hạng mục/Mã lỗi + textarea Mô tả/Nguyên nhân + multi-file (preview thumbnail như modal) + nút xóa dòng.
- `onSubmit`: build `conditions` JSON `[{category, description, errorCode, cause, fileCount}]` + append tất cả `files` các dòng phẳng vào `conditionFiles` (theo thứ tự dòng) vào cùng FormData `recordTrial`.

### 4.2 Timeline — `TrialTimeline` (feature `mold-trial`)
- Mỗi trial event hiển thị bảng hiện trạng của nó (từ `t.conditions`): cột STT/Hạng mục/Mô tả/ảnh (thumbnail `TrialFileThumb`)/Mã lỗi/Nguyên nhân + **checkbox "đã giải quyết"** (`AppCheckbox`), default theo `resolved`.
- Tick checkbox → gọi `patchConditionResolved(conditionId, resolved)` (api) → invalidate `['mold-trials', moldId]`. Component `ConditionTable.vue` (read-only + checkbox toggle).

### 4.3 api/model
- `moldTrialApi.ts` thêm `patchConditionResolved(conditionId, resolved): Promise<void>` (PATCH), `fetchTrialCondFileBlob(fileId)` (serve ảnh condition — mirror `fetchTrialFileBlob`).
- `useMoldTrials` mutation resolve → invalidate `['mold-trials', moldId]`.
- `entities/trial` thêm type `TrialCondition{ id, seq, category, description, errorCode, cause, resolved, files: TrialFile[] }`; `MoldTrial` thêm `conditions: TrialCondition[]`.

## 5. Chẻ slice (cho writing-plans)

Feature lớn → plan chẻ 3 slice:
1. **S1 — Model + ghi nhận + hiển thị**: 2 bảng + generate; mở rộng `record()` (conditions JSON + conditionFiles) + serve endpoint; `ConditionEditor` trong modal + hiển thị bảng (read-only) trong timeline. Demo: ghi nhận thử kèm hiện trạng + ảnh, xem lại.
2. **S2 — Resolve toggle**: `PATCH /mold-trial-conditions/{id}` + checkbox toggle ở timeline. Demo: tick "đã giải quyết".
(Hoặc gộp 2 slice nếu nhẹ — quyết ở plan.)

## 6. Testing

- **BE**: record kèm conditions (JSON + conditionFiles chia đúng theo fileCount) → tạo condition + link file; validate fileCount lệch → 400; serve ảnh condition inline + verify thuộc condition (404 file ngoài); PATCH resolved → cập nhật; list trả conditions+files không N+1; RBAC. H2-safe.
- **FE**: `ConditionEditor` thêm/xóa dòng + build FormData (conditions JSON + conditionFiles phẳng đúng thứ tự/fileCount); `ConditionTable` render + checkbox toggle gọi PATCH; api unwrap.

## 7. Ngoài phạm vi / tương lai

- Sửa/xóa dòng hiện trạng đã ghi (v1: append-only như trial; chỉ toggle resolved). Sửa nội dung → slice sau nếu cần.
- Danh mục "Hạng mục" cố định (v1 free text).
- Xuất báo cáo hiện trạng; lọc theo resolved.
- Gắn hiện trạng với mốc (`milestone_id`) — v1 chỉ gắn trial.

## 8. File đụng tới (dự kiến)

**BE:** migration (2 bảng + seed route) · generatorConfig (+2 table) + generate · `entity/projection` (condition view/batch) · `CustomMoldTrialMapper`/`Custom*` (batch conditions+files) · `dto/.../mold/trial` (RecordTrialRequest+conditions/conditionFiles, ConditionData, ResolveConditionRequest) · `MoldTrialServiceImpl` (parse+store conditions) + `MoldTrialConditionController` (PATCH + serve) · `MoldTrialListResponse.TrialData` (+conditions) · `endpoint.yml` · test schema/data.
**FE:** `entities/trial` (+TrialCondition) · `features/mold-trial` (`ui/ConditionEditor.vue`, `ui/ConditionTable.vue`, api `patchConditionResolved`/`fetchTrialCondFileBlob`, `TrialRecordModal`(+section), `TrialTimeline`(+bảng), `useMoldTrials`(invalidate)).
