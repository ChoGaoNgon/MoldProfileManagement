# Thử khuôn (NMD) — Slice 2: Kế hoạch + ghi nhận thử khuôn + đính kèm — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng nghiệp vụ thử khuôn NMD: ngày kế hoạch trên khuôn + ghi nhận thử khuôn (4 loại, T1/T2/T3 loop) + đính kèm nhiều ảnh/file xem inline; hiển thị trong tab "Thử khuôn (NMD)" của modal Sửa.

**Architecture:** BE tái dùng hạ tầng file có sẵn (`files` table + `FileEntity` + `FileStorageService` từ CAD) + bảng mới `mold_trials`/`mold_trial_files`; upload đồng bộ; serve ảnh inline. FE feature `mold-trial` (tab 4 nút + timeline + record modal multi-upload + TrialFileThumb fetch-blob). Slice 1 (tab hóa) đã xong.

**Tech Stack:** BE — Spring Boot 3.3.5, Java 21, MyBatis, PostgreSQL/H2, multipart (Spring web có sẵn). FE — Vue 3.5 + Vite, Nuxt UI, TanStack Query, zod v4, vitest.

## Global Constraints

- **Tái dùng bảng `files` + `FileEntity`/`FileEntityMapper`** (KHÔNG tạo bảng file mới) — chỉ tạo `mold_trials` + `mold_trial_files` (mẫu `mold_cad_files`).
- **Upload SYNC** (ảnh/file nhẹ) — KHÔNG dùng 2 pha async như CAD; set `status='STORED'` luôn, bỏ `triggerProcessingAfterCommit`.
- **Serve ảnh INLINE:** `ContentDisposition.inline().filename(name, UTF_8)` + `contentType(...)` theo `files.content_type` (KHÔNG `attachment`/octet-stream). Service verify fileId thuộc `mold_trial_files` active.
- **Multipart REQUEST theo pattern chuẩn** (KHÔNG `@RequestParam` trần): `@Valid @ModelAttribute <Action>Request` + jakarta + `bindingResultWithValidate`; path-param set trước validate. Mẫu: `CreateDocumentRequest`/`DocumentController`.
- **KHÔNG thêm permission code mới:** dùng `mold.view` (đọc) + `mold.edit` (ghi). Seed route_permissions (migration prod + `data.sql` test).
- **Migration:** timestamp > `20260707000000`; format `-- //` + `-- //@UNDO`; servletPath (không `/api/v1`); seed route JOIN permissions + `WHERE NOT EXISTS`. Test `schema.sql` bỏ FK `REFERENCES` + partial index (H2).
- **Entity generate:** thêm `<table>` vào `generatorConfig.xml` rồi `cd mybatis-generator && mvn mybatis-generator:generate` (CẦN DB local sống + migration đã apply). Xóa `MoldMapper.xml` trước khi generate (tránh trùng BaseResultMap) khi regen Mold.
- **Append-only:** không sửa/xóa event thử khuôn v1.
- **Custom mapper viết tay:** không `@Mapper`; XML cùng package; reuse `FileEntityMapper.BaseResultMap` cho query file (mẫu `CustomCadFileMapper`).
- **FE:** `MoldFormModal` thêm prop optional `stage?` (additive, contract cũ không vỡ); `MoldFormModal.spec.ts` dòng assert placeholder "sẽ bổ sung" phải cập nhật khi thay bằng MoldTrialTab. Multipart: truyền `FormData` cho axios (KHÔNG set Content-Type). Ảnh inline: fetch blob (Bearer) → `URL.createObjectURL` → `<img>`, revoke on unmount. KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test`+`npm run build` (cwd `mold-profile-fe/`).

---

## File Structure

**Backend:**
- `mybatis-schema-migration/.../scripts/20260708xxxxxx_*.sql` — **tạo**: plan cols + mold_trials + mold_trial_files + seed routes.
- `mybatis-generator/.../generatorConfig.xml` — **sửa**: 2 `<table>`.
- `entity/.../generator/{MoldTrial,MoldTrialFile}.java` + mappers — **generate**. `Mold.java` — **regen** (+plan dates).
- `framework/.../enums/EMoldTrialType.java` — **tạo**; `EActivityEntityType.java` — **sửa** (+MOLD_TRIAL).
- `framework/.../constants/TrialFile.java` — **tạo** (whitelist ext ảnh/pdf/office + max size).
- `entity/.../projection/MoldTrialFileRow.java` — **tạo**.
- `persistence/.../dao/custom/{CustomMoldTrialMapper,CustomTrialFileMapper}.{java,xml}` — **tạo**.
- `dto/.../mold/trial/{request,dxo,response}/*` — **tạo**: `RecordTrialRequest`/`RecordTrialDxo`/`MoldTrialListResponse`.
- `dto/.../mold/request/{MoldCreateRequest,MoldUpdateRequest}.java` + dxo + `MoldResponse.java` — **sửa**: plan dates.
- `business/.../service/mold/MoldTrialService.java` + impl — **tạo**.
- `business-interface/.../event/MoldActivityEvent.java` — **sửa** (+forTrial).
- `application/api/.../api/controller/mold/MoldTrialController.java` — **tạo**; `endpoint.yml` — **sửa**.
- `application/api/src/test/resources/{schema.sql,data.sql}` — **sửa**.

**Frontend:**
- `src/entities/trial/{model/trial.ts,index.ts}` — **tạo**.
- `src/entities/mold/model/mold.ts` — **sửa** (+plan dates trên MoldDetail).
- `src/features/mold-trial/{api,model,ui,index}` — **tạo**.
- `src/features/mold-form/ui/MoldFormModal.vue` + `.spec.ts` — **sửa**.
- `src/pages/MoldListPage.vue` — **sửa** (pass stage).
- `src/shared/validation/moldSchema.ts` + `src/features/mold-form/model/mapMoldToForm.ts` — **sửa** (plan dates).

---

## Task 1: BE — Ngày kế hoạch (plan dates) end-to-end

**Files:**
- Create: migration `mybatis-schema-migration/.../scripts/20260708100000_add_mold_plan_dates.sql`
- Modify: `entity/.../generator/Mold.java` (hand-add 2 field + Column), test `application/api/src/test/resources/schema.sql`, `dto/.../mold/request/MoldCreateRequest.java`+`MoldUpdateRequest.java`, `dto/.../mold/dxo/MoldCreateDxo.java`+`MoldUpdateDxo.java`, `dto/.../mold/response/MoldResponse.java`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Produces: cột `molds.plan_inspect_date`, `molds.plan_mp_date` (DATE); `Mold.getPlanInspectDate()/setPlanInspectDate()` + `planMpDate` + Column enum; create/update nhận + detail trả 2 field.

- [ ] **Step 1: Viết test thất bại**

Thêm vào `MoldControllerIntegrationTest.java` (helper `admin()`, `.servletPath(...)`):
```java
@Test
void createAndDetailRoundtripPlanDates() throws Exception {
    String body = "{\"code\":\"K_W-PLAN\",\"name\":\"Khuôn plan\",\"customer\":\"Denso\","
            + "\"planInspectDate\":\"2026-08-01\",\"planMpDate\":\"2026-08-20\","
            + "\"maintShotThreshold\":100000,\"maxMaintDays\":240}";
    String loc = mockMvc.perform(post("/molds").servletPath("/molds").header("Authorization","Bearer "+admin())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
    Long id = om.readTree(loc).path("data").path("moldId").asLong();
    mockMvc.perform(get("/molds/"+id).servletPath("/molds/"+id).header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.planInspectDate").exists())
            .andExpect(jsonPath("$.data.planMpDate").exists());
}
```
> Mã `K_W-PLAN` khớp cleanup `DELETE ... code LIKE 'K_W%'`.

- [ ] **Step 2: Chạy test fail**

`mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#createAndDetailRoundtripPlanDates` → FAIL (field chưa có).

- [ ] **Step 3a: Migration**

Create `20260708100000_add_mold_plan_dates.sql`:
```sql
-- // add_mold_plan_dates
-- Thử khuôn NMD: mốc ngày kế hoạch (hạn kiểm tra + hạn bàn giao/chạy MP) — suy đúng-kế-hoạch/bị-chậm.
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_inspect_date DATE;
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_mp_date DATE;
-- //@UNDO
ALTER TABLE molds DROP COLUMN IF EXISTS plan_mp_date;
ALTER TABLE molds DROP COLUMN IF EXISTS plan_inspect_date;
```

- [ ] **Step 3b: Test schema** — `schema.sql`: thêm vào bảng `molds` 2 dòng cột `plan_inspect_date DATE,` + `plan_mp_date DATE,`.

- [ ] **Step 3c: Entity `Mold`** (hand-add mirror cột `receive_date` kiểu Date):
Thêm field: `private Date planInspectDate;` + `private Date planMpDate;`. Thêm `Column`: `planInspectDate("plan_inspect_date","planInspectDate","DATE",false)` + `planMpDate("plan_mp_date","planMpDate","DATE",false)` (mirror dòng `receiveDate`). Cập nhật generated `MoldMapper.xml`: thêm `plan_inspect_date`/`plan_mp_date` vào `BaseResultMap` + `Base_Column_List` + insert/insertSelective + update* (mirror mọi chỗ có `receive_date`).
> Đây là ngoại lệ hand-edit generated (regenerate cần DB). Bám đúng 8+ vị trí `receive_date` trong MoldMapper.xml.

- [ ] **Step 3d: DTO** — `MoldCreateRequest`+`MoldUpdateRequest`: thêm `private java.util.Date planInspectDate;` + `planMpDate` (cạnh `receiveDate`). `MoldCreateDxo`+`MoldUpdateDxo`: thêm `planInspectDate`/`planMpDate` (Date) vào khai báo (BeanUtils tự map). `MoldResponse.MoldData`: thêm 2 field Date vào block Date (cạnh `receiveDate`).

- [ ] **Step 4: Chạy test pass**

`mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` → tất cả PASS.

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/entity mold-profile-be/dto mold-profile-be/application/api/src/test
git commit -m "feat(be): ngay ke hoach khuon (plan_inspect_date/plan_mp_date) end-to-end"
```

---

## Task 2: BE — Enum `EMoldTrialType` + activity type `MOLD_TRIAL`

**Files:**
- Create: `framework/.../enums/EMoldTrialType.java`
- Modify: `framework/.../enums/EActivityEntityType.java`
- Test: `framework/.../enums/EMoldTrialTypeTest.java`

**Interfaces:**
- Produces: `EMoldTrialType{RECEIVE("receive"),TRIAL("trial"),SEND("send"),FIXED("fixed")}` + `getCode()`, `isValid(String)`; `EActivityEntityType.MOLD_TRIAL("MOLD_TRIAL")`.

- [ ] **Step 1: Test fail**

Create `EMoldTrialTypeTest.java`:
```java
package vn.htmp.moldprofile.framework.enums;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class EMoldTrialTypeTest {
    @Test void codes() {
        assertEquals("trial", EMoldTrialType.TRIAL.getCode());
        assertTrue(EMoldTrialType.isValid("send"));
        assertFalse(EMoldTrialType.isValid("xxx"));
        assertFalse(EMoldTrialType.isValid(null));
    }
}
```

- [ ] **Step 2: Chạy fail** — `mvn test -pl framework -Dtest=EMoldTrialTypeTest` → FAIL.

- [ ] **Step 3: Implement**

Create `EMoldTrialType.java`:
```java
package vn.htmp.moldprofile.framework.enums;
import lombok.Getter;

/** Loại bước ghi nhận thử khuôn (NMD). DB-code cột mold_trials.type. */
@Getter
public enum EMoldTrialType {
    RECEIVE("receive"), TRIAL("trial"), SEND("send"), FIXED("fixed");
    private final String code;
    EMoldTrialType(String code) { this.code = code; }
    public static boolean isValid(String code) {
        for (EMoldTrialType t : values()) if (t.code.equals(code)) return true;
        return false;
    }
}
```
`EActivityEntityType.java`: thêm `MOLD_TRIAL("MOLD_TRIAL")` vào danh sách value (cạnh MOLD_PRODUCT).

- [ ] **Step 4: Pass** — `mvn test -pl framework -Dtest=EMoldTrialTypeTest` → PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/framework
git commit -m "feat(be): enum EMoldTrialType + EActivityEntityType.MOLD_TRIAL"
```

