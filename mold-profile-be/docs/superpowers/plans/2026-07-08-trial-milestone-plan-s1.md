# Kế hoạch mốc thử khuôn — SLICE 1 (Model + config) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bỏ 2 cột kế hoạch cũ (`plan_inspect_date`/`plan_mp_date`) và dựng nền lịch mốc cấu hình được: bảng `mold_milestones` + API `GET/PUT /molds/{id}/milestones` (bulk upsert theo `code`) + editor mốc trong form tạo/sửa khuôn.

**Architecture:** BE bám mẫu sub-resource `mold_products` (controller SpEL + service `*Criteria`/soft-delete + generated mapper). FE bám mẫu `ProductChips` (editor động, create gom-local rồi lưu-sau, edit lưu qua composable). Không link trial→actual (S2), timeline (S3), delay dashboard (S4) trong slice này. `actual_date`/`trial_id` có trong bảng nhưng S1 CHƯA set.

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test)+PostgreSQL(prod). FE Vue 3.5 + Vite + TanStack Query + zod + vitest.

## Global Constraints

- **Spec:** `mold-profile-be/docs/superpowers/specs/2026-07-08-trial-milestone-plan-design.md`. Bảng `mold_milestones` (§2.1): `id · mold_id FK molds · code VARCHAR(30) NOT NULL · label VARCHAR(100) · seq INT NOT NULL · plan_date DATE · actual_date DATE · trial_id BIGINT FK mold_trials · note VARCHAR(255) · audit · del_flag`.
- **Mốc đỏ (`late`)** = `(actual_date IS NOT NULL AND actual_date > plan_date) OR (actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE)` — suy runtime (SQL CASE), KHÔNG lưu cột.
- **API:** `GET /molds/{id}/milestones` (`mold.view`) → list order `seq ASC`, mỗi item `{id,code,label,seq,planDate,actualDate,trialId,late}`. `PUT /molds/{id}/milestones` (`mold.edit`) **bulk upsert theo code**: code trùng → UPDATE label/seq/plan_date (GIỮ actual_date/trial_id); code mới → INSERT; code vắng → soft-delete. Trả list sau lưu.
- **SQL H2-safe:** `CURRENT_DATE`, không `FILTER`. Custom mapper **resultMap tường minh**. Migration timestamp > `20260708110000`, format `-- //`+`-- //@UNDO`, seed route servletPath + `WHERE NOT EXISTS` (prod) + `data.sql` (test, permission 4=mold.view/6=mold.edit).
- **Generate entity:** thêm `<table>` vào `generatorConfig.xml` rồi `cd mybatis-generator && mvn mybatis-generator:generate` (CẦN DB local + migration đã apply; xóa XML cũ trước khi generate; sau generate CHỈ giữ file `MoldMilestone*` mới, revert file khác).
- **FE:** editor động bám `ProductChips` (create gom-local → lưu trong `onSaved`; edit lưu qua composable). Ngày dùng `<AppInput type="date">`. KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild module hand-edit rồi `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build` (cwd `mold-profile-fe/`).

---

## File Structure

**Backend:**
- `mybatis-schema-migration/.../scripts/20260708120000_drop_plan_dates.sql` + `...130000_create_mold_milestones.sql` — **tạo**.
- `entity/.../generator/Mold.java` + `persistence/.../dao/generator/MoldMapper.xml` — **sửa** (gỡ plan cols, hand-edit).
- `dto/.../mold/request/{MoldCreateRequest,MoldUpdateRequest}.java` + `dxo/{MoldCreateDxo,MoldUpdateDxo}.java` + `response/MoldResponse.java` — **sửa** (gỡ plan dates).
- `mybatis-generator/generatorConfig.xml` — **sửa** (+mold_milestones); `entity/.../generator/MoldMilestone*.java` + `persistence/.../dao/generator/MoldMilestoneMapper.*` — **generate**.
- `entity/.../projection/MoldMilestoneView.java` — **tạo**; `persistence/.../dao/custom/CustomMoldMilestoneMapper.{java,xml}` — **tạo**.
- `dto/.../mold/milestone/{request,dxo,response}/*` — **tạo**.
- `business-interface/.../service/mold/MoldMilestoneService.java` + impl — **tạo**.
- `application/api/.../controller/mold/MoldMilestoneController.java` + `resources/endpoint.yml` — **tạo/sửa**.
- test `schema.sql`/`data.sql` + `MoldControllerIntegrationTest.java` (gỡ roundtrip test) + `MoldMilestoneControllerIntegrationTest.java` (tạo).

