# Kế hoạch mốc thử khuôn — SLICE 2 (link trial→actual) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Khi ghi nhận thử khuôn + chọn mốc, tự động điền `actual_date` của mốc (từ event_date) + liên kết 2 chiều `mold_trials.milestone_id` ↔ `mold_milestones.trial_id`; khi xóa mốc thì reset link trial.

**Architecture:** BE thêm cột `mold_trials.milestone_id` (regenerate) + logic link trong `MoldTrialServiceImpl.record()` + reset trong `MoldMilestoneServiceImpl.save()` (custom mapper set NULL). FE thêm dropdown "Ứng với mốc" vào `TrialRecordModal` (options từ `useMoldMilestones`), gửi `milestoneId` trong FormData, invalidate `mold-milestones` sau ghi nhận. KHÔNG timeline ngang (S3), delay dashboard (S4).

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test)+PostgreSQL(prod). FE Vue 3.5 + Vite + TanStack Query + vitest.

## Global Constraints

- **Spec:** `mold-profile-be/docs/superpowers/specs/2026-07-08-trial-milestone-plan-design.md` §2.2/§3. S1 đã có bảng `mold_milestones` (có `actual_date`/`trial_id`, chưa set) + API GET/PUT milestones + FE editor.
- **Link:** `record()` nhận `milestoneId` optional → validate mốc thuộc đúng khuôn + active → set `mold_trials.milestone_id` + patch `mold_milestones` (`actual_date`=eventDate, `trial_id`=trial mới). `save()` khi soft-delete mốc → reset `mold_trials.milestone_id=NULL` cho trial trỏ mốc đó.
- **`updateByPrimaryKeySelective`/`updateByExampleSelective` bỏ qua field null** → reset về NULL phải dùng **custom mapper** (`UPDATE mold_trials SET milestone_id=NULL WHERE …`), KHÔNG dùng generated selective.
- **Regenerate:** ALTER `mold_trials` trên DB local → **xóa `MoldTrialMapper.xml` trước** khi `mvn mybatis-generator:generate` (tránh trùng BaseResultMap) → giữ file `MoldTrial*` regenerated, revert file khác. Migration timestamp > `20260708130000`. Test `schema.sql` thêm cột `milestone_id` (H2 không chạy migration).
- **FE:** `milestoneId` đi trong FormData → `recordTrial` KHÔNG đổi. Selector optional (có lựa chọn "Không gắn mốc"). Options `{value:m.id, label:m.code[+' — '+label]}`. Invalidate key `['mold-milestones', moldId]` sau record. KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild module hand-edit rồi `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build` (cwd `mold-profile-fe/`).

---

## File Structure

**Backend:**
- `mybatis-schema-migration/.../scripts/20260708140000_link_trial_milestone.sql` — **tạo** (ALTER add milestone_id).
- `mybatis-generator/generatorConfig.xml` (không đổi) → regenerate `entity/.../generator/MoldTrial*.java` + `persistence/.../dao/generator/MoldTrialMapper.{java,xml}`.
- `dto/.../mold/trial/request/RecordTrialRequest.java` + `dxo/RecordTrialDxo.java` + `response/MoldTrialListResponse.java` — **sửa** (+milestoneId).
- `business-implementation/.../mold/MoldTrialServiceImpl.java` — **sửa** (link logic + inject MoldMilestoneMapper).
- `persistence/.../dao/custom/CustomMoldTrialMapper.{java,xml}` — **sửa** (+clearMilestoneLink).
- `business-implementation/.../mold/MoldMilestoneServiceImpl.java` — **sửa** (reset link on soft-delete).
- test `schema.sql` (+milestone_id) + `MoldTrialControllerIntegrationTest.java` + `MoldMilestoneControllerIntegrationTest.java`.

**Frontend:**
- `src/features/mold-trial/ui/TrialRecordModal.vue` + `.spec.ts` — **sửa** (+selector).
- `src/features/mold-trial/ui/MoldTrialTab.vue` + `.spec.ts` — **sửa** (wire milestones).
- `src/features/mold-trial/model/useMoldTrials.ts` — **sửa** (invalidate).

---

## Task 1: BE — Cột `milestone_id` + record() set actual