---

## Task 3: BE — Bảng `mold_trials` + `mold_trial_files` + generate entity

**Files:**
- Create: migration `.../scripts/20260708110000_create_mold_trials.sql`
- Modify: `mybatis-generator/.../generatorConfig.xml`, test `schema.sql`, test `data.sql` (seed routes)
- Generate: `entity/.../generator/{MoldTrial,MoldTrialFile}.java` + `persistence/.../dao/generator/{MoldTrialMapper,MoldTrialFileMapper}.{java,xml}`

**Interfaces:**
- Produces: bảng `mold_trials`(id,mold_id,seq,type,result,trial_no,defects,place,note,event_date,audit,del_flag) + `mold_trial_files`(id,trial_id,file_id,audit,del_flag); entity `MoldTrial`/`MoldTrialFile` + generated mappers; route `/molds/{id}/trials*`, `/mold-trial-files/*` seed.

- [ ] **Step 1: Migration**

Create `20260708110000_create_mold_trials.sql`:
```sql
-- // create_mold_trials
CREATE TABLE IF NOT EXISTS mold_trials (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id    BIGINT NOT NULL REFERENCES molds(mold_id),
    seq        INT NOT NULL,
    type       VARCHAR(20) NOT NULL,
    result     VARCHAR(10),
    trial_no   INT,
    defects    TEXT,
    place      VARCHAR(255),
    note       TEXT,
    event_date DATE NOT NULL DEFAULT CURRENT_DATE,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS mold_trials_mold_idx ON mold_trials (mold_id) WHERE del_flag = 0;

CREATE TABLE IF NOT EXISTS mold_trial_files (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    trial_id   BIGINT NOT NULL REFERENCES mold_trials(id),
    file_id    BIGINT NOT NULL REFERENCES files(id),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS mold_trial_files_trial_idx ON mold_trial_files (trial_id) WHERE del_flag = 0;
CREATE INDEX IF NOT EXISTS mold_trial_files_file_idx  ON mold_trial_files (file_id)  WHERE del_flag = 0;

-- Route thử khuôn (servletPath) → mold.view (đọc) / mold.edit (ghi).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',  '/molds/{id}/trials',              'mold.view'),
    ('POST', '/molds/{id}/trials',              'mold.edit'),
    ('GET',  '/mold-trial-files/{fileId}',      'mold.view')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method=routes.m AND rp.path_pattern=routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern IN ('/molds/{id}/trials','/mold-trial-files/{fileId}');
DROP TABLE IF EXISTS mold_trial_files;
DROP TABLE IF EXISTS mold_trials;
```

- [ ] **Step 2: Test schema + seed**

`schema.sql`: thêm 2 bảng (H2 — BỎ `REFERENCES` + `WHERE del_flag=0` ở index):
```sql
CREATE TABLE mold_trials ( id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id BIGINT NOT NULL, seq INT NOT NULL, type VARCHAR(20) NOT NULL, result VARCHAR(10),
    trial_no INT, defects TEXT, place VARCHAR(255), note TEXT,
    event_date DATE NOT NULL DEFAULT CURRENT_DATE,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0 );
CREATE INDEX mold_trials_mold_idx ON mold_trials (mold_id);
CREATE TABLE mold_trial_files ( id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    trial_id BIGINT NOT NULL, file_id BIGINT NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0 );
CREATE INDEX mold_trial_files_trial_idx ON mold_trial_files (trial_id);
```
`data.sql`: thêm seed route (cạnh route /molds khác) — GET=mold.view(4), POST=mold.edit(6), file=mold.view(4):
```sql
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET','/molds/{id}/trials',4,'system','system'),
    ('POST','/molds/{id}/trials',6,'system','system'),
    ('GET','/mold-trial-files/{fileId}',4,'system','system');
```

- [ ] **Step 3: generatorConfig + generate**

`generatorConfig.xml`: thêm (cạnh `mold_cad_files`):
```xml
<table tableName="mold_trials" domainObjectName="MoldTrial" mapperName="MoldTrialMapper">
    <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
<table tableName="mold_trial_files" domainObjectName="MoldTrialFile" mapperName="MoldTrialFileMapper">
    <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
```
Apply migration lên DB local + generate:
```
# DB local phải sống + migration đã apply (mvn migration:up -Dmigration.env=local "-Duser.timezone=Asia/Ho_Chi_Minh")
cd mybatis-generator && mvn mybatis-generator:generate "-Duser.timezone=Asia/Ho_Chi_Minh"
```
→ sinh `MoldTrial`/`MoldTrialFile` entity + `MoldTrialMapper`/`MoldTrialFileMapper` + XML. Nếu DB local không sống: BLOCKED — báo coordinator start DB.