**Frontend:**
- `src/shared/validation/moldSchema.ts` + `src/features/mold-form/model/mapMoldToForm.ts` + `src/entities/mold/model/mold.ts` — **sửa** (gỡ plan dates).
- `src/features/mold-milestone/{api,model,ui,index}` — **tạo**.
- `src/features/mold-form/ui/MoldFormModal.vue` + `.spec.ts` — **sửa** (thay section Kế hoạch + wire).

---

## Task 1: BE — Gỡ plan dates cũ

**Files:**
- Create: migration `.../scripts/20260708120000_drop_plan_dates.sql`
- Modify: `entity/.../generator/Mold.java`, `persistence/.../dao/generator/MoldMapper.xml`, `dto/.../mold/request/MoldCreateRequest.java`+`MoldUpdateRequest.java`, `dxo/MoldCreateDxo.java`+`MoldUpdateDxo.java`, `response/MoldResponse.java`, test `schema.sql`
- Test: `MoldControllerIntegrationTest.java` (gỡ test `createAndDetailRoundtripPlanDates`)

**Interfaces:**
- Produces: `molds` không còn `plan_inspect_date`/`plan_mp_date`; các DTO/entity không còn 2 field.

- [ ] **Step 1: Gỡ test cũ + chạy để xác nhận baseline**

Xóa test `createAndDetailRoundtripPlanDates()` trong `MoldControllerIntegrationTest.java` (test gửi/assert planInspectDate/planMpDate — sẽ vô nghĩa sau khi gỡ). Chạy `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` → còn PASS (đã bỏ test đó).

- [ ] **Step 2: Migration DROP** — `20260708120000_drop_plan_dates.sql`:
```sql
-- // drop_plan_dates
-- Bỏ 2 mốc kế hoạch đơn — thay bằng lịch mốc cấu hình (mold_milestones).
ALTER TABLE molds DROP COLUMN IF EXISTS plan_mp_date;
ALTER TABLE molds DROP COLUMN IF EXISTS plan_inspect_date;
-- //@UNDO
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_inspect_date DATE;
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_mp_date DATE;
```

- [ ] **Step 3: Hand-remove khỏi entity + mapper + DTO + test schema**
  - `Mold.java`: xóa 2 field `private Date planInspectDate;` + `private Date planMpDate;` và 2 dòng `Column`: `planInspectDate("plan_inspect_date",...)` + `planMpDate("plan_mp_date",...)`.
  - `MoldMapper.xml`: xóa MỌI dòng chứa `plan_inspect_date`/`plan_mp_date`/`planInspectDate`/`planMpDate` — có **8 khối** (BaseResultMap, Base_Column_List, insert cột+values, insertSelective `<if>` cột+values, updateByExampleSelective `<if>`, updateByExample, updateByPrimaryKeySelective `<if>`, updateByPrimaryKey). Xóa cả cặp (2 token/khối). Grep xác nhận 0 kết quả sau khi xóa.
  - `MoldCreateRequest.java`+`MoldUpdateRequest.java`: xóa `private Date planInspectDate;` + `private Date planMpDate;`.
  - `MoldCreateDxo.java`+`MoldUpdateDxo.java`: dòng `private Date receiveDate, planInspectDate, planMpDate;` → `private Date receiveDate;`.
  - `MoldResponse.java` (MoldData): `private Date receiveDate, planInspectDate, planMpDate, lastProdDate, lastMaintDate, createdAt, updatedAt;` → bỏ `planInspectDate, planMpDate,`.
  - test `schema.sql`: xóa `plan_inspect_date    DATE,` + `plan_mp_date         DATE,` trong CREATE TABLE molds.