**Files:**
- Create: migration `.../scripts/20260708140000_link_trial_milestone.sql`
- Regenerate: `entity/.../generator/MoldTrial*.java`, `persistence/.../dao/generator/MoldTrialMapper.{java,xml}`
- Modify: `dto/.../mold/trial/request/RecordTrialRequest.java`, `dxo/RecordTrialDxo.java`, `response/MoldTrialListResponse.java`, `business-implementation/.../mold/MoldTrialServiceImpl.java`, test `schema.sql`
- Test: `MoldTrialControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `MoldMilestoneMapper` (S1).
- Produces: `mold_trials.milestone_id`; `record()` với `milestoneId` set milestone `actual_date`/`trial_id` + trial `milestone_id`. `RecordTrialDxo.getMilestoneId()`.

- [ ] **Step 1: Test fail**

Thêm vào `MoldTrialControllerIntegrationTest.java` (helper admin(), `@AfterEach` — thêm dọn `mold_milestones` mold 1 TRƯỚC `mold_trials` do FK trial_id):
```java
@Test
void recordWithMilestoneSetsActual() throws Exception {
    // Seed 1 mốc T1 cho mold 1 (plan 2026-08-01), chưa actual.
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,del_flag,created_by,updated_by) "
            + "VALUES (1,'T1',0,DATE '2026-08-01',0,'system','system')");
    long msId = jdbc.queryForObject("SELECT id FROM mold_milestones WHERE mold_id=1 AND code='T1'", Long.class);
    mockMvc.perform(multipart("/molds/1/trials").param("type","trial").param("result","OK")
                    .param("eventDate","2026-08-05").param("milestoneId", String.valueOf(msId))
                    .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.milestoneId").value((int) msId));
    // milestone.actual_date = eventDate + trial_id set
    String actual = jdbc.queryForObject("SELECT actual_date FROM mold_milestones WHERE id=?", String.class, msId);
    org.junit.jupiter.api.Assertions.assertTrue(actual.startsWith("2026-08-05"), "actual=" + actual);
    Long trialId = jdbc.queryForObject("SELECT trial_id FROM mold_milestones WHERE id=?", Long.class, msId);
    org.junit.jupiter.api.Assertions.assertNotNull(trialId);
}
@Test
void recordWithMilestoneOfOtherMold400() throws Exception {
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,del_flag,created_by,updated_by) VALUES (2,'X',0,0,'system','system')");
    long msId = jdbc.queryForObject("SELECT id FROM mold_milestones WHERE mold_id=2 AND code='X'", Long.class);
    mockMvc.perform(multipart("/molds/1/trials").param("type","receive").param("milestoneId", String.valueOf(msId))
                    .servletPath("/molds/1/trials").header("Authorization","Bearer "+admin()))
            .andExpect(status().isBadRequest());
}
```
Cập nhật `@AfterEach clean()`: thêm `jdbc.update("DELETE FROM mold_milestones WHERE mold_id IN (1,2)");` **TRƯỚC** dòng xóa `mold_trials` (FK `trial_id`).

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest#recordWithMilestoneSetsActual` → FAIL (chưa có milestoneId).

- [ ] **Step 3a: Migration + schema test** — `20260708140000_link_trial_milestone.sql`:
```sql
-- // link_trial_milestone
ALTER TABLE mold_trials ADD COLUMN IF NOT EXISTS milestone_id BIGINT REFERENCES mold_milestones(id);
-- //@UNDO
ALTER TABLE mold_trials DROP COLUMN IF EXISTS milestone_id;
```
Test `schema.sql`: thêm `milestone_id BIGINT,` vào `CREATE TABLE mold_trials` (sau `del_flag`? — đặt trước `created_by` hoặc bất kỳ; H2 không FK).

- [ ] **Step 3b: Regenerate MoldTrial**

Apply migration local + xóa `MoldTrialMapper.xml` + generate:
```
cd mybatis-schema-migration && mvn migration:up -Dmigration.env=local "-Duser.timezone=Asia/Ho_Chi_Minh"
# xóa persistence/.../dao/generator/MoldTrialMapper.xml
cd mybatis-generator && mvn mybatis-generator:generate "-Duser.timezone=Asia/Ho_Chi_Minh"
```
→ `MoldTrial` có `milestoneId` + `MoldTrialCriteria.andMilestoneIdEqualTo` + mapper XML cột `milestone_id`. **CHỈ giữ file `MoldTrial*` regenerated**; revert file khác (`git checkout --`). Nếu DB không sống → BLOCKED.

- [ ] **Step 3c: DTO** — `RecordTrialRequest.java` + `RecordTrialDxo.java`: thêm `private Long milestoneId;` (`@Schema(description="ID mốc kế hoạch ứng với lần ghi nhận này")` ở Request; BeanUtils tự map). `MoldTrialListResponse.TrialData`: thêm `private Long milestoneId;` + trong `of(MoldTrial t, ...)`: `d.setMilestoneId(t.getMilestoneId());`.

