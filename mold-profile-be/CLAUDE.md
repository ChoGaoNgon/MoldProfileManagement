# CLAUDE.md

Hướng dẫn cho AI/agent (và dev mới) làm việc trong repo này. Đọc kỹ trước khi sửa code.

## Tổng quan

Đây là **backend của ToolingHub (Quản lý vận hành khuôn, HTMP)**, khởi tạo từ template `point-management-sys` — **Spring Boot 3 multi-module** (groupId `vn.htmp.moldprofile`). Kiến trúc multi-module, các module giao tiếp qua interface, quản lý version tập trung ở root `pom.xml`.

> **Redesign 2026-07-06:** sản phẩm đổi trọng tâm sang **vận hành khuôn** (bảo dưỡng, sửa chữa, vị trí, thống kê NG) theo blueprint [`docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md`](docs/superpowers/specs/2026-07-06-toolinghub-redesign-blueprint.md), theo dõi qua **EPIC GitHub #55 (5 slice #56–#60) — HOÀN TẤT**. **Backend giữ nguyên gần như toàn bộ** các domain đã có (RBAC, `Mold`, CAD, tài liệu, activity log, master data — chi tiết dưới đây); chỉ **UI** làm lại theo EPIC #55, nghiệp vụ thử khuôn/bàn giao/shot cũ không còn (xem [`CONTEXT.md`](../CONTEXT.md) root repo). Roadmap mới: [`docs/ROADMAP.md`](../docs/ROADMAP.md) root repo.