- [ ] **Step 4: Verify** — rebuild + test:
```
mvn install -DskipTests -q -pl entity,dto,persistence -am
mvn test -pl application/api -Dtest=MoldControllerIntegrationTest
```
→ PASS (không còn tham chiếu plan dates; build xanh). Grep `plan_inspect_date\|plan_mp_date` trong `mold-profile-be/{entity,dto,persistence}` = rỗng.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/entity mold-profile-be/dto mold-profile-be/persistence mold-profile-be/application/api/src/test
git commit -m "feat(be): go 2 cot plan date cu (plan_inspect_date/plan_mp_date) — thay bang lich moc"
```

---

## Task 2: BE — Bảng `mold_milestones` + generate entity

**Files:**
- Create: migration `.../scripts/20260708130000_create_mold_milestones.sql`
- Modify: `mybatis-generator/generatorConfig.xml`, test `schema.sql`, test `data.sql` (seed route)
- Generate: `entity/.../generator/MoldMilestone*.java` + `persistence/.../dao/generator/MoldMilestoneMapper.{java,xml}`

**Interfaces:**
- Produces: bảng `mold_milestones` + entity `MoldMilestone`/`MoldMilestoneMapper`; route `/molds/{id}/milestones` seed.

- [ ] **Step 1: Migration** — `20260708130000_create_mold_milestones.sql`:
```sql
-- // create_mold_milestones
CREATE TABLE IF NOT EXISTS mold_milestones (
    id          BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id     BIGINT NOT NULL REFERENCES molds(mold_id),
    code        VARCHAR(30) NOT NULL,
    label       VARCHAR(100),
    seq         INT NOT NULL,
    plan_date   DATE,
    actual_date DATE,
    trial_id    BIGINT REFERENCES mold_trials(id),
    note        VARCHAR(255),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag    SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS mold_milestones_mold_idx ON mold_milestones (mold_id) WHERE del_flag = 0;

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET', '/molds/{id}/milestones', 'mold.view'),
    ('PUT', '/molds/{id}/milestones', 'mold.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method=routes.m AND rp.path_pattern=routes.p);
-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern = '/molds/{id}/milestones';
DROP TABLE IF EXISTS mold_milestones;
```

- [ ] **Step 2: Test schema + seed route**

`schema.sql` (H2 — bỏ FK/partial index):
```sql
CREATE TABLE mold_milestones ( id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id BIGINT NOT NULL, code VARCHAR(30) NOT NULL, label VARCHAR(100), seq INT NOT NULL,
    plan_date DATE, actual_date DATE, trial_id BIGINT, note VARCHAR(255),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0 );
CREATE INDEX mold_milestones_mold_idx ON mold_milestones (mold_id);
```
`data.sql` seed route (cạnh route /molds khác): `('GET','/molds/{id}/milestones',4,'system','system'), ('PUT','/molds/{id}/milestones',6,'system','system')`.

- [ ] **Step 3: generatorConfig + generate**

`generatorConfig.xml` thêm (cạnh mold_trials):
```xml
<table tableName="mold_milestones" domainObjectName="MoldMilestone" mapperName="MoldMilestoneMapper">
    <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
```
Apply migration local + generate:
```
# DB local sống + apply migration: cd mybatis-schema-migration && mvn migration:up -Dmigration.env=local "-Duser.timezone=Asia/Ho_Chi_Minh"
cd mybatis-generator && mvn mybatis-generator:generate "-Duser.timezone=Asia/Ho_Chi_Minh"
```
→ sinh `MoldMilestone`/`MoldMilestoneCriteria`/`MoldMilestoneMapper`(.java+.xml). **CHỈ giữ file `MoldMilestone*` mới**; nếu generator đụng file entity/mapper khác (Mold, User…) → `git checkout --` revert về bản đã hand-edit (giữ Mold không plan cols). Nếu DB local không sống → BLOCKED, báo coordinator.

- [ ] **Step 4: Verify** — `mvn -q -pl entity,persistence -am test-compile` OK + `mvn install -DskipTests -q -pl entity,dto,persistence -am` + `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/mybatis-generator mold-profile-be/entity mold-profile-be/persistence mold-profile-be/application/api/src/test
git commit -m "feat(be): bang mold_milestones + generate entity + seed route"
```

---

## Task 3: BE — API `GET/PUT /molds/{id}/milestones`

**Files:**
- Create: `entity/.../projection/MoldMilestoneView.java`, `persistence/.../dao/custom/CustomMoldMilestoneMapper.{java,xml}`, `dto/.../mold/milestone/request/SaveMilestonesRequest.java`+`MilestoneItem.java`, `dto/.../mold/milestone/dxo/SaveMilestonesDxo.java`, `dto/.../mold/milestone/response/MilestoneListResponse.java`, `business-interface/.../mold/MoldMilestoneService.java`+impl, `application/api/.../controller/mold/MoldMilestoneController.java`
- Modify: `resources/endpoint.yml`
- Test: `MoldMilestoneControllerIntegrationTest.java` (tạo)

**Interfaces:**
- Consumes: `MoldMilestone`/`MoldMilestoneMapper`/`MoldMilestoneCriteria` (Task 2).
- Produces: `GET/PUT /molds/{id}/milestones`. `MoldMilestoneService.list(moldId)`, `save(SaveMilestonesDxo)`.

- [ ] **Step 1: Test fail** — `MoldMilestoneControllerIntegrationTest.java` (helper token từ `MoldControllerIntegrationTest`, `@AfterEach` xóa `mold_milestones WHERE mold_id IN (1,2)`):
```java
@Test
void putThenGetMilestones() throws Exception {
    String body = "{\"milestones\":[{\"code\":\"T0\",\"label\":\"Nhận\",\"planDate\":\"2026-08-01\"},"
            + "{\"code\":\"T1\",\"planDate\":\"2026-07-01\"}]}"; // T1 plan quá khứ → late
    mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                    .contentType(MediaType.APPLICATION_JSON).content(body)
                    .header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].code").value("T0")) // order seq
            .andExpect(jsonPath("$.data[1].code").value("T1"))
            .andExpect(jsonPath("$.data[1].late").value(true)); // chưa làm + plan quá hạn
    // PUT lại bỏ T1 → soft-delete
    mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"milestones\":[{\"code\":\"T0\",\"planDate\":\"2026-08-01\"}]}")
                    .header("Authorization","Bearer "+admin()))
            .andExpect(jsonPath("$.data.length()").value(1));
}
@Test
void putDeniedWithoutEdit() throws Exception {
    mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"milestones\":[]}")
                    .header("Authorization","Bearer "+noMoldPermission()))
            .andExpect(status().isForbidden());
}
```

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest` → FAIL.

