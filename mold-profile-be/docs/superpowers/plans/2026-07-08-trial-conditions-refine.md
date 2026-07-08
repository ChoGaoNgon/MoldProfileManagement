# Cải tiến bảng hiện trạng thử khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`).
> **Code hiện tại (đọc trước):** `scratchpad/refine-be-context.md` (BE) + `scratchpad/refine-fe-context.md` (FE). Spec: `docs/superpowers/specs/2026-07-08-trial-conditions-refine-design.md`. Nền: trial-conditions S1+S2 đã merge (main `9e4cd3a`).

**Goal:** Bảng hiện trạng khác nhau theo type (receive 4 cột / trial 7 cột NG / send-fixed không), bỏ ô "Các lỗi NG" free-text, thêm ngày xử lý `resolved_at`, mỗi trial event hiện % NG đã giải quyết.

**Architecture:** BE thêm cột `mold_trial_conditions.resolved_at DATE` + PATCH resolve nhận `resolvedAt`. FE `ConditionEditor`/`ConditionTable` thêm prop `mode: 'basic'|'ng'`; `TrialRecordModal` bỏ defects + chọn mode theo type; `TrialTimeline` hiện % NG per-trial. Events Up (S2) mở rộng payload thêm `resolvedAt`.

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test). FE Vue 3.5 + Vite + TanStack Query + vitest.

## Global Constraints
- **receive** = mode basic (Hạng mục/Mô tả/ảnh); **trial** = mode ng (+Mã lỗi/Nguyên nhân/Tình hình giải quyết); **send/fixed** = KHÔNG bảng. Bảng DB dùng chung; dòng receive để field NG null.
- **Bỏ hẳn** ô "Các lỗi NG" (`defects` textarea) + `fd.append('defects',...)` khỏi modal trial. Cột `mold_trials.defects` DB **giữ nguyên** (KHÔNG drop; timeline vẫn hiện defects nếu trial cũ có).
- **`resolved_at`**: PATCH `{resolved, resolvedAt}` — `resolved=true` → set `resolved_at` (client gửi ngày; null → BE set hôm nay); `resolved=false` → `resolved_at=null`. Set-null dùng **`updateByPrimaryKey`** (full record, KHÔNG selective — selective bỏ qua null) sau `selectByPrimaryKey` (audit `updated_*` do `AuditInterceptor` tự điền, `created_*` giữ từ record đã load). `resolvedAt` serialize khớp convention DATE đã có (`mold_milestones.actual_date`); tránh lệch tz.
- Regenerate `MoldTrialCondition`: **xóa `MoldTrialConditionMapper.xml` trước** khi `mybatis-generator:generate` (DB local sống); giữ file `MoldTrialCondition*`, revert khác. Migration timestamp > `20260708160000`. Test `schema.sql` thêm cột.
- FE Events Up (S2): `ConditionTable` thuần UI, emit `toggle-resolved {conditionId, resolved, resolvedAt}`. Ngày dùng `AppInput type="date"` (yyyy-MM-dd, giờ local, KHÔNG cắt chuỗi ISO). KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild + `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build`.

---

## Task 1: BE — cột `resolved_at` + PATCH nhận `resolvedAt`

**Files:**
- Create: migration `mybatis-schema-migration/.../scripts/20260708170000_add_condition_resolved_at.sql`
- Regenerate: `entity/.../generator/MoldTrialCondition*`, `persistence/.../dao/generator/MoldTrialConditionMapper.{java,xml}`
- Modify: `dto/.../mold/trial/request/ResolveConditionRequest.java`, `dxo/ResolveConditionDxo.java`, `response/MoldTrialListResponse.java` (ConditionData +resolvedAt), `entity/.../projection/TrialConditionRow.java`, `persistence/.../dao/custom/CustomTrialConditionMapper.xml` (batch select +resolved_at), `business-implementation/.../mold/MoldTrialServiceImpl.java`, test `schema.sql`
- Test: `MoldTrialControllerIntegrationTest.java`

**Interfaces:** Produces `PATCH /mold-trial-conditions/{id}` body `{resolved,resolvedAt}`; `ConditionData.resolvedAt`.