- [ ] **Step 4: Verify build**

`mvn -q -pl entity,persistence -am test-compile` (JDK21) → compile OK. `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` → PASS (schema test hợp lệ, không vỡ).

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/mybatis-generator mold-profile-be/entity mold-profile-be/persistence mold-profile-be/application/api/src/test
git commit -m "feat(be): bang mold_trials + mold_trial_files + generate entity + seed route"
```

---

## Task 4: BE — Ghi nhận + list thử khuôn (chưa đính kèm)

**Files:**
- Create: `dto/.../mold/trial/request/RecordTrialRequest.java`, `dto/.../mold/trial/dxo/RecordTrialDxo.java`, `dto/.../mold/trial/response/MoldTrialListResponse.java`
- Create: `persistence/.../dao/custom/CustomMoldTrialMapper.{java,xml}`
- Create: `business-interface/.../service/mold/MoldTrialService.java` + `business-implementation/.../service/impl/mold/MoldTrialServiceImpl.java`
- Modify: `business-interface/.../event/MoldActivityEvent.java` (forTrial)
- Create: `application/api/.../api/controller/mold/MoldTrialController.java`; Modify `endpoint.yml`
- Test: `application/api/.../api/controller/mold/MoldTrialControllerIntegrationTest.java` (tạo mới)

**Interfaces:**
- Consumes: `EMoldTrialType`, `MoldTrial`/`MoldTrialMapper` (Task 3), `MoldActivityEvent`.
- Produces: `POST /molds/{id}/trials` (JSON tạm — files ở Task 5) → tạo event tính `seq`/`trial_no`; `GET /molds/{id}/trials` → `MoldTrialListResponse`. `MoldTrialService.record(RecordTrialDxo)`, `list(Long)`.

- [ ] **Step 1: Test fail**

Create `MoldTrialControllerIntegrationTest.java` (mẫu MoldControllerIntegrationTest — copy helper `admin()/noMoldPermission()` + `@AfterEach` cleanup `mold_trials`/`mold_trial_files` theo mold test, KHÔNG @Transactional):
```java
@Test
void recordTrialsComputeTrialNoAndList() throws Exception {
    // 2 event type=trial → T1, T2; receive không tăng T
    post("receive", null, null).andExpect(status().isCreated());
    post("trial", "NG", "Ba via\nThiếu nhựa").andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.trialNo").value(1)).andExpect(jsonPath("$.data.result").value("NG"));
    post("trial", "OK", null).andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.trialNo").value(2));
    mockMvc.perform(get("/molds/1/trials").servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(3))
            .andExpect(jsonPath("$.data[0].type").value("receive")); // seq ASC = cũ→mới
}
@Test
void recordDeniedWithoutEdit() throws Exception {
    mockMvc.perform(multipart("/molds/1/trials").param("type","receive").servletPath("/molds/1/trials")
            .header("Authorization","Bearer "+noMoldPermission())).andExpect(status().isForbidden());
}
private org.springframework.test.web.servlet.ResultActions post(String type, String result, String defects) throws Exception {
    var req = multipart("/molds/1/trials").param("type", type).servletPath("/molds/1/trials")
            .header("Authorization","Bearer "+admin());
    if (result != null) req.param("result", result);
    if (defects != null) req.param("defects", defects);
    return mockMvc.perform(req);
}
```

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` → FAIL (route/handler chưa có).

- [ ] **Step 3a: DTO**

`RecordTrialRequest.java` (`dto/.../mold/trial/request/`) — `@Data extends REQUEST`, `@ModelAttribute` bind:
```java
@Data
public class RecordTrialRequest extends REQUEST {
    @Schema(hidden = true) private Long moldId;   // set từ path
    @RequiredNotBlank private String type;        // receive/trial/send/fixed
    private String result;                         // OK/NG (khi type=trial)
    private String defects;                        // list lỗi NG (mỗi dòng 1)
    private String place;                          // nơi sửa (type=send)
    private String note;
    private java.util.Date eventDate;              // optional, service default hôm nay
    // files (MultipartFile[]) thêm ở Task 5
    @Override public RecordTrialDxo toDxo() throws ... {
        RecordTrialDxo dxo = new RecordTrialDxo();
        org.springframework.beans.BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
```
`RecordTrialDxo.java` (`dto/.../mold/trial/dxo/`) — `@Data extends DXO`, field như trên (Long moldId; String type/result/defects/place/note; Date eventDate), `toPrm()` return null.
`MoldTrialListResponse.java` (`dto/.../mold/trial/response/`) — `@Data @EqualsAndHashCode(callSuper=false) extends RESPONSE`, `@JsonProperty("data") List<TrialData> data`, `static of(List<MoldTrial>, Map<Long,List<TrialFileData>> filesByTrial)`; inner `TrialData{ Long id; Integer seq; String type; String result; Integer trialNo; String defects; String place; String note; Date eventDate; String createdBy; List<TrialFileData> files; }` + `static of(MoldTrial, List<TrialFileData>)`; inner `TrialFileData{ Long fileId; String originalName; String contentType; boolean isImage; }` (Task 5 điền files; Task 4 để `files=List.of()`).

- [ ] **Step 3b: Custom mapper** (list theo mold, order seq ASC)

`CustomMoldTrialMapper.java`:
```java
public interface CustomMoldTrialMapper {
    java.util.List<vn.htmp.moldprofile.entity.generator.MoldTrial> findByMold(@org.apache.ibatis.annotations.Param("moldId") Long moldId);
}
```
`CustomMoldTrialMapper.xml` (reuse generated BaseResultMap):
```xml
<mapper namespace="vn.htmp.moldprofile.persistence.dao.custom.CustomMoldTrialMapper">
    <select id="findByMold" resultMap="vn.htmp.moldprofile.persistence.dao.generator.MoldTrialMapper.BaseResultMap">
        SELECT * FROM mold_trials WHERE mold_id = #{moldId} AND del_flag = 0 ORDER BY seq ASC
    </select>
</mapper>
```

- [ ] **Step 3c: Event factory** — `MoldActivityEvent.java` thêm:
```java
public static MoldActivityEvent forTrial(String action, Long trialId, Long moldId, String code, String summary) {
    return new MoldActivityEvent(action, EActivityEntityType.MOLD_TRIAL.getCode(), trialId, moldId, code, summary, null);
}
```

- [ ] **Step 3d: Service**

`MoldTrialService.java`:
```java
public interface MoldTrialService {
    vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialData record(vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo dxo);
    vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse list(Long moldId);
}
```
`MoldTrialServiceImpl.java` (`@Slf4j @Service @AllArgsConstructor extends AbstractBaseService`; inject `MoldTrialMapper`, `CustomMoldTrialMapper`, `MoldMapper`, `ApplicationEventPublisher events`):
```java
@Override @Transactional
public TrialData record(RecordTrialDxo dxo) {
    Long moldId = dxo.getMoldId();
    ensureMoldExists(moldId);
    if (!EMoldTrialType.isValid(dxo.getType()))
        throw new ServiceException(HttpStatus.BAD_REQUEST, "Loại bước thử khuôn không hợp lệ: " + dxo.getType());
    boolean isTrial = EMoldTrialType.TRIAL.getCode().equals(dxo.getType());
    if (isTrial && (dxo.getResult() == null || dxo.getResult().isBlank()))
        throw new ServiceException(HttpStatus.BAD_REQUEST, "Kết quả (OK/NG) bắt buộc khi ghi nhận thử khuôn");

    java.util.List<MoldTrial> existing = customMoldTrialMapper.findByMold(moldId);
    int seq = existing.stream().mapToInt(MoldTrial::getSeq).max().orElse(0) + 1;
    Integer trialNo = isTrial
        ? (int) existing.stream().filter(t -> EMoldTrialType.TRIAL.getCode().equals(t.getType())).count() + 1
        : null;

    MoldTrial t = new MoldTrial();
    t.setMoldId(moldId); t.setSeq(seq); t.setType(dxo.getType());
    t.setResult(isTrial ? dxo.getResult() : null);
    t.setTrialNo(trialNo);
    t.setDefects(dxo.getDefects()); t.setPlace(dxo.getPlace()); t.setNote(dxo.getNote());
    t.setEventDate(dxo.getEventDate() != null ? dxo.getEventDate() : new java.util.Date());
    t.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
    moldTrialMapper.insertSelective(t);

    String summary = isTrial ? ("Thử khuôn lần T" + trialNo + " — " + dxo.getResult())
            : trialTypeLabel(dxo.getType());
    events.publishEvent(MoldActivityEvent.forTrial(EActivityAction.CREATE.getCode(), t.getId(), moldId, null, summary));
    log.info("MoldTrialRecorded moldId={} seq={} type={} trialNo={}", moldId, seq, dxo.getType(), trialNo);
    return MoldTrialListResponse.TrialData.of(t, java.util.List.of());
}

@Override
public MoldTrialListResponse list(Long moldId) {
    ensureMoldExists(moldId);
    java.util.List<MoldTrial> trials = customMoldTrialMapper.findByMold(moldId);
    // Task 5: batch lấy files theo trialId; Task 4 để filesByTrial rỗng.
    return MoldTrialListResponse.of(trials, java.util.Map.of());
}

private void ensureMoldExists(Long moldId) {
    MoldCriteria c = new MoldCriteria();
    c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    if (moldMapper.countByExample(c) == 0)
        throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
}
private static String trialTypeLabel(String type) {
    return switch (type) {
        case "receive" -> "Nhận bàn giao từ nhà máy";
        case "send" -> "Gửi nhà máy sửa";
        case "fixed" -> "Nhà máy sửa xong";
        default -> type;
    };
}
```