- [ ] **Step 3a: Projection + custom mapper**

`MoldMilestoneView.java` (`entity/.../projection/`):
```java
package vn.htmp.moldprofile.entity.projection;
import lombok.Data;
import java.util.Date;
/** 1 mốc + cờ late suy runtime (SQL CASE). */
@Data
public class MoldMilestoneView {
    private Long id; private String code; private String label; private Integer seq;
    private Date planDate; private Date actualDate; private Long trialId; private Integer late;
}
```
`CustomMoldMilestoneMapper.java`:
```java
public interface CustomMoldMilestoneMapper {
    java.util.List<vn.htmp.moldprofile.entity.projection.MoldMilestoneView> findByMold(@org.apache.ibatis.annotations.Param("moldId") Long moldId);
}
```
`CustomMoldMilestoneMapper.xml`:
```xml
<mapper namespace="vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMilestoneMapper">
    <resultMap id="ViewResult" type="vn.htmp.moldprofile.entity.projection.MoldMilestoneView">
        <result column="id" property="id" jdbcType="BIGINT"/>
        <result column="code" property="code" jdbcType="VARCHAR"/>
        <result column="label" property="label" jdbcType="VARCHAR"/>
        <result column="seq" property="seq" jdbcType="INTEGER"/>
        <result column="plan_date" property="planDate" jdbcType="DATE"/>
        <result column="actual_date" property="actualDate" jdbcType="DATE"/>
        <result column="trial_id" property="trialId" jdbcType="BIGINT"/>
        <result column="late" property="late" jdbcType="INTEGER"/>
    </resultMap>
    <select id="findByMold" resultMap="ViewResult">
        SELECT id, code, label, seq, plan_date, actual_date, trial_id,
               CASE WHEN (actual_date IS NOT NULL AND actual_date &gt; plan_date)
                      OR (actual_date IS NULL AND plan_date IS NOT NULL AND plan_date &lt; CURRENT_DATE)
                    THEN 1 ELSE 0 END AS late
        FROM mold_milestones
        WHERE mold_id = #{moldId} AND del_flag = 0
        ORDER BY seq ASC
    </select>
</mapper>
```

- [ ] **Step 3b: DTO**

`MilestoneItem.java` (`dto/.../mold/milestone/request/`) — `@Data`: `@RequiredNotBlank @Size(max=30) String code; @Size(max=100) String label; @DateTimeFormat(pattern="yyyy-MM-dd") java.util.Date planDate;` (import `org.springframework.format.annotation.DateTimeFormat` — @RequestBody JSON: Jackson parse ISO, KHÔNG cần DateTimeFormat cho JSON; nhưng để đồng nhất giữ String→Date qua Jackson, dùng `@JsonFormat(pattern="yyyy-MM-dd")`).
> Vì PUT dùng `@RequestBody` (JSON) → Jackson parse date. Thêm `@com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd")` trên `planDate` để nhận `"2026-08-01"`.

`SaveMilestonesRequest.java` — `@Data extends REQUEST`: `@Schema(hidden=true) Long moldId;` + `@Valid List<MilestoneItem> milestones;` + `toDxo()` copy (BeanUtils + copy list).
`SaveMilestonesDxo.java` — `@Data @EqualsAndHashCode(callSuper=true) extends DXO`: `Long moldId; List<MilestoneItem> milestones;` (tái dùng MilestoneItem), `toPrm()` return null.
`MilestoneListResponse.java` — `@Data @EqualsAndHashCode(callSuper=false) extends RESPONSE`: `@JsonProperty("data") List<MilestoneData> data; static of(List<MoldMilestoneView>)`; inner `MilestoneData{ Long id; String code; String label; Integer seq; Date planDate; Date actualDate; Long trialId; boolean late; }` + `static of(MoldMilestoneView v)` (late = `v.getLate()!=null && v.getLate()==1`).