> **Lưu ý:** ngoài nền RBAC (`User`/`Permission`/`RoutePermission`), **domain khuôn (EPIC P1b) đã xong**: entity `Mold` + CRUD khuôn (`/molds`) + sản phẩm khuôn (`/molds/{id}/products`, `/overview`) + **upload CAD 2 pha** (`/molds/{id}/cad-files`, `/cad-files/{id}`) + **nhật ký hoạt động** (`activity_log` + đọc `/molds/{id}/activities`) + **thư viện tài liệu** (`documents`/`document_versions` versioning, route `/documents` chung + **tab Tài liệu theo khuôn** `/molds/{id}/documents` qua `documents.mold_id` + quyền `mold.document.*`, kéo sớm từ P6) + **Master Data** (`master_data` generic theo `category_code`, hiện `documentCategory` cho category tài liệu; `documents.category`→FK `category_id`; CRUD `/master-data/{categoryCode}` quyền `master.manage`, màn route `master`) — xem [`docs/DATABASE.md`](docs/DATABASE.md). Các domain này **sống nhưng tạm chưa có UI** sau redesign (xem [`CONTEXT.md` §8](../CONTEXT.md)); nghiệp vụ mới (bảo dưỡng/sửa chữa/vị trí/dashboard NG — slice #57–#60) thêm dần theo [`docs/ROADMAP.md`](../docs/ROADMAP.md). Khi thêm nghiệp vụ: generate entity (`mybatis-generator`) rồi scaffold qua skill `springboot-create-api`.

> **Thử khuôn NMD (mới):** bảng `mold_trials`/`mold_trial_files` (tái dùng `files`) ghi nhận từng bước nhận bàn giao/thử khuôn(OK-NG)/gửi nhà máy sửa/sửa xong tại NMD; endpoint `GET/POST /molds/{id}/trials` (`mold.view`/`mold.edit`) + `GET /mold-trial-files/{fileId}` (`mold.view`, serve ảnh **inline**); enum `EMoldTrialType` (`receive`/`trial`/`send`/`fixed`) + `EActivityEntityType.MOLD_TRIAL`. **Khác CAD/document:** upload file đính kèm **ĐỒNG BỘ** (KHÔNG 2 pha async) — file nhỏ (≤25MB), set `status=STORED` ngay, không qua `FileChecksumProcessor`. Khác các domain "chưa có UI" ở trên — thử khuôn **có UI thật** (tab "Thử khuôn (NMD)" trong modal Sửa khuôn, FE `features/mold-trial`), gate hiển thị nút ghi nhận theo `stage` (`develop`/`handover`). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Kế hoạch mốc thử khuôn (milestone plan, slice 1):** bảng `mold_milestones` — lịch mốc kế hoạch **cấu hình per-khuôn** (T0/T1/T2/LPP/EVT…, tên/số lượng mốc tùy khuôn), **thay thế** 2 cột đơn `molds.plan_inspect_date`/`plan_mp_date` (đã **DROP** ở migration `20260708120000`, xem `docs/DATABASE.md`). Endpoint `GET/PUT /molds/{id}/milestones` (`mold.view`/`mold.edit`): `PUT` là **bulk upsert theo `code`** (`MoldMilestoneServiceImpl.save`) — `code` trùng mốc active hiện có → update `label`/`seq`/`plan_date` (GIỮ NGUYÊN `actual_date`/`trial_id`); `code` mới → insert; mốc active vắng mặt trong payload → soft-delete; `seq` server gán lại theo thứ tự payload (không nhận từ client). Cờ **`late`** suy runtime bằng SQL `CASE` (`CustomMoldMilestoneMapper.findByMold`), KHÔNG lưu cột DB — `late=true` CHỈ khi **chưa ghi nhận** (`actual_date IS NULL`) **VÀ** `plan_date` đã quá hạn (`< CURRENT_DATE`); mốc **đã ghi nhận** `actual_date` (dù trễ hơn `plan_date`) coi là **đúng tiến độ**, `late=false` (đổi ở "Mốc 3 màu on-time", xem cuối mục). FE: `MilestonePlanEditor` (`features/mold-milestone`) thay hẳn section "Kế hoạch" cũ (`planInspectDate`/`planMpDate`) trong `MoldFormModal`, lưu bulk sau khi lưu khuôn (cả create lẫn edit). **Delay tổng hợp theo mốc cho dashboard/summary**: xem slice 4 bên dưới. Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Link trial → mốc (milestone plan, slice 2 mới):** `mold_trials` có thêm cột `milestone_id` (nullable, FK → `mold_milestones(id)`, migration `20260708140000`). `POST /molds/{id}/trials` nhận thêm field optional `milestoneId`; khi có, `MoldTrialServiceImpl.record(...)` **validate mốc thuộc đúng khuôn** (400 "Mốc không hợp lệ cho khuôn này" nếu mốc null/khác `moldId`/đã soft-delete), set `mold_trials.milestone_id`, rồi **set luôn mốc đã hoàn thành**: `mold_milestones.actual_date = eventDate` + `trial_id = <trial vừa tạo>` (`updateByPrimaryKeySelective`, cùng transaction). Khi mốc bị xóa khỏi kế hoạch (payload `PUT /molds/{id}/milestones` vắng `code` đó) → `MoldMilestoneServiceImpl.save` gọi `CustomMoldTrialMapper.clearMilestoneLink(milestoneId)` (UPDATE thường, KHÔNG phải selective — cần set `milestone_id = NULL`) **TRƯỚC** khi soft-delete mốc, tránh trial mồ côi trỏ mốc đã xóa. FE: `TrialRecordModal` thêm dropdown optional "Ứng với mốc" (item đầu `'' = "Không gắn mốc"`, ẩn cả block khi khuôn chưa có mốc nào), `MoldTrialTab` truyền `milestones` từ `useMoldMilestones`; ghi nhận xong invalidate thêm `['mold-milestones', moldId]` để timeline mốc phản ánh ngay.

> **Dashboard delay theo mốc (milestone plan, slice 4 — HOÀN TẤT feature):** endpoint `GET /molds/new-mold-kpi` (`mold.view`, migration seed route `20260708150000`) trả `{total, onTime, delayed, topNgTrials:[{moldId,code,name,ngCount}]}` — **`delayed`** = đếm khuôn mới (`stage IN ('develop','handover')`) có **≥1 mốc đỏ** trong `mold_milestones` (`CustomMoldMapper.countNewMold`, `EXISTS`: `actual_date IS NULL AND plan_date < CURRENT_DATE` — **mốc đã ghi nhận trễ KHÔNG còn tính khuôn chậm**, đổi ở "Mốc 3 màu on-time") — **KHÔNG dùng `plan_mp_date`** (cột này đã DROP ở slice 1, migration `20260708120000`). `onTime = total - delayed` tính ở tầng service (`MoldServiceImpl.getNewMoldKpi`), KHÔNG phải query riêng. `topNgTrials` = top 10 khuôn mới theo số `mold_trials` (`type='trial' AND result='NG'`) group by khuôn, `ORDER BY ng_count DESC` (`CustomMoldMapper.topNgTrials`). **Filter `delayed` cho `GET /molds`**: `MoldListRequest.delayed` (Boolean) → `MoldListDxo.delayed` → `CustomMoldMapper.findList` áp **cùng điều kiện `EXISTS` mốc đỏ** (copy nguyên văn, chưa tách `<sql>` fragment dùng chung với `countNewMold` — cân nhắc refactor nếu sửa logic mốc đỏ sau này, tránh sửa 1 chỗ quên chỗ kia). Sau slice 4, feature **"Kế hoạch mốc thử khuôn" đã XONG cả 4 slice** (S1 model+config, S2 link actual, S3 timeline ngang FE, S4 dashboard delay theo mốc).

> **Ghi nhận hiện trạng thử khuôn (mới, slice 1):** bảng `mold_trial_conditions`/`mold_trial_condition_files` (migration `20260708160000`, tái dùng `files`) ghi "hiện trạng" (bảng động Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + ảnh) đính kèm mỗi lần ghi nhận thử khuôn — con của 1 `mold_trials`, N dòng/trial. `POST /molds/{id}/trials` nhận thêm field `conditions` (**JSON string** `[{category,description,errorCode,cause,fileCount}]`) + `conditionFiles` (**mảng file phẳng**) — `MoldTrialServiceImpl.recordConditions(...)` parse JSON tay (`ObjectMapper.readValue` + `TypeReference`), validate tổng `fileCount` khai báo khớp số file thực nhận (lệch → 400), rồi chia file theo `fileCount` từng dòng bằng 1 con trỏ chạy tuần tự trên mảng đã validate. Cùng cơ chế **upload SYNC** với file đính kèm trial gốc (validate ext+size TOÀN BỘ trước bằng `framework/constants/TrialFile` — KHÔNG constants riêng — rồi mới store lần lượt, tránh mồ côi file), **cùng transaction** với trial gốc. File lưu `mold_trial_cond/{moldId}/{uuid}.{ext}` (khác thư mục `mold_trial/{moldId}/...` của file trial gốc). Serve ảnh **inline** qua `GET /mold-trial-cond-files/{fileId}` (`mold.view`, verify file thuộc đúng condition qua `MoldTrialService.conditionFile`). `GET /molds/{id}/trials` trả thêm `conditions[]` trong mỗi `TrialData` (batch 2 query, KHÔNG N+1). FE: `ConditionEditor` (bảng động trong `TrialRecordModal`, dưới field "Ứng với mốc") cho nhập lúc ghi nhận + `ConditionTable`/`TrialCondFileThumb` (hiển thị trong `TrialTimeline`, xem `mold-profile-fe/CLAUDE.md`). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Toggle "đã giải quyết" hiện trạng (slice 2):** `PATCH /mold-trial-conditions/{conditionId}` (`mold.edit`, `MoldTrialConditionController` + `MoldTrialServiceImpl.resolveCondition`) set `mold_trial_conditions.resolved` theo body `{resolved: boolean}` — 404 nếu condition không tồn tại/đã soft-delete; response trả lại dòng condition đã cập nhật (`$.data`, tái dùng batch-file-helper của S1 để đính kèm `files` — tránh N+1/query trùng). FE: `ConditionTable` đổi cột "Tình hình giải quyết" từ badge sang `AppCheckbox` (đọc `c.resolved`, KHÔNG `v-model` lên prop read-only — dùng `:model-value` + `@update:model-value`), emit `toggle-resolved` **Events Up** qua `TrialTimeline` (re-emit thuần, không tự xử lý) lên `MoldTrialTab` gọi `useMoldTrials().toggleResolved(conditionId, resolved)` (mutation PATCH, `onSuccess` invalidate `['mold-trials', moldId]` để bảng phản ánh ngay); lỗi PATCH chỉ toast, không rollback lạc quan (giữ giá trị cũ tới khi invalidate).

> **Cải tiến bảng hiện trạng — ngày xử lý `resolved_at` (mới, HOÀN TẤT feature):** cột `mold_trial_conditions.resolved_at DATE` (migration `20260708170000`). `PATCH /mold-trial-conditions/{conditionId}` nhận thêm `resolvedAt` (`@JsonFormat(pattern="yyyy-MM-dd")`) — body `{resolved, resolvedAt}`: `resolved=true` → set `resolved_at` (client gửi ngày `yyyy-MM-dd`; không gửi/`null` → BE tự set hôm nay); `resolved=false` → `resolved_at=null`. `resolveCondition()` đổi từ `updateByPrimaryKeySelective` sang **`updateByPrimaryKey`** (full update trên entity đã `selectByPrimaryKey`, giữ nguyên cột khác) vì selective bỏ qua field null nên không set được `NULL`. `MoldTrialListResponse.ConditionData` + projection `TrialConditionRow` (batch select `findConditionsByTrialIds`) trả thêm `resolvedAt`. FE: bảng hiện trạng khác nhau THEO TYPE — `ConditionEditor`/`ConditionTable` thêm prop `mode: 'basic' | 'ng'` (`receive` = basic 4 cột Hạng mục/Mô tả/Mô tả thực tế/Hình ảnh; `trial` = ng đủ 7 cột + checkbox giải quyết + ngày xử lý; `send`/`fixed` = KHÔNG bảng — `TrialRecordModal` ẩn hẳn `ConditionEditor`). **Bỏ hẳn** ô "Các lỗi NG" (`defects` textarea) khỏi modal ghi nhận trial — thay bằng bảng hiện trạng NG; cột `mold_trials.defects` DB **giữ nguyên** (timeline vẫn hiện defects của trial cũ, KHÔNG drop cột). Tick giải quyết trên `ConditionTable` → hiện thêm `AppInput type="date"` chọn ngày xử lý (mặc định hôm nay), payload Events Up `toggle-resolved` thêm `resolvedAt`. Mỗi trial event (`type='trial'`) trên `TrialTimeline` hiện thêm dòng "Đã giải quyết X/Y NG · Z%" + thanh progress (FE tự tính từ `t.conditions`, KHÔNG gọi API riêng). Sau cải tiến này, feature **"Ghi nhận hiện trạng thử khuôn" đã XONG** (S1 model+ghi nhận+hiển thị, S2 resolve toggle, refine type-mode + resolved_at + % NG).

> **Bàn giao khuôn mới → MP (mới, HOÀN TẤT feature):** bảng `mold_handovers`/`mold_handover_files` (migration `20260710100000`, tái dùng `files`) ghi hồ sơ bàn giao khuôn từ NMD (`stage='develop'`) sang sản xuất — **1 bản ghi/khuôn** (unique `mold_id`). `POST /molds/{id}/handover` (`mold.edit`, multipart `handoverDate`/`receiver`/`note`/`files[]`) — `MoldHandoverServiceImpl.handover(...)` validate `molds.stage='develop'` trước (409 "Khuôn không ở trạng thái chờ bàn giao" nếu khác), upload file **SYNC** giống thử khuôn (dùng chung whitelist `framework/constants/TrialFile`, KHÔNG constants riêng), lưu `mold_handover/{moldId}/{uuid}.{ext}`, rồi **đặt `molds.stage='production'`** (khuôn chính thức sang nhóm Khuôn MP) + publish `MoldActivityEvent.forMold` (UPDATE) — tất cả cùng 1 transaction. `GET /molds/{id}/handover` (`mold.view`) trả hồ sơ+files hoặc `data:null` nếu chưa bàn giao; `GET /mold-handover-files/{fileId}` (`mold.view`, serve **inline**). FE: `MoldTrialTab` thêm nút **"Bàn giao"** (hiện khi `stage==='develop' && !hasHandover`) mở `HandoverModal`/`mold-handover` → submit xong hiện `HandoverCard` "Đã bàn giao" (ngày/người nhận/ghi chú/file đính kèm). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Bảo dưỡng khuôn (mới, ToolingHub slice 3 #59, HOÀN TẤT feature):** 3 bảng `maintenance_records`/`maintenance_check_results`/`maintenance_references` (migration `20260711100000`; `maintenance_references` **seed sẵn, read-only** — 1 GUIDE + 1 NOTE + 5 CHECK_ITEM mẫu, sửa nội dung = migration tay, chưa có màn cấu hình dù quyền `maintenance.config` đã seed). Quyền `maintenance.view`/`maintenance.record` seed sẵn từ `20260626000000_sso_identity_refactor.sql`, migration này chỉ **gán route**. Endpoint: `GET /molds/maintenance/due` (`maintenance.view`) — danh sách khuôn `stage='production'` đến hạn; **"đến hạn" tính hoàn toàn ở tầng Java** (`MaintenanceServiceImpl.getDue`), KHÔNG date-diff trong SQL (`CustomMaintenanceMapper.findProductionMoldCandidates` chỉ SELECT dữ liệu thô) — tránh lệch hành vi `CURRENT_DATE - date_col` giữa H2 test và Postgres prod: `dueByShot = shots_after_maint ≥ maint_shot_threshold`, `dueByDays = daysSince(baseline) ≥ max_maint_days` (`baseline = last_maint_date`, fallback `created_at` nếu chưa bảo dưỡng lần nào), khuôn đến hạn khi `dueByShot || dueByDays`; `overdueDays = daysSince − maxMaintDays` tính luôn ở Java, sort quá hạn nhiều nhất trước. `GET /maintenance/references` (`maintenance.view`) nhóm theo `type` → `{guides, notes, checkItems}`. **Luồng 2 bước**: `POST /molds/{id}/maintenance/start` (`maintenance.record`) tạo `maintenance_records(status=in_progress)` + `molds.status='maintenance'` (409 "Khuôn đang bảo dưỡng" nếu đã có record `in_progress`); `POST /maintenance-records/{recordId}/complete` (`maintenance.record`, body `{note, checkResults:[{category,content,result}]}`, `result` validate `@Pattern(pass|monitor)` + `@Valid` cascade trên list) insert check results + tự tính `overall_result` (**'Theo dõi'** nếu có ≥1 dòng `monitor`, else **'Đạt'**, cột lưu thẳng nhãn — `EMaintenanceOverallResult`) + đóng record + **reset chu kỳ khuôn** (`shots_after_maint=0`, `last_maint_date=hôm nay`, `shots_at_last_maint=total_shots`, `status='active'`) — **tất cả cùng 1 transaction** + publish `MoldActivityEvent.forMold` (UPDATE, `entity_type=MOLD` — bảo dưỡng KHÔNG có `EActivityEntityType` riêng). `GET /molds/{id}/maintenance` (`maintenance.view`) trả record `in_progress` nếu có, else record `completed` gần nhất, `data:null` nếu khuôn chưa từng bảo dưỡng. Bảo dưỡng dùng lại các cột đã có sẵn trên `molds` (`shots_after_maint`/`last_maint_date`/`shots_at_last_maint`/`maint_shot_threshold`/`max_maint_days`) — KHÔNG thêm cột mới. Enum: `EMaintenanceStatus` (`in_progress`/`completed`), `EMaintenanceCheckResult` (`pass`/`monitor`), `EMaintenanceOverallResult` (label `Đạt`/`Theo dõi`). FE: feature `maintenance` — `MaintenanceListPage` (route `/maintenance`, bảng khuôn đến hạn + đếm, tô đỏ `overdueDays>0`, badge "Đang bảo dưỡng") + `MaintenanceDetailModal` (Hướng dẫn/Lưu ý read-only + check sheet chọn Đạt\|Theo dõi + nút Bắt đầu → Hoàn tất). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Ghi nhận shot khuôn (mới, HOÀN TẤT feature):** KHÔNG bảng/cột mới — chỉ seed route (migration `20260711140000`, không DDL). `POST /molds` (tạo khuôn) nhận thêm field `initialShots` (`@PositiveOrZero`, default 0) — `MoldCreateDxo` set **CẢ** `molds.total_shots` **VÀ** `molds.shots_after_maint` = `initialShots` (khuôn mới coi như chưa bảo dưỡng lần nào). `MoldUpdateRequest` **KHÔNG** có field shot — không sửa tay được sau khi tạo. Endpoint mới **`POST /molds/{id}/shots`** (`mold.edit`, body `{shotDate, shots, note}`) — `MoldServiceImpl.recordShot`: `shots` là **delta** số shot chạy trong ngày, **cho phép ÂM** để điều chỉnh giảm (vd sửa nhầm số đã khai trước đó); cộng dồn `total_shots += shots` VÀ `shots_after_maint += shots` (null-safe, coi `null` = 0); 400 "Số shot sau điều chỉnh không được âm" nếu 1 trong 2 cột sau khi cộng bị âm — validate ở **service** (business rule phụ thuộc dữ liệu hiện tại, KHÔNG phải bean validation). Cùng transaction, publish `MoldActivityEvent.forMold` (UPDATE) với `detail` JSON tay `{shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note}` (KHÔNG qua `MoldDiff.TRACKED` chuẩn — giống cơ chế bàn giao). Trả `{moldId, totalShots, shotsAfterMaint, maintShotThreshold, dueByShot}`. **Khép vòng với bảo dưỡng (#59):** shot cộng dồn đủ → `shots_after_maint` chạm `maint_shot_threshold` → khuôn tự vào `GET /molds/maintenance/due` (badge "Quá shot") → Hoàn tất bảo dưỡng (`MaintenanceServiceImpl.completeMaintenance`) reset `shots_after_maint=0`. FE: feature `mold-shots` (`moldShotApi`/`useMoldShots`/`ShotRecordModal` — Ngày/Số shot (cho âm)/Ghi chú); nút action **"Ghi nhận shot"** trên `MoldListTable` mỗi dòng, chỉ hiện khi `stage==='production'` (Khuôn MP, KHÔNG hiện ở tab Khuôn mới). `MoldFormModal`: modal Thêm có field "Số shot ban đầu"; modal Sửa hiện shot **read-only** (Tổng shot · Shot sau BD/ngưỡng, tô đỏ khi ≥ ngưỡng) — không sửa tay được (`initialShots` bị strip khỏi payload update ở FE vì BE không nhận). `MoldHistoryTimeline` nhận diện + render riêng dòng event shot (khác UPDATE thường). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

> **Sửa chữa khuôn (mới, ToolingHub slice 2 #58, HOÀN TẤT feature):** 2 bảng `repairs`/`repair_files` (migration `20260711160000`, tái dùng `files`) — phiếu ghi nhận lỗi (NG) khuôn MP (`stage='production'`), luồng **3 trạng thái** `open` (Mở) → `in_progress` (Đang sửa) → `done` (Hoàn thành, enum `ERepairStatus`) — **cho phép hoàn tất thẳng từ `open`**, không bắt buộc qua `in_progress`. Quyền `incident.view`/`incident.create`/`incident.fix` đã seed sẵn từ `20260626000000_sso_identity_refactor.sql`, migration này **gán route + gán role ADMIN**; seed thêm `master_data` category **`defectType`** (8 nhãn: Kẹt SP/Bavia/Thiếu nhựa/Xước/Cong/Bọt khí/Vết flow/Khác). Endpoint: `GET /defect-types` (`incident.view`, danh mục lỗi cho form), `GET /repairs` (`incident.view`, phân trang + filter `status`/`keyword` theo mã/tên khuôn), `GET /repairs/{id}` (`incident.view`), `GET /repairs/{id}/files/{fileId}` (`incident.view`, serve ảnh **inline**, verify file thuộc đúng phiếu — chống IDOR), `POST /molds/{id}/repairs` (`incident.create`, multipart `defectCategoryId`/`issue`/`cause`/`solution`/`plan`/`canRun`/`reportedDate`/`files[]` — 409 "Chỉ khuôn đang sản xuất mới ghi nhận sửa chữa" nếu `stage≠production`, 409 "Khuôn đang có phiếu sửa chữa chưa hoàn thành" nếu khuôn đã có phiếu `status≠done`), `PUT /repairs/{id}` (`incident.create`, sửa nội dung — KHÔNG đổi file đính kèm, `updateByPrimaryKeySelective` nên field null bị BỎ QUA khi client muốn xoá `cause`/`solution`/`plan` phải gửi chuỗi rỗng; 409 nếu phiếu đã `done`), `POST /repairs/{id}/start` (`incident.fix`, 409 nếu phiếu không ở `open`), `POST /repairs/{id}/complete` (`incident.fix`, body `{endDate?, trialResult}`, 409 nếu đã `done`). **Upload file đồng bộ SYNC** — cùng cơ chế thử khuôn/bàn giao (dùng chung whitelist `framework/constants/TrialFile`, KHÔNG constants riêng), validate ext+size TOÀN BỘ trước khi store lần lượt (tránh mồ côi file nếu rollback giữa chừng), lưu `repair/{moldId}/{uuid}.{ext}`. **Đồng bộ `molds.status`** (enum `EMoldStatus`, cột có sẵn): tạo phiếu → `molds.status='repair'`; hoàn tất phiếu → `molds.status='active'` (`start` KHÔNG đổi `molds.status`). Publish `MoldActivityEvent.forRepair(...)` (`entity_type=MOLD_REPAIR` mới trong `EActivityEntityType`) cho cả 4 thao tác tạo/sửa/bắt đầu/hoàn tất — `detail` là JSON tay (KHÔNG phải diff `MoldDiff.TRACKED` chuẩn) cho tạo (`{defectType,canRun,fileCount}`) và hoàn tất (`{endDate,trialResult}`), `null` cho sửa/bắt đầu. FE: `entities/repair` (model) + `features/repair` (`api/repairApi.ts`, `model/useRepairs`+`useRepair`+`useDefectTypes`, `ui/RepairListPage`+`RepairFormModal`+`RepairDetailModal`) cho route `/repair` (thay `PlaceholderPage`); nút action **"Ghi nhận lỗi"** trên `MoldListTable` mỗi dòng, chỉ hiện khi `stage==='production'`; `MoldHistoryTimeline` nhận diện + render riêng event `MOLD_REPAIR` (icon khác dot trơn của UPDATE khuôn thường, chỉ icon+summary — KHÔNG liệt kê field-by-field vì `detail` không phải dạng diff). Chi tiết bảng: [`docs/DATABASE.md`](docs/DATABASE.md).

## AI Agent — Skills Integration (BẮT BUỘC)

Với **mọi task backend**, tự động áp dụng các skill liên quan trước khi sinh code:

`java-architect`, `spring-boot-engineer`, `postgres-pro`, `sql-pro`, `database-optimizer`, `api-designer`, `code-reviewer`, `debugging-wizard`, `test-master`.

**Tạo API mới** (scaffold endpoint): BẮT BUỘC dùng skill **`springboot-create-api`** — sinh Controller + Service + DXO + Mapper wiring + `endpoint.yml` + integration test đúng "Feature CRUD pattern 10 mục" (xem mục bên dưới). Tiền điều kiện: Entity Java đã generate (`cd mybatis-generator && mvn mybatis-generator:generate`). KHÔNG viết tay CRUD endpoint từ đầu khi skill này áp dụng được.

**Tạo project base mới** từ template → skill `springboot-create-project`.

**Trước khi implement (BẮT BUỘC):**

1. Xác định skill backend nào liên quan tới task.
2. Áp dụng khuyến nghị của chúng + tuân thủ mọi quy ước trong file này (đặc biệt "Feature CRUD pattern 10 mục").
3. Giải thích các quyết định kiến trúc quan trọng.
4. Tự review (self-review) — rà bug, SQL injection, N+1, thiếu index, test coverage — trước khi đưa output cuối.

> **KHÔNG sinh code khi chưa áp dụng các skill backend liên quan.**

### Database Standards (`postgres-pro` + `sql-pro` + `database-optimizer`)

**Trước khi sinh SQL:** (1) thiết kế schema → (2) thiết kế index → (3) cân nhắc query plan (EXPLAIN/ANALYZE) → (4) cân nhắc scalability.

- **Ưu tiên:** tính năng native PostgreSQL · JSONB khi phù hợp · composite index · pagination (qua `PageHelper` + `PaginatedListRequest`, KHÔNG tự nối tay).
- **Tránh:** `SELECT *` · truy vấn N+1 · thiếu index · unbounded scan.
- **Khi sinh query:** giải thích chiến lược index + ảnh hưởng hiệu năng.
- Tuân thủ thêm các rule MyBatis ở mục "Coding rules" (generated vs custom mapper, soft delete `del_flag`, `*Criteria`, enum hằng số ở `framework/`).

### API Standards (`api-designer` + `spring-boot-engineer`)

- Path khai ở `endpoint.yml` + SpEL, KHÔNG hardcode trong annotation.
- Validation qua flow REQUEST→DXO (`bindingResultWithValidate`), KHÔNG `@RequestParam` rời rạc cho pagination/filter.
- Error envelope chuẩn (`ErrorResponse` + `ErrorCode`); `ServiceException(HttpStatus, message)`.
- OpenAPI: `@Tag` ở class, `@Operation(summary=...)` mỗi handler.

## Tech stack

| Hạng mục | Công nghệ | Version |
|---|---|---|
| Ngôn ngữ | Java (LTS) | **21** |
| Build | Apache Maven | 3.9 |
| Framework | Spring Boot | 3.3.5 |
| Security | Spring Security 6 + JWT (jjwt) | jjwt 0.12.6 |
| ORM | MyBatis (mybatis-spring-boot-starter) | 3.0.3 |
| Paging | PageHelper (`helper-dialect: postgresql`) | starter 2.1.0 |
| DB (prod) | PostgreSQL | 16 |
| DB (test) | H2 in-memory, `MODE=PostgreSQL` | — |
| API docs | springdoc-openapi-starter-webmvc-ui | 2.6.0 |
| Migration | mybatis-migrations-maven-plugin | 1.1.3 |
| Tiện ích | Lombok / Logback / commons-lang3 / guava / opencsv | Lombok 1.18.34 |
| Đóng gói | Docker multi-stage (`eclipse-temurin:21-jre`, non-root) | — |

## Lệnh build / test / run

> **Build cần JDK 21.** Set `JAVA_HOME` về JDK 21 trước khi build:
> - **macOS** (keg-only): `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`
> - **Windows** (PowerShell): `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'` (đường dẫn theo máy); rồi chạy `mvn ...` (bỏ tiền tố `JAVA_HOME=...` kiểu Unix trong các lệnh dưới).

```bash
# Build + test toàn bộ (LOẠI TRỪ 2 module tooling vì chúng cần DB sống để build)
JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
  mvn clean install -pl -mybatis-generator,-mybatis-schema-migration

# Chỉ test application/api (integration test trên H2)
JAVA_HOME=... mvn test -pl application/api

# Chạy dev bằng docker compose (postgres + api, có seed RBAC)
# Bước 1: start postgres (tạo external network pms-net)
docker compose -f docker/postgres/docker-compose.dev.yaml up -d
# Bước 2: start api (join pms-net)
JWT_SECRET=dev-secret-please-change-0123456789-abcdefghij \
  docker compose -f docker/api/docker-compose.dev.yaml up --build -d
# Optional: start batch
docker compose -f docker/batch/docker-compose.dev.yaml up --build -d
# health (whitelist, không cần token):
curl http://localhost:9000/api/v1/actuator/health
```

- **Luôn loại `-mybatis-generator,-mybatis-schema-migration`** khi build full — chúng cần kết nối DB lúc build và sẽ fail offline.
- Context path API: `/api/v1/`. Port mặc định `9000`.

## Module map (thứ tự build & chiều phụ thuộc)

```
framework → dto → entity → persistence → business → application/{api,batch}
                                                     (+ mybatis-generator, mybatis-schema-migration: tooling)

security/{core,google}: module hạ tầng ĐỘC LẬP — CHỈ application/api cắm vào.
                        business KHÔNG phụ thuộc security (đã decouple, xem mục Security).
```

| Module | Trách nhiệm |
|---|---|
| `framework` | Core dùng chung: `ErrorResponse`/`ErrorCode`, `DefaultRestExceptionControllerAdvice`, validators (`framework/validation`), `MessageService` (i18n), `LoginInfo` (ThreadLocal principal), util. Không phụ thuộc module nào. |
| `security` | **Aggregator (packaging=pom)** gom `security/core` (artifactId `security-core`) + `security/google` (artifactId `security-google`). Java package giữ nguyên `vn.htmp.moldprofile.security.*`. |
| `security/core` | **Module security tái sử dụng, auto-config.** JWT HS256 + RBAC, deny-all-except-whitelist, login password, 401/403 handlers. App khác khai dependency `security-core` + set secret + cung cấp 1 bean `SecurityUserService`. |
| `security/google` | **Google OAuth 2.0** (Authorization Code flow), auto-config. **Hiện KHÔNG app nào dùng — `application/api` đã gỡ wiring Google OAuth** (giữ module để bật lại sau, xem mục Security). Khi bật lại: app khai dependency `security-google` (kéo theo `security-core`) + set `GOOGLE_OAUTH_*` + cung cấp 1 bean `GoogleUserSyncService`. |
| `entity` | Entity MyBatis (vd `User`). |
| `dto` | DTO + flow `common` (`REQUEST/DXO/PRM/RST/RESPONSE`, `Envelope/Meta`). |
| `persistence` | DAO MyBatis (interface + XML colocated). |
| `business` | `business-interface` (service interface) + `business-implementation` (impl). **KHÔNG phụ thuộc `security`** — service RBAC admin không gọi sang security; cache tự refresh theo TTL (xem mục Security). |
| `application` | Aggregator POM (packaging=pom) gom các app deployable. Shared deps (`business-implementation`, `spring-boot-maven-plugin`) khai 1 chỗ. Thêm app mới: tạo `application/<tên>/`. |
| `application/api` | App chính (`PointManagementSysApplication`), controller, config, exception advice, adapter security. **Khai dependency `security-core` TRỰC TIẾP** (nơi duy nhất cắm security vào; trước đây ăn ké transitive qua business). |
| `application/batch` | Batch job độc lập (KHÔNG khai — và sau khi decouple, KHÔNG còn kéo transitive — dependency `security`; context load + build độc lập). |
| `mybatis-generator` / `mybatis-schema-migration` | Tooling (generate code / DDL migration). |

## Coding rules / quy ước (BẮT BUỘC tuân theo)

### MyBatis (quan trọng nhất — dễ sai)
- `MyBatisConfig` (application/api) dùng **`SqlSessionFactory` tự cấu hình → BỎ QUA block `mybatis.configuration` trong `application.yml`.** Vì vậy:
  - Mapper **phải có `resultMap` tường minh** + file XML **đặt cùng package** với interface (vd `persistence/dao/custom/CustomUserAuthMapper.java` + `.xml`).
  - Các setting đặt trong code: `mapUnderscoreToCamelCase=true`, `jdbcTypeForNull=NULL` (bắt buộc cho PostgreSQL).
- Mapper interface đặt trong `vn.htmp.moldprofile.persistence.dao`, đăng ký qua `@MapperScan("vn.htmp.moldprofile.persistence.dao")` → mapper **viết tay KHÔNG cần** `@Mapper`. (Mapper generated có thể mang sẵn `@Mapper` do plugin itfsw sinh — vô hại, trùng với `@MapperScan`, không cần gỡ.)
- Soft delete: cột `del_flag` (`SMALLINT`, 0 = active); mọi query lọc `del_flag = 0`. INSERT dùng `useGeneratedKeys`.
- **KHÔNG hardcode tên cột / cờ trong `*Criteria` & order-by.** Tên cột lấy từ enum `Column` sinh trong entity: order-by dùng `<Entity>.Column.<field>.asc()/.desc()` (vd `User.Column.userId.asc()`), tên cột trần dùng `.value()`. Cờ soft-delete dùng `EDeleteFlag.NOT_DELETED.getCode()` (hoặc `DELETED`) ở `framework/enums` thay cho `(short)0/1`. Áp dụng cho mọi feature về sau.
- **Generated vs custom mapper:** Entity + mapper CRUD 1 bảng do `mybatis-generator` sinh ở `*.generator.*` (vd `entity.generator.User`, `dao.generator.UserMapper`) — **KHÔNG sửa tay, bị ghi đè khi generate**. **Ưu tiên method generated**: lọc/sort/đếm 1 bảng dùng `selectByExample`/`selectOneByExample` + `*Criteria` (vd lọc `del_flag=0` qua `createCriteria().andDelFlagEqualTo((short)0)`) — không cần custom. Chỉ tạo `Custom<Tên>Mapper` ở `persistence/dao/custom/` khi generated **không làm được** (join đa bảng, query đặc thù): đa bảng → standalone (vd `CustomUserAuthMapper`); 1 bảng đặc thù → `extends` mapper generated (MyBatis tự resolve method kế thừa về namespace cha). Sinh code: `cd mybatis-generator && mvn mybatis-generator:generate` (cần DB sống; chạy **TỪ TRONG thư mục module** để path `../` đúng; mỗi `<table>` nên đặt `domainObjectName`/`mapperName` cho tên gọn).

### DTO flow
- Luồng: `REQUEST.toDxo()` → `DXO.toPrm()` → service → `RST` → `RESPONSE`. Response bọc trong `Envelope`/`Meta`.
- Validate request qua `AbstractBaseController.bindingResultWithValidate(BindingResult, REQUEST, Function<DXO,?>)`.
- Validation dùng `jakarta.*`; custom validator ở `framework/validation`. Message key đồng bộ `jakarta`.

### Auditing
- `AuditInterceptor` (application/api) tự điền `createdBy/createdAt/updatedBy/updatedAt` khi INSERT/UPDATE, lấy uid từ `LoginInfo.fromContext()` (ThreadLocal, set bởi JWT filter). Field uid kiểu `Long` (fallback `0L` khi chưa auth).

### Nhật ký hoạt động (activity_log) — event-driven
- **Khác `AuditInterceptor`**: AuditInterceptor điền cột audit *trên chính bản ghi*; `activity_log` là **bảng nhật ký riêng** ghi 1 dòng / sự kiện nghiệp vụ (CREATE/UPDATE/DELETE), giữ cả **diff** thay đổi.
- **Cơ chế:** service publish Spring `ApplicationEvent` `MoldActivityEvent` (`business-interface/event`) qua factory **`forMold(...)`** (entity_type MOLD, entityId = moldId) / **`forProduct(...)`** (entity_type MOLD_PRODUCT, entityId = productId) / **`forTrial(...)`** (entity_type MOLD_TRIAL, entityId = trialId) / **`forRepair(...)`** (entity_type MOLD_REPAIR, entityId = repairId); `moldId` luôn được set để lọc nhật ký theo khuôn. `ActivityLogEventListener` (`business-implementation/event`, `@EventListener` **đồng bộ — cùng transaction** nên atomic với thao tác gốc) đọc entityType/entityId/moldId từ event rồi ghi qua generated `ActivityLogMapper`. KHÔNG `@Async` (cần atomic + đúng MDC/principal).
- **Hiện đang ghi:** CRUD khuôn (`MoldServiceImpl`) + thêm/xóa mã SP (`MoldProductServiceImpl`) + ghi nhận thử khuôn (`MoldTrialServiceImpl`) + bàn giao khuôn (`MoldHandoverServiceImpl`, đổi `stage`) + tạo/sửa/bắt đầu/hoàn tất phiếu sửa chữa (`RepairServiceImpl`). Thao tác nào đổi dữ liệu khuôn cũng nên publish event tương tự.
- **Build detail JSON (chỉ MOLD)** qua `MoldDiff` (`business-implementation/util`): `snapshot(entity)` cho CREATE, `changes(old, cur)` cho UPDATE; `TRACKED` chỉ gồm trường nghiệp vụ (loại trường vòng đời/đếm shot). UPDATE phải lấy bản `current` (vd `findActiveOrThrow`/`selectByPrimaryKey`) **TRƯỚC** khi update để so diff, KHÔNG dùng `dxo.toEntity()` làm bản cũ. Serialize JSON dùng util tĩnh tái sử dụng `JsonUtil.toJsonOrNull(objectMapper, value)` (`business-implementation/util`) — truyền `ObjectMapper` đã cấu hình của Spring; serialize lỗi → log warn + trả `null`, KHÔNG ném/chặn transaction. (Thao tác SP/thử khuôn để `detail` = null — đủ thông tin qua action+code/summary.)
- **Mở rộng domain khác:** thêm factory/event tương tự + bổ sung mã vào `EActivityEntityType`/`EActivityAction` (`framework/enums`). Màn hình đọc nhật ký (`activity.view`) làm ở P6.
- Enum DB-code: `EActivityAction` (CREATE/UPDATE/DELETE), `EActivityEntityType` (MOLD, MOLD_PRODUCT, MOLD_TRIAL…).

### Error handling
- Envelope chuẩn: `ErrorResponse.of(HttpStatus, String message, List<String> errorCodes)` + enum `ErrorCode` (`EUNAUTHORIZED`="UNAUTHORIZED", `EACCES`="EACCES", `EINVAL_TOKEN`…).
- `@ControllerAdvice`: `DefaultRestExceptionControllerAdvice` (framework, có catch-all `Exception`→500) được kế thừa bởi `ExceptionControllerAdvice` (application/api). **Method-security ném exception BÊN TRONG controller** nên phải map ở application/api advice: `AccessDeniedException`→403, `AuthenticationException`→401 (nếu không sẽ bị catch-all nuốt thành 500).

### Security
- **Module `security` là aggregator `security/{core,google}`**: `security-core` (login password + JWT + RBAC) và `security-google` (Google OAuth). App khai dependency `security-core` (+ `security-google` nếu cần Google login). Java package giữ nguyên `vn.htmp.moldprofile.security.*`. Mọi reference cũ tới artifactId `security` đã đổi sang `security-core`. **Hiện `application/api` CHỈ dùng `security-core` (khai trực tiếp); Google OAuth đã gỡ wiring khỏi api.**
- Module `security` **auto-config** (`@AutoConfiguration` + `AutoConfiguration.imports`). App `@SpringBootApplication(scanBasePackages="vn.htmp.moldprofile")` nên auto-config bị `AutoConfigurationExcludeFilter` loại khỏi component scan (đúng ý).
- **Thứ tự auto-config (QUAN TRỌNG — KHÔNG bỏ):** `SecurityModuleAutoConfiguration` khai `@AutoConfigureBefore(SecurityAutoConfiguration.class` + tên `ManagementWebSecurityAutoConfiguration` của actuator`)` để `SecurityFilterChain` của module thắng race `@ConditionalOnMissingBean(SecurityFilterChain.class)`. Boot sắp xếp auto-config theo **alphabet FQN** khi không có thứ tự rõ ràng — package `vn.htmp.moldprofile.*` đứng SAU `org.springframework.*`, nên thiếu annotation này thì chain mặc định của Boot/actuator sẽ thắng và **vô hiệu hoá JWT + RBAC một cách âm thầm** (mọi request rơi vào chain "authenticate-all" → `/auth/login` 403, whitelist 401). ⚠️ Nhớ kiểm tra lại khi đổi root package.
- `AuthController` là **`@RestController`** (được component scan bắt) — KHÔNG đăng ký lại bằng `@Bean` (plain `@Bean` + type-level `@RequestMapping` KHÔNG được map handler trong setup này → `/auth/login` không hoạt động).
- Phân quyền method-level: `@PreAuthorize("hasAuthority('PERMISSION_CODE')")` (vd `USER_READ`, `USER_WRITE`, `mold.view`). Authority string = `permission_code` trong DB; role map thành `ROLE_<code>`. **Method security ĐÃ BẬT THẬT** (`@EnableMethodSecurity` ở `SecurityModuleAutoConfiguration`, `security/core`): `DynamicAuthorizationFilter` sau khi check route sẽ nạp effective permission codes vào `Authentication` làm `GrantedAuthority` (`SimpleGrantedAuthority`) để `@PreAuthorize` có tác dụng thật; SUPERADMIN được nạp **toàn bộ** permission codes qua `EffectiveAuthorityResolver.allPermissionCodes()`. ⚠️ **Lưu ý:** controller trên public path (whitelist, không qua `DynamicAuthorizationFilter`) **KHÔNG được gắn `@PreAuthorize`** — filter bypass public path nên request không có authorities nào được nạp, `@PreAuthorize` sẽ luôn deny → 403 âm thầm dù route public.
- **`route_permissions.path_pattern` viết theo `HttpServletRequest.getServletPath()` — KHÔNG có context-path `/api/v1`** (vd `/molds/{id}`, `/admin/users`). `DynamicAuthorizationFilter` match servletPath; route **chưa đăng ký → 403** (deny, không phải allow) kể cả ở dev/test (chỉ SUPERADMIN bypass). Seed cũ ở migration `20260618000001` lỡ thêm prefix `/api/v1/...` → **đã sửa bằng migration `20260628000000`** (strip prefix); migration `molds` đúng từ đầu (`/molds*`).
- App tiêu thụ phải cung cấp 1 bean `SecurityUserService` (application/api: `SecurityUserServiceImpl` đọc qua `UserAuthMapper`). Secret: property `app.security.jwt.secret` (≥ 32 bytes); TTL `expiration` (30m), tự gia hạn khi còn ≤ `renew-window` (3m) qua header `X-New-Access-Token`.
- **Decouple business ↔ security:** service RBAC admin (`RoutePermissionServiceImpl`, `UserPermissionServiceImpl` ở `business-implementation`) **KHÔNG** gọi `policy.refresh()` / `resolver.invalidate()` và `business-implementation` **KHÔNG** khai dependency `security`. Cache RBAC tự làm mới theo thời gian: route→permission giữ nguyên qua `@Scheduled` (`app.security.route-permissions.refresh-interval-seconds`, ≤60s); effective-authority giờ chạy **Spring Cache** thật (`CacheConfig` ở `application/api`, Caffeine `CacheManager`, cache name hằng `CacheNames.EFFECTIVE_AUTHORITIES` ở `framework/constants`) thay vì tự quản Caffeine thủ công — TTL (`app.security.effective-authority.cache-ttl`, ≤30s) vẫn là lưới an toàn. **Hệ quả:** đổi RBAC có hiệu lực trong cửa sổ TTL, KHÔNG tức thì — trừ khi business chủ động evict qua `CacheManager` (inject bằng `ObjectProvider<CacheManager>` vì `business-implementation`/batch context không có starter-cache) khi cần tức thì. Đây là cách **đã chọn** để vừa tức thì (khi cần) vừa giữ decoupling — THAY cho phương án `ApplicationEvent` cân nhắc trước đó; KHÔNG inject lại port security vào business.
- **Google OAuth** (`security-google`) — ⚠️ **ĐÃ GỠ khỏi `application/api`** (xoá `GoogleUserSyncServiceImpl`, `GoogleClientServiceConfigurationProperties`, handler `GoogleAuthException`, block `oauth.google` trong `application.yml`, 2 integration test; api bỏ dependency `security-google`). Module `security-google` vẫn còn để bật lại. **Bật lại:** thêm dependency `security-google` vào `application/api`, cung cấp bean `GoogleUserSyncService` (vd `GoogleUserSyncServiceImpl`), khai lại config + env `GOOGLE_OAUTH_*`. Cơ chế (khi bật): `POST /auth/google/callback` `{code, redirectUri}` → BE exchange code với Google, verify `id_token` (lib `google-api-client`), upsert user qua port `GoogleUserSyncService` (app cung cấp bean — `GoogleUserSyncServiceImpl` ở application/api), cấp JWT giống password login. Auto-link theo email khi `email_verified=true`, auto-signup gán role `app.security.oauth.google.default-role-code` (mặc định `USER`). `redirectUri` phải nằm trong `allowed-redirect-uris` (chống open-redirect). User OAuth-only: `username=email`, `password=''` (KHÔNG password-login được — `AuthController` chặn empty hash). Schema: cột `users.google_sub` + unique partial index (regenerate `User` entity sau khi ALTER — **xoá `UserMapper.xml` trước khi `mybatis-generator:generate`** vì generator merge/append XML gây trùng `BaseResultMap`). Env: `GOOGLE_OAUTH_CLIENT_ID/SECRET/REDIRECT_URI`, `GOOGLE_OAUTH_ENABLED`. Lỗi Google upstream → `GoogleAuthException` → 502 (`EBADGATEWAY`).

### Config & secrets
- Cấu hình qua **env var + Spring profile** (`development` / `staging` / `production`). KHÔNG hardcode secret.
- Compose staging/prod dùng `${VAR:?}` → thiếu biến là fail ngay. Dev có default cho tiện.
- Profile chọn bằng `SPRING_PROFILES_ACTIVE`; YAML đa-document dùng `spring.config.activate.on-profile` (KHÔNG dùng `spring.profiles` kiểu Boot 2).

### Lưu trữ file & xử lý bất đồng bộ (file storage / async)
- **`FileStorageService`** (interface `framework/storage`, impl `LocalFileStorageService`): `store(relativePath, InputStream)` ghi **streaming** + tạo thư mục cha; `resolve()` canonicalize + **chống path-traversal**; `delete()`/`exists()`. Root = `app.files.path` (`AppFileProperties`, mặc định `/app/files`; env `FILES_PATH`; staging/prod bind ra host `/opt/data/mold-profile/backend/files`). Caller tự dựng `relativePath` (vd CAD: `mold_cad/{moldId}/{uuid}.ext`).
- Multipart giới hạn ~200MB cho CAD (`spring.servlet.multipart.max-file-size`); whitelist ext + max size ở `framework/constants/CadFile`.
- Async: `@EnableAsync` ở `AsyncConfig`; xử lý hậu-upload nặng dùng executor riêng `fileUploadExecutor` (`@Async("fileUploadExecutor")`) — processor PHẢI là **bean tách biệt** (tránh self-invocation vô hiệu hoá `@Async`). Processor checksum **dùng chung** `FileChecksumProcessor` (`business/.../service/impl/file/`, đổi tên từ `CadUploadProcessor`) cho cả CAD lẫn tài liệu: PROCESSING → SHA-256 → READY/FAILED. Service publish pha 2 **sau khi commit pha 1** (`TransactionSynchronization.afterCommit`) để thread async thấy row đã ghi.
- Enum DB-code khuôn ở `framework/enums`: `EMoldStage` (molds.stage), `EMoldStatus` (molds.status — `active`/`maintenance`/`repair`/`stopped`, slice 1 #57), `EFileStatus` (files.status), `EMoldTrialType` (mold_trials.type — `receive`/`trial`/`send`/`fixed`), `EMaintenanceStatus`/`EMaintenanceCheckResult`/`EMaintenanceOverallResult` (bảo dưỡng khuôn, xem callout "Bảo dưỡng khuôn" đầu file), `ERepairStatus` (repairs.status — `open`/`in_progress`/`done`, xem callout "Sửa chữa khuôn" đầu file). Mã quyền khuôn: `EPermissionCode.MOLD_VIEW/CREATE/EDIT/DELETE` = `mold.view/...`. **Lưu ý:** quyền `maintenance.*`/`incident.*` KHÔNG có hằng số `EPermissionCode` riêng — `MaintenanceController`/`RepairController` dùng thẳng string literal `@PreAuthorize("hasAuthority('maintenance.view')")`/`'incident.view'`/....
- **Thử khuôn NMD (`mold_trials`) upload SYNC** — KHÁC CAD/document (2 pha async): `MoldTrialServiceImpl.record(...)` validate ext + size **toàn bộ** file trước (tránh mồ côi file trên đĩa nếu 1 file lỗi giữa chừng rồi transaction rollback), rồi mới `storage.store(...)` + tạo `files(status=STORED)` **trong cùng transaction chính** — KHÔNG qua `FileChecksumProcessor`/`@Async`. Whitelist ext (ảnh + `pdf/doc/docx/xls/xlsx`) + size ≤25MB ở `framework/constants/TrialFile`. Serve ảnh **inline** qua `GET /mold-trial-files/{fileId}` (`ContentDisposition.inline()`), verify file thuộc đúng trial qua `CustomTrialFileMapper.findTrialFile`. **Hiện trạng thử khuôn (`mold_trial_conditions`, slice 1 mới)** dùng chung cơ chế sync + constants `TrialFile` (chia file theo `fileCount`/dòng, lưu `mold_trial_cond/{moldId}/...`, serve qua `/mold-trial-cond-files/{fileId}`) — chi tiết ở callout "Ghi nhận hiện trạng thử khuôn" đầu file. **Bàn giao khuôn mới → MP (`mold_handovers`, mới)** cũng dùng chung cơ chế sync + constants `TrialFile`, lưu `mold_handover/{moldId}/...`, serve qua `/mold-handover-files/{fileId}` — chi tiết ở callout "Bàn giao khuôn mới → MP" đầu file. **Sửa chữa khuôn (`repairs`, mới #58)** cũng dùng chung cơ chế sync + constants `TrialFile`, lưu `repair/{moldId}/...`, serve qua `/repairs/{id}/files/{fileId}` — chi tiết ở callout "Sửa chữa khuôn" đầu file.
- **Xuất Excel danh sách khuôn**: `GET /molds/export` (quyền `mold.view`, theo filter hiện tại của `MoldListRequest`) dùng **Apache POI** (`MoldExcelExporter`, `business-implementation/.../service/impl/mold/`, viết theo hướng nạp template sau). Dependency `poi-ooxml` khai version tường minh (`poi.version` ở root `pom.xml`) vì Spring Boot BOM 3.3.5 không quản version này.
- **Thống kê đếm khuôn (dashboard v1)**: `GET /molds/summary` (quyền `mold.view`) trả `MoldSummaryResponse` `{total, byStage, byStatus}` (đủ key `EMoldStage`/`EMoldStatus`) qua 2 query `GROUP BY` ở `CustomMoldMapper` (projection `MoldCountByKey`) — tránh N+1.
- **Dashboard NG (slice 4 #60, HOÀN TẤT — EPIC #55 XONG cả 5 slice)**: `GET /molds/ng-kpi` (quyền `mold.view`, migration chỉ seed route `20260712100000`, KHÔNG bảng/cột mới) trả `{total, ngMolds, ngRate, canRun, cannotRun, topDefects:[{label,count}], topMolds:[{moldId,code,name,count}]}` — aggregate từ `repairs`+`molds` (`RepairServiceImpl.getNgKpi`, 3 query `GROUP BY` mới ở `CustomRepairMapper`: `countNgByCanRun`/`topDefects`/`topMolds`). **KPI hiện trạng** (`ngMolds`/`canRun`/`cannotRun`) chỉ đếm phiếu **chưa `done`** (`repairs.status <> 'done'`) của khuôn MP còn sống (`molds.stage='production' AND del_flag=0`) — vì #58 chốt tối đa 1 phiếu chưa done/khuôn nên `canRun + cannotRun = ngMolds`. **Top 10 (`topDefects`/`topMolds`) tính trên TOÀN BỘ lịch sử phiếu** (kể cả `done`) — khác hẳn phần KPI, đừng nhầm. `ngRate = ngMolds*100.0/total` làm tròn 1 chữ số **ở tầng Java** (KHÔNG chia trong SQL — H2/Postgres integer division lệch nhau), `total=0` → `0.0`. FE: composable `useNgKpi` (`features/mold-summary`, key `['ng-kpi']`) đổ 3 `StatCard` + 2 `NgBarChart` (cột đứng) vào khối "Khuôn MP" của `DashboardPage`; ô "Khuôn NG" bọc `router-link` sang `/repair?status=open` — `RepairListPage` đọc `route.query.status` lúc mount để filter khởi tạo đúng trạng thái (whitelist `open`/`in_progress`/`done`, giá trị lạ → filter tất cả).

### Lombok & style
- `@Data` cho entity/DTO mutable; `@Value` cho immutable (vd `JwtPrincipal`, `LoginInfo`); `@Builder`, `@AllArgsConstructor`, `@Slf4j` theo nhu cầu.
- Package gốc `vn.htmp.moldprofile.*`. Controller `@RestController`, service impl `@Service`.

### Feature CRUD pattern (BẮT BUỘC theo cho mọi feature CRUD mới)

**Canonical reference** (đọc trước khi tạo feature mới):
- Controller: `application/api/src/main/java/vn/htmp/moldprofile/api/controller/admin/UserController.java`
- Service interface: `business/business-interface/src/main/java/vn/htmp/moldprofile/business/service/admin/UserService.java`
- Service impl: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/admin/UserServiceImpl.java`
- DTO layout: `dto/src/main/java/vn/htmp/moldprofile/dto/admin/user/{request,dxo,response}/`

**Mọi feature CRUD mới (`/admin/<entity>`...) PHẢI tuân thủ 10 điểm:**

1. **Module placement**. Service interface ở `business/business-interface/.../service/admin/`; impl ở `business/business-implementation/.../service/impl/admin/` (extends `AbstractBaseService`, `@Service @AllArgsConstructor`); controller ở `application/api/.../api/controller/admin/` (extends `AbstractBaseController`, `@RestController @AllArgsConstructor`). KHÔNG đặt service ở `application/api/.../api/service/` (chỗ đó chỉ adapter security/cross-cutting).

2. **DTO layout** = `dto/admin/<entity>/{request,dxo,response}/`. Multi-word entity → folder dùng `underscore_lowercase` khớp tên bảng (vd `route_permission/`, `user_permission/`). Projection class (join result, không phải HTTP DTO) đặt ở `entity/src/main/java/vn/htmp/moldprofile/entity/projection/` để cả persistence (mapper) và dto (response factory) cùng import được không circular.

3. **Validate + REQUEST→DXO flow**. Controller dùng `bindingResultWithValidate(BindingResult, REQUEST, service::method)` từ `AbstractBaseController`. KHÔNG gọi service trực tiếp với REQUEST. Service nhận DXO duy nhất.
   - **List endpoints (GET với pagination/filter)** cũng theo flow REQUEST→DXO, KHÔNG dùng `@RequestParam` rời rạc:
     - REQUEST `<Entity>ListRequest extends PaginatedListRequest` (mở rộng filter fields nếu có).
     - DXO `<Entity>ListDxo extends PaginatedListDxo` (thêm filter fields).
     - Controller: `@Valid <Entity>ListRequest request, BindingResult bindingResult` (Spring auto-bind query string), gọi `bindingResultWithValidate(bindingResult, request, service::listX)`. Cast `(Page<X>)` từ `Object` return.
     - **CẤM** `@RequestParam(value="pageNum", defaultValue="1")` style cho pagination/filter. Default values + validation constraints sống ở `PaginatedListRequest` base, KHÔNG ở controller annotation.
   - **Multipart endpoints (upload file)** cũng đóng gói vào REQUEST + validate qua jakarta, KHÔNG `@RequestParam` rời rạc + check thủ công:
     - REQUEST `<Action>Request extends REQUEST` gồm field text (`name`/`category`/`note`...) **và** `org.springframework.web.multipart.MultipartFile file` (Spring `@ModelAttribute` bind được cả file lẫn form fields trong `multipart/form-data`). Đặt constraint ngay trên field: `@RequiredNotBlank`/`@Size`/`@NotNull("File bắt buộc")`. `toDxo()` set cả file.
     - Controller: `@Valid @ModelAttribute <Action>Request req, BindingResult br` + `consumes = MediaType.MULTIPART_FORM_DATA_VALUE`, gọi `bindingResultWithValidate(br, req, dxo -> service.x(dxo))` (cast return). Path param (vd `{moldId}`/`{docId}`) set vào req trước khi validate (`req.setDocumentId(docId)`).
     - **CẤM** `@RequestParam("name") String name` + `if (name.isBlank()) throw new ServiceException(BAD_REQUEST,...)` (check độ dài/blank thủ công). Để jakarta validate → `BindException` → advice map 400. (Rule nghiệp vụ như whitelist ext/size file vẫn để ở service qua hằng số `framework/constants`, KHÔNG phải jakarta.)

4. **Endpoint path**. KHÔNG `@RequestMapping` ở class. KHÔNG hardcode path. Khai ở `endpoint.yml`: `endpoint.admin.<entity>.<action>`. Controller dùng SpEL `@PostMapping(value = "${endpoint.admin.<entity>.<action>}")`.

5. **DB access trong service**: inject **generated `<Entity>Mapper`** + **`<Entity>Criteria`**; join đa bảng → `Custom<Entity>Mapper.{java,xml}` ở `persistence/.../dao/custom/`. Pagination → `PageHelper.startPage().doSelectPage(() -> mapper.method(...))`. **CẤM `JdbcTemplate` trong service layer.**

6. **OpenAPI**: `@Tag` ở class; `@Operation(summary=...)` mỗi method handler.

7. **`currentUserId`**: dùng `LoginInfo.fromContext().getUid()` **TRỰC TIẾP trong service impl** khi cần (vd self-lock). CẤM truyền qua DXO/method param. Audit cột `created_by/updated_by` do `AuditInterceptor` tự điền.

8. **Soft delete + literal constants**:
   - `del_flag` → `EDeleteFlag.NOT_DELETED.getCode()` / `EDeleteFlag.DELETED.getCode()`.
   - Order-by → `<Entity>.Column.<field>.asc()` / `.desc()`, KHÔNG string `"field_name"`.
   - **String DB-code** (permission, effect, status, type) → enum prefix `E` ở `framework/enums/` (vd `EPermissionCode`, `EUserPermissionEffect`).
   - **HTTP method** → `org.springframework.http.HttpMethod`; wildcard `"*"` → `HttpMethods.WILDCARD`.
   - **Regex** (validation `@Pattern`) → `public static final String` ở `framework/validation/ValidationPatterns.java` (annotation cần compile-time constant).
   - **i18n key** → constant ở `framework/i18n/MessageKeys.java`; dùng qua `MessageService.getMessage(key, req)`. Tạm chấp nhận inline English message với `// TODO i18n` — extract sau.
   - **Pagination defaults & caps** → `Pagination.DEFAULT_PAGE_NUM` / `DEFAULT_PAGE_SIZE` / `MAX_PAGE_SIZE` ở `framework/constants/Pagination.java`. Annotation `@Max(Pagination.MAX_PAGE_SIZE)` OK vì là `static final int`.
   - **CẤM hardcode** rải rác string literal cho code DB enum-like value, regex, hoặc error message.

9. **Exception handling**: `ServiceException(HttpStatus.X, message)`; framework advice tự map response. KHÔNG catch generic `Exception` rồi nuốt.

10. **Test convention** (xem thêm section "Test"): integration test với H2 PostgreSQL mode, KHÔNG mock; 1 file `<Entity>ControllerIntegrationTest.java` cover happy path, validation 400, RBAC denial 403, conflict 409, not-found 404.

**Anti-pattern (đã từng vi phạm trong commits 6f8d349/c08a7ea — KHÔNG lặp lại):**
- Service ở `application/api` thay vì `business-implementation`.
- `JdbcTemplate` + SQL string nối tay trong service.
- Hardcode endpoint path trong `@RequestMapping`/`@GetMapping`.
- DTO trong 1 folder `xxx/` flat, không split `request`/`dxo`/`response`.
- Hardcode permission code / effect / regex / message string.
- Controller gọi service trực tiếp với REQUEST (skip DXO).
- Truyền `currentUserId` qua DXO hoặc method param từ controller.
- **List endpoint dùng `@RequestParam(value="pageNum", defaultValue="1") int pageNum, @RequestParam(value="pageSize", defaultValue="10") int pageSize` rời rạc trong controller — phải đóng gói qua `<Entity>ListRequest extends PaginatedListRequest`.**
- **Multipart upload dùng `@RequestParam("name") String name` rời rạc + check thủ công `if (name.isBlank()) throw ServiceException(BAD_REQUEST,...)` / `if (name.length()>255)...`** — phải đóng gói vào `<Action>Request` (có `MultipartFile file`) bind bằng `@Valid @ModelAttribute` + jakarta constraint + `bindingResultWithValidate`. (Bài học #44: MoldDocument/Document create/addVersion từng check tay nhiều trường.)

**Khi tạo feature CRUD mới**, agent PHẢI scaffold đầy đủ 10 mục trên trong cùng PR. Nếu không có thời gian → break thành sub-tasks, KHÔNG ship nửa vời.

### Test
- **Integration test thật, KHÔNG mock** (Controller → Service → MyBatis → DB). DB test = H2 in-memory `MODE=PostgreSQL`, tự tạo qua `schema.sql` + `data.sql` (`spring.sql.init`).
- `@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("test")`. Endpoint đã bảo vệ → test phải login lấy token rồi gắn `Authorization: Bearer`.

### Migration (DDL)
- Dev: docker `docker/postgres/init/01-create-users.sql` chạy **1 lần khi volume rỗng** (không phải công cụ migration).
- Staging/prod: dùng `mybatis-schema-migration/migrate.sh <env> <up|down|status>` — script sinh env file từ biến môi trường (plugin 1.1.3 KHÔNG resolve `${...}`), chạy migration rồi xoá file. File `environments/{staging,production}.properties` bị gitignore + không commit.

### Docker multi-app
- 1 `Dockerfile` ở root, parameterized `ARG APP_MODULE` (mặc định `api`). Build app bất kỳ: `docker build --build-arg APP_MODULE=<module> -t <module>:tag .`
- **Quy ước cứng**: folder name dưới `application/` PHẢI = artifactId của module Maven (vd `application/api/` ↔ artifactId `api`). Dockerfile phụ thuộc convention này để tìm jar `${APP_MODULE}-${version}.jar`.
- Mỗi app có folder `docker/<app>/` chứa `docker-compose.{dev,staging,production}.yaml`. Add app mới: copy folder `docker/api/` thành `docker/<new-app>/` và sửa `APP_MODULE` + `image` + ports/env vars.
- Dev compose dùng external network `pms-net` (tạo bởi `docker/postgres/docker-compose.dev.yaml`). Postgres phải start TRƯỚC app compose.
- Khi app KHÔNG phải Spring Boot Java fat JAR (vd Node frontend, native CLI): không dùng root Dockerfile param — tạo Dockerfile riêng trong `application/<app>/Dockerfile`, compose tự khai báo `dockerfile: ../../application/<app>/Dockerfile`.

## Logging

Dùng Slf4j (`@Slf4j` của Lombok) + Logback. Tuân thủ "Nguyên tắc chung" + "Correlation" + "Review Checklist" ở root CLAUDE.md (gồm cả luật KHÔNG log dữ liệu nhạy cảm).

### Log bắt buộc

- **Request bắt đầu**: `requestId`, `userId` (nếu có), `endpoint`, `method`.
- **Request kết thúc**: `requestId`, `statusCode`, `duration`.
- **Business event quan trọng**: tạo/sửa/xóa dữ liệu, đổi trạng thái workflow (vd vòng đời khuôn), gọi service bên ngoài.
- **Error**: `requestId`, error code (`ErrorCode`), error message, stack trace (chỉ ở backend).

### Log level

- `INFO`: luồng nghiệp vụ bình thường.
- `WARN`: dữ liệu bất thường nhưng hệ thống vẫn chạy.
- `ERROR`: lỗi xử lý.
- `DEBUG`: chỉ để debug, tránh spam ở production.

### Ví dụ

```text
[INFO]  MoldHandover requestId=xxx userId=123 moldId=456 from=NMD to=MOLD
[ERROR] MoldHandoverFailed requestId=xxx moldId=456 errorCode=EINVAL error=...
```

> **Trạng thái hiện tại:** `RequestTracingFilter` (`application/api/.../api/config/`) đã wire — đọc header `X-Request-Id` (FE gửi) hoặc tự sinh UUID, đổ vào MDC `x-trace-id` (slot `%X{x-trace-id}` đã có sẵn trong `framework/.../logging/core/config.xml` nên mọi dòng log tự mang id), echo lại header, log request start/end + duration (bỏ qua `/actuator`). Error vẫn qua `@ControllerAdvice` (`ExceptionControllerAdvice`) — bổ sung `log.error` tại advice nếu cần. Audit cột do `AuditInterceptor` đảm nhiệm, KHÔNG nhầm với logging.

## Git / workflow
- Quy trình: **brainstorm → spec (`docs/superpowers/specs/`) → plan (`docs/superpowers/plans/`) → implement** theo task, commit thường xuyên.
- Conventional commits: `feat/fix/build/docs/chore/test/refactor(scope): ...`. Làm trên feature branch, không commit thẳng `main`.
- Remote `origin` = GitHub `ChoGaoNgon/MoldProfileManagement` (monorepo; URL sạch, không nhúng token).