- [ ] **Step 3d: Service link** — `MoldTrialServiceImpl.java`: inject thêm `private final MoldMilestoneMapper moldMilestoneMapper;`. Trong `record(...)`, NGAY SAU `moldTrialMapper.insertSelective(t);`:
```java
    if (dxo.getMilestoneId() != null) {
        MoldMilestone ms = moldMilestoneMapper.selectByPrimaryKey(dxo.getMilestoneId());
        if (ms == null || !moldId.equals(ms.getMoldId())
                || !EDeleteFlag.NOT_DELETED.getCode().equals(ms.getDelFlag())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Mốc không hợp lệ cho khuôn này: " + dxo.getMilestoneId());
        }
        MoldTrial linkPatch = new MoldTrial();
        linkPatch.setId(t.getId()); linkPatch.setMilestoneId(dxo.getMilestoneId());
        moldTrialMapper.updateByPrimaryKeySelective(linkPatch);
        t.setMilestoneId(dxo.getMilestoneId()); // để TrialData.of trả đúng
        MoldMilestone msPatch = new MoldMilestone();
        msPatch.setId(dxo.getMilestoneId());
        msPatch.setActualDate(t.getEventDate());
        msPatch.setTrialId(t.getId());
        moldMilestoneMapper.updateByPrimaryKeySelective(msPatch);
    }
```
(import `MoldMilestone`, `MoldMilestoneMapper`.)

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` PASS toàn file.
```
mvn install -DskipTests -q -pl entity,dto,persistence,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest
```

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/entity mold-profile-be/persistence mold-profile-be/dto mold-profile-be/business mold-profile-be/application/api/src/test
git commit -m "feat(be): link trial->moc (mold_trials.milestone_id + set milestone actual khi ghi nhan)"
```

---

## Task 2: BE — Reset link khi xóa mốc

**Files:**
- Modify: `persistence/.../dao/custom/CustomMoldTrialMapper.{java,xml}`, `business-implementation/.../mold/MoldMilestoneServiceImpl.java`
- Test: `MoldMilestoneControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `mold_trials.milestone_id` (Task 1).
- Produces: `save()` soft-delete mốc → `mold_trials.milestone_id=NULL` cho trial trỏ mốc đó. `CustomMoldTrialMapper.clearMilestoneLink(milestoneId)`.

- [ ] **Step 1: Test fail**

Thêm vào `MoldMilestoneControllerIntegrationTest.java`:
```java
@Test
void deleteMilestoneResetsTrialLink() throws Exception {
    // Tạo mốc T1 + trial gắn T1 (dùng jdbc cho gọn).
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,del_flag,created_by,updated_by) VALUES (1,'T1',0,0,'system','system')");
    long msId = jdbc.queryForObject("SELECT id FROM mold_milestones WHERE mold_id=1 AND code='T1'", Long.class);
    jdbc.update("INSERT INTO mold_trials (mold_id,seq,type,event_date,milestone_id,del_flag,created_by,updated_by) "
            + "VALUES (1,1,'receive',CURRENT_DATE,?,0,'system','system')", msId);
    // PUT bỏ T1 (payload rỗng) → soft-delete T1 → trial.milestone_id reset null.
    mockMvc.perform(put("/molds/1/milestones").servletPath("/molds/1/milestones")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"milestones\":[]}")
                    .header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk());
    Long left = jdbc.queryForObject("SELECT COUNT(*) FROM mold_trials WHERE mold_id=1 AND milestone_id=?", Long.class, msId);
    org.junit.jupiter.api.Assertions.assertEquals(0L, left, "milestone_id phải reset null sau khi xóa mốc");
}
```
(`@AfterEach` đã dọn mold_milestones + mold_trials mold 1 — đảm bảo thứ tự FK.)

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest#deleteMilestoneResetsTrialLink` → FAIL (chưa reset).

- [ ] **Step 3a: Custom mapper** — `CustomMoldTrialMapper.java` thêm:
```java
    /** Reset link mốc cho mọi trial trỏ tới milestoneId (khi mốc bị xóa). Selective không set null được. */
    int clearMilestoneLink(@org.apache.ibatis.annotations.Param("milestoneId") Long milestoneId);
```
`CustomMoldTrialMapper.xml` thêm:
```xml
    <update id="clearMilestoneLink">
        UPDATE mold_trials SET milestone_id = NULL WHERE milestone_id = #{milestoneId} AND del_flag = 0
    </update>
```

- [ ] **Step 3b: Service** — `MoldMilestoneServiceImpl.java`: inject thêm `private final CustomMoldTrialMapper customMoldTrialMapper;`. Trong `save()`, vòng lặp soft-delete, TRƯỚC/SAU khi soft-delete mốc:
```java
    for (MoldMilestone ex : existing) {
        if (!payloadCodes.contains(ex.getCode())) {
            customMoldTrialMapper.clearMilestoneLink(ex.getId()); // reset trial link về null
            MoldMilestone patch = new MoldMilestone();
            patch.setId(ex.getId()); patch.setDelFlag(EDeleteFlag.DELETED.getCode());
            moldMilestoneMapper.updateByPrimaryKeySelective(patch);
        }
    }
```

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.