- [ ] **Step 3c: Service**

`MoldMilestoneService.java`:
```java
public interface MoldMilestoneService {
    vn.htmp.moldprofile.dto.mold.milestone.response.MilestoneListResponse list(Long moldId);
    Object save(vn.htmp.moldprofile.dto.mold.milestone.dxo.SaveMilestonesDxo dxo);
}
```
`MoldMilestoneServiceImpl.java` (`@Slf4j @Service @AllArgsConstructor extends AbstractBaseService`; inject `MoldMilestoneMapper`, `CustomMoldMilestoneMapper`, `MoldMapper`):
```java
@Override
public MilestoneListResponse list(Long moldId) {
    ensureMoldExists(moldId);
    return MilestoneListResponse.of(customMoldMilestoneMapper.findByMold(moldId));
}

@Override @Transactional
public Object save(SaveMilestonesDxo dxo) {
    Long moldId = dxo.getMoldId();
    ensureMoldExists(moldId);
    // Load active hiện có → map theo code
    MoldMilestoneCriteria c = new MoldMilestoneCriteria();
    c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    java.util.List<MoldMilestone> existing = moldMilestoneMapper.selectByExample(c);
    java.util.Map<String, MoldMilestone> byCode = new java.util.HashMap<>();
    for (MoldMilestone m : existing) byCode.put(m.getCode(), m);
    java.util.Set<String> payloadCodes = new java.util.HashSet<>();

    int seq = 0;
    for (MilestoneItem item : (dxo.getMilestones() != null ? dxo.getMilestones() : java.util.List.<MilestoneItem>of())) {
        payloadCodes.add(item.getCode());
        MoldMilestone cur = byCode.get(item.getCode());
        if (cur != null) {
            // UPDATE label/seq/plan_date — GIỮ actual_date/trial_id (upsert theo code)
            MoldMilestone patch = new MoldMilestone();
            patch.setId(cur.getId());
            patch.setLabel(item.getLabel());
            patch.setSeq(seq);
            patch.setPlanDate(item.getPlanDate());
            moldMilestoneMapper.updateByPrimaryKeySelective(patch);
        } else {
            MoldMilestone m = new MoldMilestone();
            m.setMoldId(moldId); m.setCode(item.getCode()); m.setLabel(item.getLabel());
            m.setSeq(seq); m.setPlanDate(item.getPlanDate());
            m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            moldMilestoneMapper.insertSelective(m);
        }
        seq++;
    }
    // Soft-delete code vắng mặt (S1 chưa reset mold_trials.milestone_id — chưa có link, để S2).
    for (MoldMilestone ex : existing) {
        if (!payloadCodes.contains(ex.getCode())) {
            MoldMilestone patch = new MoldMilestone();
            patch.setId(ex.getId()); patch.setDelFlag(EDeleteFlag.DELETED.getCode());
            moldMilestoneMapper.updateByPrimaryKeySelective(patch);
        }
    }
    log.info("MoldMilestonesSaved moldId={} count={}", moldId, seq);
    return list(moldId);
}

private void ensureMoldExists(Long moldId) {
    MoldCriteria c = new MoldCriteria();
    c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
    if (moldMapper.countByExample(c) == 0)
        throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
}
```
> Ghi chú: `updateByPrimaryKeySelective` bỏ qua null → clear `plan_date`/`label` về null KHÔNG hiệu lực (v1 chấp nhận; hiếm khi xóa trắng). `save` trả `Object` (list) để dùng `bindingResultWithValidate`.

- [ ] **Step 3d: endpoint.yml + controller**