- [ ] **Step 3e: endpoint.yml + controller**

`endpoint.yml` dưới `mold:` thêm:
```yaml
    trial:
      list:   /molds/{id}/trials
      record: /molds/{id}/trials
  mold_trial_file:
    download: /mold-trial-files/{fileId}
```
`MoldTrialController.java`:
```java
@Tag(name = "MoldTrialController", description = "Ghi nhận thử khuôn (NMD)")
@RestController
@AllArgsConstructor
public class MoldTrialController extends AbstractBaseController {
    private final MoldTrialService moldTrialService;

    @Operation(summary = "Danh sách ghi nhận thử khuôn của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.trial.list}")
    public ResponseEntity<MoldTrialListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldTrialService.list(id));
    }

    @Operation(summary = "Ghi nhận 1 bước thử khuôn (multipart, kèm file)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.trial.record}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> record(@PathVariable("id") Long id,
            @Valid @ModelAttribute RecordTrialRequest req, BindingResult br) throws Exception {
        req.setMoldId(id);
        Object data = bindingResultWithValidate(br, req, (RecordTrialDxo dxo) -> moldTrialService.record(dxo));
        java.util.Map<String, Object> body = java.util.Map.of("data", data);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
```
> `record` trả `{data: TrialData}` (bọc thủ công cho khớp FE unwrap `.data.data`). Task 5 thêm `MultipartFile[] files` + xử lý file.

- [ ] **Step 4: Pass** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` → PASS + `mvn test -pl application/api` toàn bộ PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/dto mold-profile-be/persistence mold-profile-be/business mold-profile-be/application/api
git commit -m "feat(be): ghi nhan + list thu khuon (seq/trial_no + activity)"
```

---

## Task 5: BE — Đính kèm ảnh/file + serve inline