- [ ] **Step 1: Test fail** — thêm vào `MoldTrialControllerIntegrationTest.java` (dùng helper `seedOneCondition()` S2 → conditionId):
```java
@Test
void resolveConditionSetsResolvedAt() throws Exception {
    long condId = seedOneCondition();
    mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true,\"resolvedAt\":\"2026-08-15\"}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.resolved").value(true))
            .andExpect(jsonPath("$.data.resolvedAt").value(org.hamcrest.Matchers.startsWith("2026-08-15")));
    // bỏ tick → resolved_at null
    mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":false,\"resolvedAt\":null}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolved").value(false));
    Object ra = jdbc.queryForMap("SELECT resolved_at FROM mold_trial_conditions WHERE id=?", condId).get("resolved_at");
    org.junit.jupiter.api.Assertions.assertNull(ra, "resolved_at phải null sau khi bỏ tick");
}
@Test
void resolveTrueWithoutDateDefaultsToday() throws Exception {
    long condId = seedOneCondition();
    mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolvedAt").isNotEmpty());
}
```

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest#resolveConditionSetsResolvedAt` → FAIL.

- [ ] **Step 3a: Migration + schema** — `20260708170000_add_condition_resolved_at.sql`:
```sql
-- // add_condition_resolved_at
ALTER TABLE mold_trial_conditions ADD COLUMN IF NOT EXISTS resolved_at DATE;
-- //@UNDO
ALTER TABLE mold_trial_conditions DROP COLUMN IF EXISTS resolved_at;
```
Test `schema.sql`: thêm `resolved_at DATE,` vào CREATE TABLE `mold_trial_conditions`.

- [ ] **Step 3b: Regenerate** — apply migration local + xóa `MoldTrialConditionMapper.xml` + generate (xem `refine-be-context.md` mục 7) → `MoldTrialCondition` có `resolvedAt` (Date) + `MoldTrialConditionCriteria`. Giữ file `MoldTrialCondition*`, revert khác. DB không sống → BLOCKED.

- [ ] **Step 3c: DTO** — `ResolveConditionRequest`+`ResolveConditionDxo` thêm `private java.util.Date resolvedAt;` (Request: `@JsonFormat(pattern="yyyy-MM-dd")` vì @RequestBody JSON). `MoldTrialListResponse.ConditionData` thêm `resolvedAt` (Date + `@JsonFormat(pattern="yyyy-MM-dd")`) — cập nhật constructor `@AllArgsConstructor` + mọi nơi `new ConditionData(...)` (thêm arg). `TrialConditionRow` (projection) thêm `private java.util.Date resolvedAt;` + batch select trong `CustomTrialConditionMapper.xml` thêm cột `resolved_at` vào resultMap + SELECT.

- [ ] **Step 3d: Service** — `MoldTrialServiceImpl.resolveCondition`:
```java
MoldTrialCondition c = moldTrialConditionMapper.selectByPrimaryKey(dxo.getConditionId());
if (c == null || !EDeleteFlag.NOT_DELETED.getCode().equals(c.getDelFlag())) {
    throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy hiện trạng: " + dxo.getConditionId());
}
boolean resolved = Boolean.TRUE.equals(dxo.getResolved());
c.setResolved(resolved ? (short) 1 : (short) 0);
c.setResolvedAt(resolved ? (dxo.getResolvedAt() != null ? dxo.getResolvedAt() : new java.util.Date()) : null);
moldTrialConditionMapper.updateByPrimaryKey(c); // FULL update → set resolved_at=null được (selective bỏ qua null)
log.info("ResolveCondition conditionId={} resolved={} resolvedAt={}", c.getId(), resolved, c.getResolvedAt());
List<MoldTrialListResponse.TrialFileData> files = filesByConditionIds(List.of(c.getId())).getOrDefault(c.getId(), List.of());
return new MoldTrialListResponse.ConditionData(c.getId(), c.getSeq(), c.getCategory(), c.getDescription(),
        c.getErrorCode(), c.getCause(), resolved, c.getResolvedAt(), files);
```
`findConditionsByTrialIds`: build `ConditionData` thêm `r.getResolvedAt()` (từ projection).

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.
```
mvn install -DskipTests -q -pl entity,dto,persistence,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest
```

- [ ] **Step 5: Commit** — `feat(be): resolved_at cho hien trang (PATCH nhan resolvedAt + regenerate)`.

---

## Task 2: FE — `ConditionEditor` mode + bỏ defects khỏi modal