`endpoint.yml` dưới `trial:` thêm:
```yaml
    milestones:
      list: /molds/{id}/milestones
      save: /molds/{id}/milestones
```
`MoldMilestoneController.java`:
```java
@Tag(name = "MoldMilestoneController", description = "Kế hoạch mốc thử khuôn")
@RestController
@AllArgsConstructor
public class MoldMilestoneController extends AbstractBaseController {
    private final MoldMilestoneService moldMilestoneService;

    @Operation(summary = "Danh sách mốc kế hoạch của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.milestones.list}")
    public ResponseEntity<MilestoneListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldMilestoneService.list(id));
    }

    @Operation(summary = "Lưu (bulk upsert theo code) danh sách mốc kế hoạch")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PutMapping(value = "${endpoint.mold.milestones.save}")
    public ResponseEntity<MilestoneListResponse> save(@PathVariable("id") Long id,
            @Valid @RequestBody SaveMilestonesRequest req, BindingResult br) throws Exception {
        req.setMoldId(id);
        return ResponseEntity.ok((MilestoneListResponse) bindingResultWithValidate(br, req, moldMilestoneService::save));
    }
}
```

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/entity mold-profile-be/persistence mold-profile-be/dto mold-profile-be/business mold-profile-be/application/api
git commit -m "feat(be): API GET/PUT /molds/{id}/milestones (bulk upsert theo code + late)"
```

---

## Task 4: FE — Gỡ plan dates cũ

**Files:**
- Modify: `src/shared/validation/moldSchema.ts`, `src/features/mold-form/model/mapMoldToForm.ts`, `src/entities/mold/model/mold.ts`
- Test: `src/features/mold-form/ui/MoldFormModal.spec.ts` (chạy lại — không được vỡ)

**Interfaces:**
- Produces: form không còn field planInspectDate/planMpDate.

- [ ] **Step 1: Gỡ**
  - `moldSchema.ts`: xóa `planInspectDate: optText,` + `planMpDate: optText,` (mục "Kế hoạch") trong `z.object`; xóa `'planInspectDate', 'planMpDate',` khỏi mảng `keys` của `emptyMoldForm()`.
  - `mapMoldToForm.ts`: xóa dòng `planInspectDate: toDateInput(m.planInspectDate), planMpDate: toDateInput(m.planMpDate),` (GIỮ helper `toDateInput` — tái dùng ở Task 5/6).
  - `mold.ts`: xóa `planInspectDate?: string | null` + `planMpDate?: string | null` trong `MoldDetail`.

- [ ] **Step 2: Verify** — `npm run typecheck` PASS; `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts` PASS (section "Kế hoạch" gỡ ở Task 6; ở đây form vẫn còn object section trong MoldFormModal → typecheck OK vì MOLD_INFO_SECTIONS chỉ tham chiếu key string; nhưng nếu spec assert field plan dates thì gỡ assert — kiểm spec). Nếu typecheck báo `MoldFormState` thiếu key ở MoldFormModal section "Kế hoạch" (key 'planInspectDate' không còn trong MoldFormValues) → **gỡ luôn object section "Kế hoạch"** trong `MoldFormModal.vue` ở step này (dòng `{ title: 'Kế hoạch', fields: [...] }`).

> Lưu ý: `FieldDef.key: keyof MoldFormState`. Sau khi gỡ 2 key khỏi schema, object section "Kế hoạch" tham chiếu key không tồn tại → typecheck đỏ. Vậy **phải gỡ object section "Kế hoạch" khỏi `MOLD_INFO_SECTIONS` trong Task 4** (Task 6 sẽ nhúng MilestonePlanEditor vào vị trí đó).

- [ ] **Step 3: Gỡ section trong MoldFormModal** — xóa object `{ title: 'Kế hoạch', fields: [{key:'planInspectDate'...},{key:'planMpDate'...}] }` khỏi `MOLD_INFO_SECTIONS` trong `MoldFormModal.vue`. `npm run typecheck` PASS.

- [ ] **Step 4: Commit**
```bash
git add src/shared/validation/moldSchema.ts src/features/mold-form/model/mapMoldToForm.ts src/entities/mold/model/mold.ts src/features/mold-form/ui/MoldFormModal.vue
git commit -m "feat(fe): go field plan date cu khoi form khuon"
```

---

## Task 5: FE — Feature `mold-milestone` (api + model + editor)

**Files:**
- Create: `src/entities/milestone/model/milestone.ts` + `index.ts`; `src/features/mold-milestone/api/moldMilestoneApi.ts`, `model/useMoldMilestones.ts`, `ui/MilestonePlanEditor.vue`, `index.ts`
- Test: `src/features/mold-milestone/api/moldMilestoneApi.spec.ts`, `src/features/mold-milestone/ui/MilestonePlanEditor.spec.ts`

**Interfaces:**
- Produces: type `Milestone`/`MilestoneInput`; `fetchMilestones(moldId)`, `saveMilestones(moldId, list)`; `useMoldMilestones(moldId)`; `MilestonePlanEditor` (`v-model` list, editor động).

- [ ] **Step 1: Test fail** — `moldMilestoneApi.spec.ts`:
```ts
import { describe, it, expect, vi } from 'vitest'
vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: vi.fn().mockResolvedValue({ data: { data: [{ id:1, code:'T0', seq:0, planDate:'2026-08-01', late:false }] } }),
                put: vi.fn().mockResolvedValue({ data: { data: [] } }) },
}))
import { fetchMilestones } from './moldMilestoneApi'
describe('fetchMilestones', () => {
  it('unwrap .data.data', async () => { const m = await fetchMilestones(1); expect(m[0].code).toBe('T0') })
})
```
`MilestonePlanEditor.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MilestonePlanEditor from './MilestonePlanEditor.vue'
describe('MilestonePlanEditor', () => {
  it('thêm/xóa dòng cập nhật v-model', async () => {
    const w = mount(MilestonePlanEditor, { props: { modelValue: [], 'onUpdate:modelValue': (v: unknown) => w.setProps({ modelValue: v }) } })
    await w.find('[data-testid="add-milestone"]').trigger('click')
    expect((w.props('modelValue') as unknown[]).length).toBe(1)
  })
  it('rỗng → hiện gợi ý', () => {
    const w = mount(MilestonePlanEditor, { props: { modelValue: [] } })
    expect(w.text()).toContain('Chưa có mốc')
  })
})
```

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-milestone`.