**Files:**
- Create: `framework/.../constants/TrialFile.java`, `entity/.../projection/MoldTrialFileRow.java`, `persistence/.../dao/custom/CustomTrialFileMapper.{java,xml}`
- Modify: `dto/.../mold/trial/request/RecordTrialRequest.java` (+files), `RecordTrialDxo.java`, `MoldTrialServiceImpl.java` (store+link+list files), `MoldTrialController.java`, `endpoint.yml` (đã có), `application/api/.../api/controller/mold/MoldTrialController.java` (serve endpoint) — hoặc handler serve trong controller.
- Test: `MoldTrialControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `FileStorageService`, `FileEntity`/`FileEntityMapper`, `MoldTrialFile`/`MoldTrialFileMapper`, `EFileStatus`.
- Produces: record nhận `MultipartFile[] files` → lưu + link; list trả `files[]`; `GET /mold-trial-files/{fileId}` stream inline (verify thuộc trial).

- [ ] **Step 1: Test fail**

Thêm vào `MoldTrialControllerIntegrationTest`:
```java
@Test
void recordWithImageThenServeInline() throws Exception {
    byte[] png = new byte[]{(byte)0x89,'P','N','G',13,10,26,10,0,0,0,0}; // PNG magic (đủ để test)
    var part = new MockMultipartFile("files", "loi.png", "image/png", png);
    String resp = mockMvc.perform(multipart("/molds/1/trials").file(part)
                    .param("type","trial").param("result","NG").param("defects","Ba via")
                    .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.files.length()").value(1))
            .andExpect(jsonPath("$.data.files[0].isImage").value(true))
            .andReturn().getResponse().getContentAsString();
    long fileId = om.readTree(resp).path("data").path("files").get(0).path("fileId").asLong();
    byte[] served = mockMvc.perform(get("/mold-trial-files/"+fileId).servletPath("/mold-trial-files/"+fileId)
                    .header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type","image/png"))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
            .andReturn().getResponse().getContentAsByteArray();
    assertArrayEquals(png, served);
}
```

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest#recordWithImageThenServeInline` → FAIL.

- [ ] **Step 3a: Constants + projection + mapper**

`TrialFile.java`:
```java
package vn.htmp.moldprofile.framework.constants;
import java.util.Set;
/** Ràng buộc file đính kèm thử khuôn (ảnh + hồ sơ). */
public final class TrialFile {
    public static final long MAX_SIZE_BYTES = 26_214_400L; // 25MB
    public static final Set<String> ALLOWED_EXT = Set.of("jpg","jpeg","png","webp","gif","pdf","doc","docx","xls","xlsx");
    public static final Set<String> IMAGE_EXT = Set.of("jpg","jpeg","png","webp","gif");
    private TrialFile() {}
}
```
`MoldTrialFileRow.java` (`entity/.../projection/`): `@Data { Long trialId; Long fileId; String originalName; String contentType; String ext; }`.
`CustomTrialFileMapper.java`:
```java
public interface CustomTrialFileMapper {
    java.util.List<vn.htmp.moldprofile.entity.projection.MoldTrialFileRow> findByTrialIds(@org.apache.ibatis.annotations.Param("trialIds") java.util.Collection<Long> trialIds);
    vn.htmp.moldprofile.entity.generator.FileEntity findTrialFile(@org.apache.ibatis.annotations.Param("fileId") Long fileId);
}
```
`CustomTrialFileMapper.xml`:
```xml
<mapper namespace="vn.htmp.moldprofile.persistence.dao.custom.CustomTrialFileMapper">
    <resultMap id="RowResult" type="vn.htmp.moldprofile.entity.projection.MoldTrialFileRow">
        <result column="trial_id" property="trialId" jdbcType="BIGINT"/>
        <result column="file_id" property="fileId" jdbcType="BIGINT"/>
        <result column="original_name" property="originalName" jdbcType="VARCHAR"/>
        <result column="content_type" property="contentType" jdbcType="VARCHAR"/>
        <result column="ext" property="ext" jdbcType="VARCHAR"/>
    </resultMap>
    <select id="findByTrialIds" resultMap="RowResult">
        SELECT mtf.trial_id, f.id AS file_id, f.original_name, f.content_type, f.ext
        FROM mold_trial_files mtf JOIN files f ON f.id = mtf.file_id
        WHERE mtf.del_flag = 0 AND f.del_flag = 0 AND mtf.trial_id IN
        <foreach item="id" collection="trialIds" open="(" separator="," close=")">#{id}</foreach>
        ORDER BY mtf.trial_id, f.id
    </select>
    <select id="findTrialFile" resultMap="vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper.BaseResultMap">
        SELECT f.* FROM files f JOIN mold_trial_files mtf ON mtf.file_id = f.id
        WHERE f.id = #{fileId} AND mtf.del_flag = 0 AND f.del_flag = 0
        LIMIT 1
    </select>
</mapper>
```

- [ ] **Step 3b: Request + Dxo + files**

`RecordTrialRequest.java`: thêm `private org.springframework.web.multipart.MultipartFile[] files;` + copy vào Dxo. `RecordTrialDxo.java`: thêm `private MultipartFile[] files;`.

- [ ] **Step 3c: Service — store + link + list files**

`MoldTrialServiceImpl`: inject thêm `FileEntityMapper fileMapper`, `MoldTrialFileMapper moldTrialFileMapper`, `CustomTrialFileMapper customTrialFileMapper`, `FileStorageService storage`. Trong `record(...)` sau khi insert `t`:
```java
    java.util.List<MoldTrialListResponse.TrialFileData> fileData = new java.util.ArrayList<>();
    if (dxo.getFiles() != null) {
        for (org.springframework.web.multipart.MultipartFile file : dxo.getFiles()) {
            if (file == null || file.isEmpty()) continue;
            String original = org.apache.commons.lang3.StringUtils.defaultIfBlank(file.getOriginalFilename(), "unnamed");
            int dot = original.lastIndexOf('.');
            String ext = dot >= 0 && dot < original.length()-1 ? original.substring(dot+1).toLowerCase() : "";
            if (!TrialFile.ALLOWED_EXT.contains(ext))
                throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng file không hỗ trợ: ." + ext);
            if (file.getSize() > TrialFile.MAX_SIZE_BYTES)
                throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 25MB: " + original);
            String rel = "mold_trial/" + moldId + "/" + java.util.UUID.randomUUID() + "." + ext;
            long written;
            try (java.io.InputStream in = file.getInputStream()) { written = storage.store(rel, in); }
            catch (java.io.IOException e) { throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại"); }
            FileEntity f = new FileEntity();
            f.setOriginalName(original); f.setStoragePath(rel); f.setExt(ext.toUpperCase());
            f.setContentType(file.getContentType()); f.setSizeBytes(written);
            f.setStatus(EFileStatus.STORED.getCode()); f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            fileMapper.insertSelective(f);
            MoldTrialFile link = new MoldTrialFile();
            link.setTrialId(t.getId()); link.setFileId(f.getId()); link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            moldTrialFileMapper.insertSelective(link);
            fileData.add(new MoldTrialListResponse.TrialFileData(f.getId(), original, f.getContentType(), TrialFile.IMAGE_EXT.contains(ext)));
        }
    }
    ...
    return MoldTrialListResponse.TrialData.of(t, fileData);
```
`list(...)`: batch files:
```java
    java.util.List<Long> ids = trials.stream().map(MoldTrial::getId).collect(java.util.stream.Collectors.toList());
    java.util.Map<Long, java.util.List<MoldTrialListResponse.TrialFileData>> byTrial = new java.util.HashMap<>();
    if (!ids.isEmpty()) {
        for (MoldTrialFileRow r : customTrialFileMapper.findByTrialIds(ids)) {
            boolean img = r.getExt() != null && TrialFile.IMAGE_EXT.contains(r.getExt().toLowerCase());
            byTrial.computeIfAbsent(r.getTrialId(), k -> new java.util.ArrayList<>())
                   .add(new MoldTrialListResponse.TrialFileData(r.getFileId(), r.getOriginalName(), r.getContentType(), img));
        }
    }
    return MoldTrialListResponse.of(trials, byTrial);
```
(TrialFileData cần constructor `@AllArgsConstructor` — thêm annotation.)

- [ ] **Step 3d: Serve inline** — `MoldTrialService` thêm `FileEntity trialFile(Long fileId)` + `org.springframework.core.io.Resource download(Long fileId)`:
```java
@Override public FileEntity trialFile(Long fileId) {
    FileEntity f = customTrialFileMapper.findTrialFile(fileId);
    if (f == null) throw new ServiceException(HttpStatus.NOT_FOUND, "Trial file not found: " + fileId);
    return f;
}
@Override public org.springframework.core.io.Resource download(Long fileId) {
    return new org.springframework.core.io.PathResource(storage.resolve(trialFile(fileId).getStoragePath()));
}
```
`MoldTrialController` thêm handler:
```java
@Operation(summary = "Xem/tải file đính kèm thử khuôn (ảnh inline)")
@PreAuthorize("hasAuthority('mold.view')")
@GetMapping(value = "${endpoint.mold_trial_file.download}")
public ResponseEntity<org.springframework.core.io.Resource> file(@PathVariable("fileId") Long fileId) {
    FileEntity meta = moldTrialService.trialFile(fileId);
    org.springframework.core.io.Resource res = moldTrialService.download(fileId);
    ContentDisposition cd = ContentDisposition.inline()
            .filename(meta.getOriginalName(), java.nio.charset.StandardCharsets.UTF_8).build();
    MediaType ct = meta.getContentType() != null ? MediaType.parseMediaType(meta.getContentType())
            : MediaType.APPLICATION_OCTET_STREAM;
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).contentType(ct).body(res);
}
```

- [ ] **Step 4: Pass** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` → PASS + `mvn test -pl application/api` toàn bộ PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be
git commit -m "feat(be): dinh kem anh/file thu khuon + serve inline"
```

---

## Task 6: FE — entities/trial + feature mold-trial (api + composable)

**Files:**
- Create: `mold-profile-fe/src/entities/trial/model/trial.ts` + `index.ts`
- Modify: `mold-profile-fe/src/entities/mold/model/mold.ts` (+plan dates MoldDetail)
- Create: `mold-profile-fe/src/features/mold-trial/api/moldTrialApi.ts`, `model/useMoldTrials.ts`, `index.ts`
- Test: `mold-profile-fe/src/features/mold-trial/api/moldTrialApi.spec.ts`

**Interfaces:**
- Produces: `MoldTrial`/`TrialFile`/`TrialType`/`TrialResult` types + `TRIAL_TYPE_LABEL` + `trialResultToBadgeCode`; `fetchTrials(moldId)`, `recordTrial(moldId, FormData)`, `fetchTrialFileBlob(fileId)`, `useMoldTrials(moldId)`.

- [ ] **Step 1: Test fail** — `moldTrialApi.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: vi.fn().mockResolvedValue({ data: { data: [{ id:1, seq:1, type:'trial', trialNo:1, files:[] }] } }) },
}))
import { fetchTrials } from './moldTrialApi'
describe('fetchTrials', () => {
  it('unwrap .data.data', async () => {
    const t = await fetchTrials(1)
    expect(t[0].trialNo).toBe(1)
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/api/moldTrialApi.spec.ts`.

- [ ] **Step 3a: entities/trial**

`trial.ts`:
```ts
export type TrialType = 'receive' | 'trial' | 'send' | 'fixed'
export type TrialResult = 'OK' | 'NG'
export interface TrialFile { fileId: number; originalName: string; contentType: string | null; isImage: boolean }
export interface MoldTrial {
  id: number; seq: number; type: TrialType; result?: TrialResult | null; trialNo?: number | null
  defects?: string | null; place?: string | null; note?: string | null
  eventDate: string; createdBy: string | null; files: TrialFile[]
}
export const TRIAL_TYPE_LABEL: Record<TrialType, string> = {
  receive: 'Nhận bàn giao từ nhà máy', trial: 'Ghi nhận thử khuôn', send: 'Gửi nhà máy sửa', fixed: 'Nhà máy sửa xong',
}
export function trialResultToBadgeCode(result: string | null | undefined): 'ok' | 'danger' | 'neutral' {
  if (result === 'OK') return 'ok'
  if (result === 'NG') return 'danger'
  return 'neutral'
}
```
`index.ts`: export type + const/helper.
`entities/mold/model/mold.ts`: thêm `planInspectDate?: string | null; planMpDate?: string | null` vào `MoldDetail`.

- [ ] **Step 3b: api + composable**

`moldTrialApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldTrial } from '@/entities/trial'
export async function fetchTrials(moldId: number): Promise<MoldTrial[]> {
  const { data } = await httpClient.get<{ data: MoldTrial[] }>(`/molds/${moldId}/trials`)
  return data.data
}
/** Ghi nhận thử khuôn (multipart). KHÔNG set Content-Type — axios tự đặt boundary từ FormData. */
export async function recordTrial(moldId: number, form: FormData): Promise<MoldTrial> {
  const { data } = await httpClient.post<{ data: MoldTrial }>(`/molds/${moldId}/trials`, form)
  return data.data
}
export async function fetchTrialFileBlob(fileId: number): Promise<Blob> {
  const { data } = await httpClient.get(`/mold-trial-files/${fileId}`, { responseType: 'blob' })
  return data as Blob
}
```
`useMoldTrials.ts`:
```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { fetchTrials, recordTrial } from '../api/moldTrialApi'
export function useMoldTrials(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))
  const query = useQuery({
    queryKey: ['mold-trials', idRef] as const,
    queryFn: () => fetchTrials(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })
  const record = useMutation({
    mutationFn: (form: FormData) => recordTrial(idRef.value, form),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['mold-trials', idRef.value] })
      qc.invalidateQueries({ queryKey: ['mold-activities', idRef.value] })
    },
  })
  return {
    trials: computed(() => query.data.value ?? []),
    isLoading: query.isLoading, isError: query.isError,
    record: (form: FormData) => record.mutateAsync(form),
    isRecording: record.isPending, recordError: record.error,
  }
}
```
`index.ts` (Task 6 CHỈ 2 export — `MoldTrialTab` thêm ở Task 10 để typecheck xanh độc lập):
```ts
export { fetchTrials, recordTrial, fetchTrialFileBlob } from './api/moldTrialApi'
export { useMoldTrials } from './model/useMoldTrials'
```

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/entities/trial src/entities/mold src/features/mold-trial
git commit -m "feat(fe): entities/trial + feature mold-trial (api + composable)"
```

---

## Task 7: FE — `TrialFileThumb` (xem ảnh inline auth-blob)

**Files:**
- Create: `mold-profile-fe/src/features/mold-trial/ui/TrialFileThumb.vue`
- Test: `mold-profile-fe/src/features/mold-trial/ui/TrialFileThumb.spec.ts`

**Interfaces:**
- Consumes: `fetchTrialFileBlob`, `TrialFile`.
- Produces: `TrialFileThumb` prop `{ file: TrialFile }` — ảnh: fetch blob→objectURL→`<img>` thumbnail, click→lightbox, revoke on unmount; không phải ảnh: chip tải.

- [ ] **Step 1: Test fail** — `TrialFileThumb.spec.ts`:
```ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
vi.mock('../api/moldTrialApi', () => ({ fetchTrialFileBlob: vi.fn().mockResolvedValue(new Blob(['x'])) }))
import TrialFileThumb from './TrialFileThumb.vue'
describe('TrialFileThumb', () => {
  beforeEach(() => {
    vi.stubGlobal('URL', { createObjectURL: vi.fn(() => 'blob:x'), revokeObjectURL: vi.fn() })
  })
  it('ảnh: fetch blob → img', async () => {
    const w = mount(TrialFileThumb, { props: { file: { fileId: 1, originalName: 'a.png', contentType: 'image/png', isImage: true } } })
    await flushPromises()
    expect(w.find('img').exists()).toBe(true)
    expect(w.find('img').attributes('src')).toBe('blob:x')
  })
  it('file thường: chip tên', () => {
    const w = mount(TrialFileThumb, { props: { file: { fileId: 2, originalName: 'bc.pdf', contentType: 'application/pdf', isImage: false } } })
    expect(w.text()).toContain('bc.pdf')
    expect(w.find('img').exists()).toBe(false)
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/TrialFileThumb.spec.ts`.

- [ ] **Step 3: Implement**

`TrialFileThumb.vue`:
```vue
<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import type { TrialFile } from '@/entities/trial'
import { fetchTrialFileBlob } from '../api/moldTrialApi'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ file: TrialFile }>()
const log = createLogger('trial-file')
const src = ref<string>('')
const failed = ref(false)
const lightbox = ref(false)

onMounted(async () => {
  if (!props.file.isImage) return
  try {
    const blob = await fetchTrialFileBlob(props.file.fileId)
    src.value = URL.createObjectURL(blob)
  } catch (err) {
    failed.value = true
    log.warn('loadImageFailed', { fileId: props.file.fileId, err })
  }
})
onUnmounted(() => {
  if (src.value) URL.revokeObjectURL(src.value)
})

async function download(): Promise<void> {
  try {
    const blob = await fetchTrialFileBlob(props.file.fileId)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url; a.download = props.file.originalName
    document.body.appendChild(a); a.click(); a.remove(); URL.revokeObjectURL(url)
  } catch (err) { log.warn('downloadFailed', { fileId: props.file.fileId, err }) }
}
</script>

<template>
  <!-- Ảnh: thumbnail bấm mở lightbox -->
  <template v-if="file.isImage">
    <button v-if="src" type="button" class="block h-20 w-20 overflow-hidden rounded border border-line" @click="lightbox = true">
      <img :src="src" :alt="file.originalName" class="h-full w-full object-cover" />
    </button>
    <div v-else-if="failed" class="flex h-20 w-20 items-center justify-center rounded border border-line text-[11px] text-muted">Ảnh lỗi</div>
    <div v-else class="h-20 w-20 animate-pulse rounded border border-line bg-surface" />
    <Teleport to="body">
      <div v-if="lightbox" class="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 p-6" @click="lightbox = false">
        <img :src="src" :alt="file.originalName" class="max-h-[90vh] max-w-[90vw] object-contain" />
      </div>
    </Teleport>
  </template>
  <!-- File thường: chip tải -->
  <button v-else type="button" class="flex items-center gap-1.5 rounded border border-line px-2 py-1 text-[12px] text-ink hover:bg-surface" @click="download">
    <span class="material-symbols-outlined text-[16px]">description</span>{{ file.originalName }}
  </button>
</template>
```

- [ ] **Step 4: Pass + typecheck** — spec PASS (2/2); `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial/ui/TrialFileThumb.vue src/features/mold-trial/ui/TrialFileThumb.spec.ts
git commit -m "feat(fe): TrialFileThumb xem anh inline (fetch blob auth) + lightbox"
```

---

## Task 8: FE — `TrialTimeline`

**Files:**
- Create: `mold-profile-fe/src/features/mold-trial/ui/TrialTimeline.vue`
- Test: `mold-profile-fe/src/features/mold-trial/ui/TrialTimeline.spec.ts`

**Interfaces:**
- Consumes: `MoldTrial`, `TRIAL_TYPE_LABEL`, `trialResultToBadgeCode`, `StatusBadge`, `TrialFileThumb`.
- Produces: `TrialTimeline` props `{ trials: MoldTrial[]; loading: boolean }`.

- [ ] **Step 1: Test fail** — `TrialTimeline.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./TrialFileThumb.vue', () => ({ default: { name: 'TrialFileThumb', props: ['file'], template: '<div class="thumb-stub" />' } }))
import TrialTimeline from './TrialTimeline.vue'
import type { MoldTrial } from '@/entities/trial'
const trials: MoldTrial[] = [
  { id:1, seq:1, type:'trial', result:'NG', trialNo:1, defects:'Ba via\nThiếu nhựa', eventDate:'2026-08-01', createdBy:'e1', files:[{fileId:1,originalName:'a.png',contentType:'image/png',isImage:true}] },
]
describe('TrialTimeline', () => {
  it('render T{n} + badge NG + defects + thumb', () => {
    const w = mount(TrialTimeline, { props: { trials, loading: false } })
    const text = w.text()
    expect(text).toContain('T1')
    expect(text).toContain('Ba via')
    expect(w.find('.thumb-stub').exists()).toBe(true)
  })
  it('rỗng', () => {
    const w = mount(TrialTimeline, { props: { trials: [], loading: false } })
    expect(w.text()).toContain('Chưa có ghi nhận')
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/TrialTimeline.spec.ts`.

- [ ] **Step 3: Implement**

`TrialTimeline.vue`:
```vue
<script setup lang="ts">
import type { MoldTrial } from '@/entities/trial'
import { TRIAL_TYPE_LABEL, trialResultToBadgeCode } from '@/entities/trial'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import TrialFileThumb from './TrialFileThumb.vue'

defineProps<{ trials: MoldTrial[]; loading: boolean }>()

function title(t: MoldTrial): string {
  const base = TRIAL_TYPE_LABEL[t.type]
  return t.type === 'trial' && t.trialNo ? `T${t.trialNo} · ${base}` : base
}
function fmt(d: string): string {
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return d
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(dt.getDate())}/${p(dt.getMonth() + 1)}/${dt.getFullYear()}`
}
function defectLines(defects: string | null | undefined): string[] {
  return defects ? defects.split('\n').map((s) => s.trim()).filter(Boolean) : []
}
</script>

<template>
  <div class="flex flex-col">
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!trials.length" class="text-sm text-muted">Chưa có ghi nhận thử khuôn.</p>
    <div v-for="t in trials" :key="t.id" class="relative flex gap-3 border-l border-line pb-4 pl-4 last:pb-0">
      <span class="absolute -left-[4.5px] top-1.5 size-2 rounded-full bg-brand-500" />
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-[13px] font-semibold text-ink">{{ title(t) }}</span>
          <StatusBadge v-if="t.result" kind="status" :code="trialResultToBadgeCode(t.result)" :label="t.result" />
          <span class="text-[11px] text-muted">{{ fmt(t.eventDate) }}<template v-if="t.createdBy"> · {{ t.createdBy }}</template></span>
        </div>
        <ul v-if="defectLines(t.defects).length" class="mt-1 flex flex-col gap-0.5">
          <li v-for="(d, i) in defectLines(t.defects)" :key="i" class="text-[12px] text-ink-soft">• {{ d }}</li>
        </ul>
        <p v-if="t.place" class="mt-1 text-[12px] text-ink-soft">Nơi sửa: {{ t.place }}</p>
        <p v-if="t.note" class="mt-1 text-[12px] text-ink-soft">{{ t.note }}</p>
        <div v-if="t.files.length" class="mt-2 flex flex-wrap gap-2">
          <TrialFileThumb v-for="f in t.files" :key="f.fileId" :file="f" />
        </div>
      </div>
    </div>
  </div>
</template>
```

- [ ] **Step 4: Pass + typecheck** — spec PASS (2/2); `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial/ui/TrialTimeline.vue src/features/mold-trial/ui/TrialTimeline.spec.ts
git commit -m "feat(fe): TrialTimeline (T{n} + badge OK/NG + defects + file thumb)"
```

---

## Task 9: FE — `TrialRecordModal` (form theo type + multi-file preview)

**Files:**
- Create: `mold-profile-fe/src/features/mold-trial/ui/TrialRecordModal.vue`
- Test: `mold-profile-fe/src/features/mold-trial/ui/TrialRecordModal.spec.ts`

**Interfaces:**
- Consumes: `TrialType`, `ModalShell`, `AppSelect`, `AppInput`, `AppButton`.
- Produces: `TrialRecordModal` props `{ open: boolean; type: TrialType }` + emit `{ close: []; submit: [FormData] }`. Field theo type; multi-file local preview; nút Lưu build FormData emit submit.

- [ ] **Step 1: Test fail** — `TrialRecordModal.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import TrialRecordModal from './TrialRecordModal.vue'
const stubs = {
  ModalShell: { props:['open','title','width'], template:'<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>' },
  AppSelect: { props:['items','modelValue'], template:'<select class="appselect" />' },
  AppInput: { props:['modelValue'], template:'<input class="appinput" />' },
  AppButton: { template:'<button><slot /></button>' },
}
describe('TrialRecordModal', () => {
  it('type=trial: hiện result + defects', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial' }, global: { stubs } })
    expect(w.text()).toContain('Kết quả')
    expect(w.text()).toContain('lỗi')
  })
  it('type=send: hiện Nơi sửa, không result', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'send' }, global: { stubs } })
    expect(w.text()).toContain('Nơi sửa')
    expect(w.text()).not.toContain('Kết quả')
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/TrialRecordModal.spec.ts`.

- [ ] **Step 3: Implement**

`TrialRecordModal.vue`:
```vue
<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import type { TrialType } from '@/entities/trial'
import { TRIAL_TYPE_LABEL } from '@/entities/trial'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'

const props = defineProps<{ open: boolean; type: TrialType; submitting?: boolean }>()
const emit = defineEmits<{ close: []; submit: [FormData] }>()

const isTrial = computed(() => props.type === 'trial')
const isSend = computed(() => props.type === 'send')

function today(): string {
  const d = new Date(); const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
const result = ref<string>('OK')
const defects = ref('')
const place = ref('')
const note = ref('')
const eventDate = ref(today())
const files = ref<File[]>([])
const previews = ref<{ name: string; url: string | null }[]>([])

// Reset khi mở lại
watch(() => props.open, (o) => {
  if (o) { result.value = 'OK'; defects.value = ''; place.value = ''; note.value = ''; eventDate.value = today(); clearFiles() }
})
function onFiles(e: Event): void {
  const list = (e.target as HTMLInputElement).files
  if (!list) return
  for (const f of Array.from(list)) {
    files.value.push(f)
    previews.value.push({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null })
  }
  ;(e.target as HTMLInputElement).value = ''
}
function removeFile(i: number): void {
  const p = previews.value[i]; if (p?.url) URL.revokeObjectURL(p.url)
  files.value.splice(i, 1); previews.value.splice(i, 1)
}
function clearFiles(): void {
  previews.value.forEach((p) => p.url && URL.revokeObjectURL(p.url))
  files.value = []; previews.value = []
}
function onSubmit(): void {
  const fd = new FormData()
  fd.append('type', props.type)
  if (isTrial.value) { fd.append('result', result.value); if (defects.value) fd.append('defects', defects.value) }
  if (isSend.value && place.value) fd.append('place', place.value)
  if (note.value) fd.append('note', note.value)
  fd.append('eventDate', eventDate.value)
  files.value.forEach((f) => fd.append('files', f))
  emit('submit', fd)
}
const RESULT_ITEMS = [{ value: 'OK', label: 'OK — Đạt' }, { value: 'NG', label: 'NG — Không đạt' }]
</script>

<template>
  <ModalShell :open="open" :title="TRIAL_TYPE_LABEL[type]" :width="560" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <div v-if="isTrial" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Kết quả *</label>
        <AppSelect v-model="result" :items="RESULT_ITEMS" />
      </div>
      <div v-if="isTrial && result === 'NG'" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Các lỗi NG (mỗi dòng một lỗi)</label>
        <textarea v-model="defects" rows="3" placeholder="Ba via tại đường phân khuôn&#10;Thiếu nhựa góc R"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>
      <div v-if="isSend" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Nơi sửa</label>
        <AppInput v-model="place" placeholder="Xưởng cơ khí khuôn HTMP — Tổ sửa khuôn 2" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ngày</label>
        <AppInput v-model="eventDate" type="date" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
        <textarea v-model="note" rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>
      <div class="flex flex-col gap-2">
        <label class="text-xs font-semibold text-ink-soft">Ảnh / file đính kèm</label>
        <input type="file" multiple accept="image/*,.pdf,.doc,.docx,.xls,.xlsx" class="text-sm" @change="onFiles" />
        <div v-if="previews.length" class="flex flex-wrap gap-2">
          <div v-for="(p, i) in previews" :key="i" class="relative">
            <img v-if="p.url" :src="p.url" :alt="p.name" class="h-16 w-16 rounded border border-line object-cover" />
            <div v-else class="flex h-16 w-16 items-center justify-center rounded border border-line px-1 text-center text-[10px] text-muted">{{ p.name }}</div>
            <button type="button" aria-label="Bỏ file"
              class="absolute -right-1.5 -top-1.5 flex size-4 items-center justify-center rounded-full bg-error text-[10px] text-white"
              @click="removeFile(i)">×</button>
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <AppButton variant="secondary" @click="emit('close')">Hủy</AppButton>
      <AppButton variant="primary" :loading="submitting" @click="onSubmit">Lưu</AppButton>
    </template>
  </ModalShell>
</template>
```

- [ ] **Step 4: Pass + typecheck** — spec PASS (2/2); `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial/ui/TrialRecordModal.vue src/features/mold-trial/ui/TrialRecordModal.spec.ts
git commit -m "feat(fe): TrialRecordModal (field theo type + multi-file preview)"
```

---

## Task 10: FE — `MoldTrialTab` (4 nút gate stage + timeline + record wiring)

**Files:**
- Create: `mold-profile-fe/src/features/mold-trial/ui/MoldTrialTab.vue`
- Modify: `mold-profile-fe/src/features/mold-trial/index.ts` (+MoldTrialTab)
- Test: `mold-profile-fe/src/features/mold-trial/ui/MoldTrialTab.spec.ts`

**Interfaces:**
- Consumes: `useMoldTrials`, `TrialTimeline`, `TrialRecordModal`, `AppButton`, `TrialType`.
- Produces: `MoldTrialTab` props `{ moldId: number; stage?: string }`.

- [ ] **Step 1: Test fail** — `MoldTrialTab.spec.ts`:
```ts
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('../model/useMoldTrials', () => ({
  useMoldTrials: () => ({
    trials: { value: [] }, isLoading: { value: false }, isError: { value: false },
    record: vi.fn(), isRecording: { value: false }, recordError: { value: null },
  }),
}))
vi.mock('./TrialTimeline.vue', () => ({ default: { name:'TrialTimeline', props:['trials','loading'], template:'<div class="tl-stub" />' } }))
vi.mock('./TrialRecordModal.vue', () => ({ default: { name:'TrialRecordModal', props:['open','type'], template:'<div />' } }))
import MoldTrialTab from './MoldTrialTab.vue'
describe('MoldTrialTab', () => {
  beforeEach(() => vi.stubGlobal('useToast', () => ({ add: vi.fn() })))
  it('stage=develop: hiện 4 nút', () => {
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    expect(w.text()).toContain('Nhận bàn giao')
    expect(w.text()).toContain('Ghi nhận thử khuôn')
    expect(w.text()).toContain('Gửi nhà máy sửa')
    expect(w.text()).toContain('Nhà máy sửa xong')
  })
  it('stage=production: ẩn nút (chỉ xem)', () => {
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'production' } })
    expect(w.text()).not.toContain('Nhận bàn giao')
    expect(w.find('.tl-stub').exists()).toBe(true)
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/MoldTrialTab.spec.ts`.

- [ ] **Step 3: Implement**

`MoldTrialTab.vue`:
```vue
<script setup lang="ts">
import { ref, computed } from 'vue'
import type { TrialType } from '@/entities/trial'
import { useMoldTrials } from '../model/useMoldTrials'
import TrialTimeline from './TrialTimeline.vue'
import TrialRecordModal from './TrialRecordModal.vue'
import AppButton from '@/shared/components/AppButton.vue'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ moldId: number; stage?: string }>()
const log = createLogger('mold-trial')
const toast = useToast()

const { trials, isLoading, record, isRecording } = useMoldTrials(() => props.moldId)

// Chỉ ghi nhận khi khuôn còn phát triển (develop/handover).
const canRecord = computed(() => props.stage === 'develop' || props.stage === 'handover')

const modalOpen = ref(false)
const modalType = ref<TrialType>('receive')
const ACTIONS: { type: TrialType; label: string }[] = [
  { type: 'receive', label: '＋ Nhận bàn giao từ nhà máy' },
  { type: 'trial', label: '＋ Ghi nhận thử khuôn (OK/NG)' },
  { type: 'send', label: '＋ Gửi nhà máy sửa' },
  { type: 'fixed', label: '＋ Nhà máy sửa xong' },
]
function open(type: TrialType): void { modalType.value = type; modalOpen.value = true }
async function onSubmit(form: FormData): Promise<void> {
  try {
    await record(form)
    modalOpen.value = false
    toast.add({ title: 'Đã ghi nhận thử khuôn', color: 'success' })
  } catch (err) {
    log.warn('recordFailed', { moldId: props.moldId, err })
    toast.add({ title: 'Ghi nhận thất bại', color: 'error' })
  }
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <div v-if="canRecord" class="flex flex-wrap gap-2">
      <AppButton v-for="a in ACTIONS" :key="a.type" variant="secondary" @click="open(a.type)">{{ a.label }}</AppButton>
    </div>
    <TrialTimeline :trials="trials" :loading="isLoading" />
    <TrialRecordModal
      v-if="modalOpen"
      :open="modalOpen"
      :type="modalType"
      :submitting="isRecording"
      @close="modalOpen = false"
      @submit="onSubmit"
    />
  </div>
</template>
```
`index.ts`: thêm `export { default as MoldTrialTab } from './ui/MoldTrialTab.vue'`.

- [ ] **Step 4: Pass + typecheck** — spec PASS (2/2); `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial
git commit -m "feat(fe): MoldTrialTab (4 nut gate stage + timeline + record modal)"
```

---

## Task 11: FE — Wire vào MoldFormModal + plan dates + pass stage (verify cuối)

**Files:**
- Modify: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue`, `.spec.ts`; `src/pages/MoldListPage.vue`; `src/shared/validation/moldSchema.ts`; `src/features/mold-form/model/mapMoldToForm.ts`
- Test: cập nhật `MoldFormModal.spec.ts`

**Interfaces:**
- Consumes: `MoldTrialTab` (Task 10), plan-date fields.
- Produces: modal tab trial = `MoldTrialTab`; prop `stage?`; form có 2 field kế hoạch.

- [ ] **Step 1: Cập nhật test**

`MoldFormModal.spec.ts`: mock `@/features/mold-trial` (`MoldTrialTab` stub) cạnh mock mold-history; sửa test tab trial: bấm tab thứ 3 → thấy MoldTrialTab stub (KHÔNG còn "sẽ bổ sung"):
```ts
vi.mock('@/features/mold-trial', () => ({
  MoldTrialTab: { name: 'MoldTrialTab', props: ['moldId', 'stage'], template: '<div class="trial-stub" />' },
}))
```
Trong test "chuyển tab Thử khuôn": thay assert `'sẽ bổ sung'` bằng `expect(w.find('.trial-stub').exists()).toBe(true)`.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts` → FAIL (chưa wire).

- [ ] **Step 3a: MoldFormModal** — import `import { MoldTrialTab } from '@/features/mold-trial'` (cạnh mold-history import). Thêm prop `stage?: string` vào `defineProps`. Thay placeholder trial (khối `v-if="isEditExisting && activeTab === 'trial'"`) bằng:
```vue
<div v-if="isEditExisting && activeTab === 'trial'">
  <MoldTrialTab :mold-id="props.moldId!" :stage="props.stage" />
</div>
```
Thêm section "Kế hoạch" vào `MOLD_INFO_SECTIONS` (vd sau "Tiếp nhận & vị trí"):
```ts
  { title: 'Kế hoạch', fields: [
    { key: 'planInspectDate', label: 'Hạn kiểm tra', date: true },
    { key: 'planMpDate', label: 'Hạn bàn giao / chạy MP', date: true },
  ] },
```

- [ ] **Step 3b: moldSchema + mapMoldToForm** — `moldSchema.ts`: thêm `planInspectDate: optText, planMpDate: optText` vào z.object + `'planInspectDate','planMpDate'` vào mảng `keys` của `emptyMoldForm()`. `mapMoldToForm.ts`: thêm `planInspectDate: toDateInput(m.planInspectDate), planMpDate: toDateInput(m.planMpDate)`.

- [ ] **Step 3c: MoldListPage** — thêm `const editStage = ref<string>()`; trong `openEdit` set `editStage.value = detail.stage`; template `<MoldFormModal ... :stage="editStage" />`.

- [ ] **Step 4: Pass + verify cuối**

`npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts` → PASS. `npm run typecheck` → PASS. `npm test -- --run` → toàn bộ PASS. `npm run build` → PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-form src/pages/MoldListPage.vue src/shared/validation/moldSchema.ts
git commit -m "feat(fe): wire MoldTrialTab vao modal + field ke hoach + pass stage"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/docs/DATABASE.md` — bảng `mold_trials`/`mold_trial_files` + cột `plan_inspect_date`/`plan_mp_date`; migration mới vào bảng lịch sử.
- `mold-profile-be/CLAUDE.md` — endpoint `/molds/{id}/trials` + `/mold-trial-files/{id}`; enum `EMoldTrialType`; `EActivityEntityType.MOLD_TRIAL`; tái dùng `files` cho trial.
- `mold-profile-fe/CLAUDE.md` — feature `mold-trial` (tab thử khuôn NMD thật thay placeholder); `entities/trial`; MoldFormModal thêm prop `stage` + field kế hoạch.

## Self-check khi review
- Tái dùng `files` (không tạo bảng file mới); upload sync (không 2 pha); serve inline (content-type thật + verify thuộc trial).
- seq/trial_no đúng (chỉ type=trial tăng T); multipart theo pattern @ModelAttribute; RBAC mold.view/mold.edit seed đủ 3 route.
- FE: axios multipart không set Content-Type; ảnh fetch blob + revoke; MoldFormModal contract cũ giữ (stage additive); MoldFormModal.spec cập nhật.
- `mvn test -pl application/api` + `npm run build` xanh; KHÔNG commit `components.d.ts`.

## Ngoài phạm vi (→ slice 3/4)
Bàn giao→MP chuyển stage (slice 3); Dashboard KPI Khuôn mới (slice 4); sửa/xóa event; số hóa checksheet.