**Files:**
- Modify: `src/features/mold-trial/ui/ConditionEditor.vue`, `src/features/mold-trial/ui/TrialRecordModal.vue`+`.spec.ts`
- Test: `src/features/mold-trial/ui/ConditionEditor.spec.ts`

**Interfaces:** Produces `ConditionEditor` prop `mode: 'basic'|'ng'`.

- [ ] **Step 1: Test fail** — `ConditionEditor.spec.ts`: thêm test `mode="basic"` KHÔNG render cột/label "Mã lỗi"/"Nguyên nhân"; `mode="ng"` (mặc định) có. `TrialRecordModal.spec.ts`: test trial KHÔNG còn label "Các lỗi NG"; receive hiện "Ghi nhận hiện trạng" (mode basic).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/ConditionEditor.spec.ts src/features/mold-trial/ui/TrialRecordModal.spec.ts`.

- [ ] **Step 3a: ConditionEditor** — thêm prop `const props = withDefaults(defineProps<{ mode?: 'basic' | 'ng' }>(), { mode: 'ng' })`; `const isNg = computed(() => props.mode === 'ng')`; bọc input/cột **Mã lỗi** + **Nguyên nhân** bằng `v-if="isNg"` (giữ Hạng mục/Mô tả/ảnh/xóa dòng cho cả 2 mode). (`ConditionRow` giữ nguyên; basic để `errorCode`/`cause` = '' — onSubmit modal vẫn gửi field rỗng, BE nhận null OK.)

- [ ] **Step 3b: TrialRecordModal** — bám `refine-fe-context.md` mục 1:
  - Thêm `const isReceive = computed(() => props.type === 'receive')`.
  - **Bỏ** block `<div v-if="isTrial">…Các lỗi NG…<textarea v-model="defects">…` + biến `defects` + dòng `if (isTrial.value) { … if (defects.value) fd.append('defects', defects.value) }` → giữ `fd.append('result', result.value)` cho isTrial (bỏ phần defects).
  - `ConditionEditor`: `v-if="isReceive || isTrial"` + `:mode="isTrial ? 'ng' : 'basic'"`; label section theo type (`isTrial ? 'Ghi nhận hiện trạng NG' : 'Ghi nhận hiện trạng'`). Ẩn cho send/fixed.

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit** — `feat(fe): ConditionEditor mode basic/ng + bo o 'Cac loi NG' khoi modal thu`.

---

## Task 3: FE — `ConditionTable` mode + ngày xử lý + api/model

**Files:**
- Modify: `src/features/mold-trial/ui/ConditionTable.vue`+`.spec.ts`, `src/features/mold-trial/ui/TrialTimeline.vue`, `src/features/mold-trial/ui/MoldTrialTab.vue`, `src/features/mold-trial/api/moldTrialApi.ts`, `src/features/mold-trial/model/useMoldTrials.ts`, `src/entities/trial/model/trial.ts`

**Interfaces:** Consumes BE PATCH `{resolved,resolvedAt}`. Produces emit `toggle-resolved {conditionId,resolved,resolvedAt}`.

- [ ] **Step 1: Cập nhật test** — `ConditionTable.spec.ts`: prop `mode`; `mode="basic"` không render cột "Tình hình giải quyết"/checkbox; `mode="ng"`: checkbox theo resolved + khi resolved hiện input date = resolvedAt; click checkbox (chưa resolved) emit `toggle-resolved {conditionId, resolved:true, resolvedAt:<hôm nay>}`; đổi date emit resolvedAt mới; bỏ tick emit `{resolved:false, resolvedAt:null}`.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/ConditionTable.spec.ts`.

- [ ] **Step 3a: entities + api + model:**
  - `trial.ts`: `TrialCondition` thêm `resolvedAt: string | null`.
  - `moldTrialApi.ts`: `patchConditionResolved(conditionId: number, resolved: boolean, resolvedAt: string | null)` → `httpClient.patch('/mold-trial-conditions/'+conditionId, { resolved, resolvedAt })`.
  - `useMoldTrials.ts`: `toggleResolved(conditionId, resolved, resolvedAt)` → mutation gọi api (thêm arg), onSuccess invalidate `['mold-trials', idRef.value]`.