- [ ] **Step 3a: Type** — `entities/milestone/model/milestone.ts`:
```ts
/** 1 mốc từ BE (GET). */
export interface Milestone {
  id: number; code: string; label: string | null; seq: number
  planDate: string | null; actualDate: string | null; trialId: number | null; late: boolean
}
/** 1 dòng editor gửi lên (PUT). */
export interface MilestoneInput { code: string; label?: string; planDate?: string }
```
`entities/milestone/index.ts`: `export type { Milestone, MilestoneInput } from './model/milestone'`.

- [ ] **Step 3b: api + model** — `moldMilestoneApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { Milestone, MilestoneInput } from '@/entities/milestone'
export async function fetchMilestones(moldId: number): Promise<Milestone[]> {
  const { data } = await httpClient.get<{ data: Milestone[] }>(`/molds/${moldId}/milestones`)
  return data.data
}
export async function saveMilestones(moldId: number, milestones: MilestoneInput[]): Promise<Milestone[]> {
  const { data } = await httpClient.put<{ data: Milestone[] }>(`/molds/${moldId}/milestones`, { milestones })
  return data.data
}
```
`useMoldMilestones.ts` (mẫu `useMoldProducts` — query + save mutation):
```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import type { MilestoneInput } from '@/entities/milestone'
import { fetchMilestones, saveMilestones } from '../api/moldMilestoneApi'
export function useMoldMilestones(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))
  const query = useQuery({
    queryKey: ['mold-milestones', idRef] as const,
    queryFn: () => fetchMilestones(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })
  const saveM = useMutation({
    mutationFn: (list: MilestoneInput[]) => saveMilestones(idRef.value, list),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['mold-milestones', idRef.value] }),
  })
  return {
    milestones: computed(() => query.data.value ?? []),
    isLoading: query.isLoading,
    save: (list: MilestoneInput[]) => saveM.mutateAsync(list),
    isSaving: saveM.isPending, saveError: saveM.error,
  }
}
```