- [ ] **Step 5: Commit**
```bash
git add mold-profile-be/persistence mold-profile-be/business mold-profile-be/application/api/src/test
git commit -m "feat(be): reset mold_trials.milestone_id khi xoa moc ke hoach"
```

---

## Task 3: FE — Dropdown "Ứng với mốc" + wiring (verify cuối)

**Files:**
- Modify: `src/features/mold-trial/ui/TrialRecordModal.vue` + `.spec.ts`, `src/features/mold-trial/ui/MoldTrialTab.vue` + `.spec.ts`, `src/features/mold-trial/model/useMoldTrials.ts`

**Interfaces:**
- Consumes: `useMoldMilestones`, `Milestone`, BE `milestoneId`.

- [ ] **Step 1: Cập nhật test**

`TrialRecordModal.spec.ts`: thêm prop `milestones: []` vào 2 test hiện có (tránh undefined); thêm test mới:
```ts
it('gửi milestoneId trong FormData khi chọn mốc', async () => {
  const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [{ id: 7, code: 'T1', label: null, seq: 0, planDate: null, actualDate: null, trialId: null, late: false }] }, global: { stubs } })
  expect(w.text()).toContain('Ứng với mốc')
})
```
`MoldTrialTab.spec.ts`: thêm `vi.mock('@/features/mold-milestone', () => ({ useMoldMilestones: () => ({ milestones: { value: [] }, isLoading: { value: false }, save: vi.fn(), isSaving: { value: false }, saveError: { value: null } }) }))`; mở rộng stub `TrialRecordModal` props `['open','type','milestones']`.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial`.

- [ ] **Step 3a: TrialRecordModal** — thêm:
  - Import type: `import type { Milestone } from '@/entities/milestone'`.
  - Prop: `const props = defineProps<{ open: boolean; type: TrialType; submitting?: boolean; milestones?: Milestone[] }>()`.
  - State: `const milestoneId = ref<number | string>('')` (`''` = "Không gắn mốc"; khớp `AppSelect` model `string|number|null` + item value `''`); reset trong `watch(() => props.open, ...)` block: thêm `milestoneId.value = ''`.
  - Computed items: `const milestoneItems = computed(() => [{ value: '', label: 'Không gắn mốc' }, ...(props.milestones ?? []).map((m) => ({ value: m.id, label: m.label ? m.code + ' — ' + m.label : m.code }))])`.
  - Template (trong `<div class="flex flex-col gap-3">`, sau block eventDate hoặc cuối): 
    ```html
    <div v-if="milestones && milestones.length" class="flex flex-col gap-1">
      <label class="text-xs font-semibold text-ink-soft">Ứng với mốc</label>
      <AppSelect v-model="milestoneId" :items="milestoneItems" placeholder="Chọn mốc…" />
    </div>
    ```
  - `onSubmit`: thêm `if (milestoneId.value) fd.append('milestoneId', String(milestoneId.value))` (giá trị '' = không gắn → falsy → không append).

- [ ] **Step 3b: MoldTrialTab** — import `useMoldMilestones` từ `@/features/mold-milestone`; `const { milestones } = useMoldMilestones(() => props.moldId)`; truyền `:milestones="milestones"` vào `<TrialRecordModal>`.

- [ ] **Step 3c: useMoldTrials** — trong `record` mutation `onSuccess`, thêm: `qc.invalidateQueries({ queryKey: ['mold-milestones', idRef.value] })`.

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/features/mold-trial` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit**
```bash
git add src/features/mold-trial
git commit -m "feat(fe): dropdown 'Ung voi moc' khi ghi nhan thu + invalidate mold-milestones"
```

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/CLAUDE.md` — record trial nhận `milestoneId` (set actual mốc); reset khi xóa mốc.
- `mold-profile-be/docs/DATABASE.md` — cột `mold_trials.milestone_id` + migration `20260708140000`.
- `mold-profile-fe/CLAUDE.md` — TrialRecordModal thêm dropdown "Ứng với mốc"; invalidate mold-milestones.

## Self-check khi review
- Link 2 chiều đúng: trial.milestone_id + milestone.actual_date/trial_id set khi record có milestoneId; validate mốc thuộc khuôn (400 nếu mốc khuôn khác). Reset dùng custom mapper (selective không set null được).
- Regenerate MoldTrial giữ đúng (milestoneId + Criteria); schema test có milestone_id. `@AfterEach` xóa milestones trước trials (FK).
- FE: selector optional ("Không gắn mốc"), milestoneId trong FormData, invalidate mold-milestones. Không commit `components.d.ts`.
- `mvn test -pl application/api` + `npm run build` xanh.

## Ngoài phạm vi (slice sau)
S3 timeline ngang `MilestoneTimeline` (báo đỏ) · S4 resume dashboard KPI (delay theo mốc đỏ).