- [ ] **Step 3b: ConditionTable** — thêm `const props = withDefaults(defineProps<{ conditions: TrialCondition[]; mode?: 'basic' | 'ng' }>(), { mode: 'ng' })`; `const isNg = computed(() => props.mode === 'ng')`; emit type `'toggle-resolved': [p: { conditionId: number; resolved: boolean; resolvedAt: string | null }]`. Helper `today()` (yyyy-MM-dd local, `padStart`). Cột Mã lỗi/Nguyên nhân + "Tình hình giải quyết" bọc `v-if="isNg"` (basic 4 cột). Ô cột cuối (ng):
```vue
<td class="px-2 py-1.5">
  <div class="flex flex-col gap-1">
    <AppCheckbox :model-value="c.resolved" :label="c.resolved ? 'Đã giải quyết' : 'Chưa'"
      @update:model-value="(v) => emit('toggle-resolved', { conditionId: c.id, resolved: v, resolvedAt: v ? (c.resolvedAt ?? today()) : null })" />
    <AppInput v-if="c.resolved" type="date" :model-value="c.resolvedAt ?? today()"
      @update:model-value="(d) => emit('toggle-resolved', { conditionId: c.id, resolved: true, resolvedAt: (d as string) || today() })" />
  </div>
</td>
```
(header "Mã lỗi"/"Nguyên nhân"/"Tình hình giải quyết" cũng `v-if="isNg"` để basic đúng 4 cột.)

- [ ] **Step 3c: TrialTimeline + MoldTrialTab:**
  - `TrialTimeline.vue`: `<ConditionTable v-if="t.conditions?.length" :conditions="t.conditions" :mode="t.type === 'trial' ? 'ng' : 'basic'" @toggle-resolved="(p) => emit('toggle-resolved', p)" />`. Cập nhật emit type `toggle-resolved` payload thêm `resolvedAt`.
  - `MoldTrialTab.vue`: `onToggleResolved(p: { conditionId: number; resolved: boolean; resolvedAt: string | null })` → `toggleResolved(p.conditionId, p.resolved, p.resolvedAt)` (try/catch + toast như S2).

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit** — `feat(fe): ConditionTable mode + ngay xu ly (resolved_at) events up`.

---

## Task 4: FE — % NG progress mỗi trial event (verify cuối)

**Files:**
- Modify: `src/features/mold-trial/ui/TrialTimeline.vue`+`.spec.ts`

**Interfaces:** Consumes `t.conditions`, `t.type`.

- [ ] **Step 1: Cập nhật test** — `TrialTimeline.spec.ts`: trial `type='trial'` có 3 conditions (1 resolved) → thấy text "1/3" + "33%" (hoặc theo format chọn); trial không có conditions / type khác → không hiện progress.

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial/ui/TrialTimeline.spec.ts`.

- [ ] **Step 3: Implement** — `TrialTimeline.vue`: helper `ngProgress(t)` → `{ done, total, pct }` (`total=t.conditions.length`, `done=filter(c=>c.resolved).length`, `pct=total?Math.round(done/total*100):0`). Với `t.type === 'trial' && t.conditions?.length`, render dòng nhỏ (trên/cạnh ConditionTable): `Đã giải quyết {{ p.done }}/{{ p.total }} NG · {{ p.pct }}%` + thanh CSS (`<div class="h-1.5 rounded bg-line"><div :style="{ width: p.pct + '%' }" class="h-full rounded bg-brand-500" /></div>`). Đỏ nhẹ khi pct<100 tuỳ ý (không bắt buộc).

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/features/mold-trial` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit** — `feat(fe): % NG da giai quyet moi lan thu tren timeline`.

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/docs/DATABASE.md` + `CLAUDE.md`: cột `resolved_at` + PATCH nhận `resolvedAt`.
- `mold-profile-fe/CLAUDE.md`: ConditionEditor/ConditionTable mode basic/ng, bỏ defects, ngày xử lý, % NG per-trial.

## Self-check
- receive=4 cột / trial=7 cột / send-fixed không bảng. Modal trial KHÔNG còn "Các lỗi NG". PATCH set resolved_at (null khi bỏ tick, hôm nay khi thiếu) qua `updateByPrimaryKey`. % NG per-trial đúng X/Y. Không commit `components.d.ts`. `mvn test -pl application/api` + `npm run build` xanh.

## Ngoài phạm vi
Xóa cột `mold_trials.defects` DB · % NG toàn khuôn · danh mục cố định.