- [ ] **Step 3c: Editor** — `MilestonePlanEditor.vue` (`v-model` = `MilestoneInput[]`, editor động):
```vue
<script setup lang="ts">
import type { MilestoneInput } from '@/entities/milestone'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

const model = defineModel<MilestoneInput[]>({ default: () => [] })

function addRow(): void {
  model.value = [...model.value, { code: '', label: '', planDate: '' }]
}
function removeRow(i: number): void {
  model.value = model.value.filter((_, idx) => idx !== i)
}
function update(i: number, key: keyof MilestoneInput, val: string): void {
  model.value = model.value.map((m, idx) => (idx === i ? { ...m, [key]: val } : m))
}
</script>

<template>
  <div class="flex flex-col gap-2">
    <p v-if="!model.length" class="text-sm text-muted">Chưa có mốc — bấm "Thêm mốc" để lên kế hoạch (T0, T1, LPP…).</p>
    <div v-for="(m, i) in model" :key="i" class="flex items-center gap-2">
      <AppInput :model-value="m.code" placeholder="Mã (T0/T1…)" class="w-24"
        @update:model-value="(v: string) => update(i, 'code', v)" />
      <AppInput :model-value="m.label ?? ''" placeholder="Tên mốc (tùy chọn)" class="flex-1"
        @update:model-value="(v: string) => update(i, 'label', v)" />
      <AppInput :model-value="m.planDate ?? ''" type="date" class="w-40"
        @update:model-value="(v: string) => update(i, 'planDate', v)" />
      <button type="button" :aria-label="`Xóa mốc ${m.code}`" class="text-muted hover:text-error" @click="removeRow(i)">
        <AppIcon name="close" :size="18" />
      </button>
    </div>
    <div>
      <AppButton variant="secondary" size="sm" icon="add" type="button" data-testid="add-milestone" @click="addRow">Thêm mốc</AppButton>
    </div>
  </div>
</template>
```
`mold-milestone/index.ts`: export `fetchMilestones`/`saveMilestones`, `useMoldMilestones`, `MilestonePlanEditor`.

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/entities/milestone src/features/mold-milestone
git commit -m "feat(fe): feature mold-milestone (api/model + MilestonePlanEditor dong)"
```

---

## Task 6: FE — Nhúng editor vào MoldFormModal (verify cuối)

**Files:**
- Modify: `src/features/mold-form/ui/MoldFormModal.vue`, `.spec.ts`

**Interfaces:**
- Consumes: `MilestonePlanEditor`, `useMoldMilestones`/`saveMilestones`.

- [ ] **Step 1: Cập nhật test** — `MoldFormModal.spec.ts` thêm mock:
```ts
vi.mock('@/features/mold-milestone', () => ({
  MilestonePlanEditor: { name: 'MilestonePlanEditor', props: ['modelValue'], template: '<div class="ms-editor-stub" />' },
  useMoldMilestones: () => ({ milestones: { value: [] }, isLoading: { value: false }, save: vi.fn(), isSaving: { value: false }, saveError: { value: null } }),
  saveMilestones: vi.fn(),
}))
```
Thêm assert: section thông tin có `.ms-editor-stub` (editor mốc hiển thị ở form).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts`.

- [ ] **Step 3: Implement** — `MoldFormModal.vue`:
  - Import: `import { MilestonePlanEditor, saveMilestones } from '@/features/mold-milestone'`; `import { fetchMilestones } from '@/features/mold-milestone'` (nếu cần load edit — hoặc dùng composable).
  - State: `const localMilestones = ref<MilestoneInput[]>([])` (import type từ `@/entities/milestone`).
  - Edit mode: load milestones khi mở — trong setup, nếu `mode==='edit' && moldId`, gọi `fetchMilestones(moldId)` → map sang `MilestoneInput[]` (`{code,label,planDate}` — planDate qua `toDateInput`) gán `localMilestones`. (Hoặc dùng `useMoldMilestones` + watch.)
  - Render: chèn 1 section mới "Kế hoạch mốc thử khuôn" (chỗ section "Kế hoạch" cũ đã gỡ) trong tab info: `<MilestonePlanEditor v-model="localMilestones" />`.
  - Lưu: trong `useMoldForm({ onSaved })` — sau khi tạo/sửa khuôn thành công, gọi `await saveMilestones(m.moldId, localMilestones.value)` (đặt cạnh vòng `addProduct`; áp dụng cho CẢ create lẫn edit vì bulk PUT idempotent). Bọc try/catch + toast lỗi như addProduct.

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/features/mold-form/ui/MoldFormModal.spec.ts` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-form
git commit -m "feat(fe): nhung MilestonePlanEditor vao form khuon (create/edit luu bulk)"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/docs/DATABASE.md` — bảng `mold_milestones` + gỡ `plan_inspect_date`/`plan_mp_date` khỏi molds; migration mới.
- `mold-profile-be/CLAUDE.md` — endpoint `/molds/{id}/milestones`; gỡ note plan dates.
- `mold-profile-fe/CLAUDE.md` — feature `mold-milestone` (editor mốc trong form thay section Kế hoạch); gỡ plan dates.

## Self-check khi review
- Gỡ SẠCH plan dates (grep 0 kết quả BE+FE). Migration DROP có UNDO. Test schema đồng bộ.
- `mold_milestones` đủ cột (trial_id/actual_date có nhưng S1 chưa set). Custom mapper `late` H2-safe. PUT upsert-theo-code GIỮ actual_date/trial_id (dù S1 chưa có).
- FE editor động v-model đúng; create/edit đều saveMilestones bulk; MoldFormModal.spec cập nhật. Không commit `components.d.ts`.
- `mvn test -pl application/api` + `npm run build` xanh.

## Ngoài phạm vi (slice sau)
S2 (link trial→actual: `mold_trials.milestone_id`, selector mốc trong record modal, reset milestone_id khi soft-delete) · S3 (timeline ngang) · S4 (delay dashboard theo mốc đỏ, resume `feat/new-mold-kpi`).
