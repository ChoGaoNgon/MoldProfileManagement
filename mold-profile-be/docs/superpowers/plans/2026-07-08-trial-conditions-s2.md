# Ghi nhận hiện trạng thử khuôn — SLICE 2 (Resolve toggle) Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`).
> Spec: `docs/superpowers/specs/2026-07-08-trial-conditions-design.md` §3.2/§4.2. S1 đã merge (2 bảng + record conditions + serve + ConditionTable read-only). Route `PATCH /mold-trial-conditions/{conditionId}` (mold.edit) **đã seed** ở migration S1 — KHÔNG cần migration mới.

**Goal:** Tick checkbox "đã giải quyết" trên bảng hiện trạng (timeline) → lưu `resolved` qua PATCH.

**Architecture:** BE thêm `PATCH /mold-trial-conditions/{conditionId}` (body `{resolved}`) set `mold_trial_conditions.resolved`. FE đổi cột "Tình hình giải quyết" từ badge text sang `AppCheckbox`; luồng **Events Up** (ConditionTable emit → TrialTimeline re-emit → MoldTrialTab gọi `useMoldTrials.toggleResolved` → invalidate `['mold-trials',moldId]`).

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test). FE Vue 3.5 + Vite + TanStack Query + vitest.

## Global Constraints
- REQUEST→DXO flow: `ResolveConditionRequest`(hidden `conditionId` + `@NotNull Boolean resolved`) → `ResolveConditionDxo` → `bindingResultWithValidate(br, req, moldTrialService::resolveCondition)`. Path khai `endpoint.yml` `mold_trial_condition.update` + SpEL.
- Verify condition active: `selectByPrimaryKey` null / `del_flag != 0` → 404. Set qua `updateByPrimaryKeySelective` (resolved 0/1, KHÔNG null → set được cả hai chiều). `@PreAuthorize("hasAuthority('mold.edit')")`.
- Response: trả `MoldTrialListResponse.ConditionData` (đã có, `@AllArgsConstructor`, getter `isResolved`) → envelope `$.data.resolved` (mirror `record` trả TrialData `$.data....`). Files kèm: tái dùng helper batch file-per-condition của S1.
- FE **Events Up** (CLAUDE.md Props Down/Events Up): `ConditionTable` thuần UI (emit `toggle-resolved {conditionId,resolved}`), KHÔNG gọi composable/api trực tiếp. `moldId` chỉ ở `MoldTrialTab`. `AppCheckbox` dùng `:model-value` + `@update:model-value` (KHÔNG `v-model` lên prop read-only). KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild + `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build`.

---

## Task 1: BE — `PATCH /mold-trial-conditions/{conditionId}`

**Files:**
- Create: `dto/.../mold/trial/request/ResolveConditionRequest.java`, `dto/.../mold/trial/dxo/ResolveConditionDxo.java`
- Modify: `business-interface/.../service/mold/MoldTrialService.java`, `business-implementation/.../service/impl/mold/MoldTrialServiceImpl.java`, `application/api/.../controller/mold/MoldTrialConditionController.java`, `application/api/src/main/resources/endpoint.yml`
- Test: `application/api/.../controller/mold/MoldTrialControllerIntegrationTest.java`

**Interfaces:**
- Produces: `PATCH /mold-trial-conditions/{conditionId}` body `{resolved:bool}` → `ConditionData`. `MoldTrialService.resolveCondition(ResolveConditionDxo)`.

- [ ] **Step 1: Test fail** — thêm vào `MoldTrialControllerIntegrationTest.java` (dùng `recordWithConditions` để tạo → lấy `conditionId` = `om.readTree(resp).path("data").path("conditions").get(0).path("id").asLong()`):
```java
@Test
void resolveConditionTogglesResolved() throws Exception {
    long condId = seedOneCondition(); // helper: record trial 1 kèm 1 condition → trả conditions[0].id
    mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.resolved").value(true));
    Short r = jdbc.queryForObject("SELECT resolved FROM mold_trial_conditions WHERE id=?", Short.class, condId);
    org.junit.jupiter.api.Assertions.assertEquals((short) 1, r);
    // toggle lại về chưa
    mockMvc.perform(patch("/mold-trial-conditions/" + condId).servletPath("/mold-trial-conditions/" + condId)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":false}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.resolved").value(false));
}
@Test
void resolveConditionNotFound404() throws Exception {
    mockMvc.perform(patch("/mold-trial-conditions/999999").servletPath("/mold-trial-conditions/999999")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                    .header("Authorization", "Bearer " + admin()))
            .andExpect(status().isNotFound());
}
@Test
void resolveConditionDeniedWithoutEdit() throws Exception {
    mockMvc.perform(patch("/mold-trial-conditions/1").servletPath("/mold-trial-conditions/1")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"resolved\":true}")
                    .header("Authorization", "Bearer " + noMoldPermission()))
            .andExpect(status().isForbidden());
}
```
Helper `seedOneCondition()`: gọi lại logic `recordWithConditions` (record `/molds/1/trials` với 1 condition, 0 file cho gọn) → parse trả `conditions[0].id`. Import `MockMvcRequestBuilders.patch`. (RBAC 403 chạy TRƯỚC khi vào service nên condId không cần tồn tại.)

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest#resolveConditionTogglesResolved` → FAIL (route chưa có handler → 500/404).

- [ ] **Step 3a: DTO** — `ResolveConditionRequest.java`:
```java
@Data
public class ResolveConditionRequest extends REQUEST {
    @Schema(hidden = true)
    private Long conditionId; // set từ path param
    @NotNull(message = "Trạng thái giải quyết bắt buộc")
    private Boolean resolved;
    @Override
    public ResolveConditionDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        ResolveConditionDxo dxo = new ResolveConditionDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
```
`ResolveConditionDxo.java`: `@Data class ... extends DXO { private Long conditionId; private Boolean resolved; @Override public <T extends PRM> T toPrm() { return null; } }`.

- [ ] **Step 3b: Service** — `MoldTrialService.java` thêm `MoldTrialListResponse.ConditionData resolveCondition(ResolveConditionDxo dxo);`. Impl:
```java
@Override
@Transactional
public MoldTrialListResponse.ConditionData resolveCondition(ResolveConditionDxo dxo) {
    MoldTrialCondition c = moldTrialConditionMapper.selectByPrimaryKey(dxo.getConditionId());
    if (c == null || !EDeleteFlag.NOT_DELETED.getCode().equals(c.getDelFlag())) {
        throw new ServiceException(HttpStatus.NOT_FOUND, "Không tìm thấy hiện trạng: " + dxo.getConditionId());
    }
    boolean resolved = Boolean.TRUE.equals(dxo.getResolved());
    MoldTrialCondition patch = new MoldTrialCondition();
    patch.setId(c.getId());
    patch.setResolved(resolved ? (short) 1 : (short) 0);
    moldTrialConditionMapper.updateByPrimaryKeySelective(patch);
    log.info("ResolveCondition conditionId={} resolved={}", c.getId(), resolved);
    // files kèm: tái dùng helper batch file-per-condition của S1 (dùng trong findConditionsByTrialIds)
    List<MoldTrialListResponse.TrialFileData> files =
            filesByConditionIds(List.of(c.getId())).getOrDefault(c.getId(), List.of());
    return new MoldTrialListResponse.ConditionData(c.getId(), c.getSeq(), c.getCategory(),
            c.getDescription(), c.getErrorCode(), c.getCause(), resolved, files);
}
```
> `filesByConditionIds(...)` = tên helper đã có ở S1 dựng `Map<Long,List<TrialFileData>>` từ `customTrialConditionMapper` (dùng lại đúng method S1 — kiểm tên thật trong impl, KHÔNG tạo query mới). Nếu S1 gói inline trong `findConditionsByTrialIds` → extract 1 helper private tái dùng cho cả 2 chỗ (DRY).

- [ ] **Step 3c: Controller + endpoint** — `endpoint.yml` thêm (cạnh `mold_trial_cond_file`):
```yaml
  mold_trial_condition:
    update: /mold-trial-conditions/{conditionId}
```
`MoldTrialConditionController` thêm handler (import `@Valid`, `BindingResult`, `@PatchMapping`, `@RequestBody`, `@PathVariable`):
```java
@Operation(summary = "Cập nhật tình hình giải quyết 1 dòng hiện trạng")
@PreAuthorize("hasAuthority('mold.edit')")
@PatchMapping(value = "${endpoint.mold_trial_condition.update}")
public ResponseEntity<MoldTrialListResponse.ConditionData> resolve(
        @PathVariable("conditionId") Long conditionId,
        @Valid @RequestBody ResolveConditionRequest req, BindingResult br) throws Exception {
    req.setConditionId(conditionId);
    return ResponseEntity.ok((MoldTrialListResponse.ConditionData)
            bindingResultWithValidate(br, req, moldTrialService::resolveCondition));
}
```

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.
```
mvn install -DskipTests -q -pl dto,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldTrialControllerIntegrationTest
```

- [ ] **Step 5: Commit** — `feat(be): PATCH /mold-trial-conditions/{id} toggle resolved hien trang`.

---

## Task 2: FE — Checkbox toggle + Events Up (verify cuối)

**Files:**
- Modify: `src/features/mold-trial/api/moldTrialApi.ts`, `model/useMoldTrials.ts`, `ui/ConditionTable.vue`+`.spec.ts`, `ui/TrialTimeline.vue`+`.spec.ts`, `ui/MoldTrialTab.vue`+`.spec.ts`

**Interfaces:**
- Consumes: BE `PATCH /mold-trial-conditions/{id}`, `AppCheckbox`, `TrialCondition`.

- [ ] **Step 1: Cập nhật test** — `ConditionTable.spec.ts`: đổi 2 assert text `'Chưa'`/`'Đã giải quyết'` → assert `input[type=checkbox]`: checkbox thứ 2 (resolved:true) checked, thứ 1 unchecked; click checkbox thứ 1 → emit `toggle-resolved` với `{conditionId:1, resolved:true}`:
```ts
it('checkbox theo resolved + emit toggle-resolved khi click', async () => {
  const w = mount(ConditionTable, { props: { conditions } })
  const boxes = w.findAll('input[type=checkbox]')
  expect(boxes).toHaveLength(2)
  expect((boxes[1]!.element as HTMLInputElement).checked).toBe(true)
  await boxes[0]!.setValue(true)
  expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 1, resolved: true }])
})
```
`MoldTrialTab.spec.ts`: nếu stub TrialTimeline → thêm khả năng emit; hoặc thêm assert `toggleResolved` mock được gọi (điều chỉnh theo mock hiện có, mock `useMoldTrials` trả thêm `toggleResolved: vi.fn()`).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-trial`.

- [ ] **Step 3a: api** — `moldTrialApi.ts` thêm:
```ts
/** Cập nhật tình hình giải quyết 1 dòng hiện trạng. PATCH /mold-trial-conditions/{conditionId}. */
export async function patchConditionResolved(conditionId: number, resolved: boolean): Promise<void> {
  await httpClient.patch(`/mold-trial-conditions/${conditionId}`, { resolved })
}
```

- [ ] **Step 3b: useMoldTrials** — import `patchConditionResolved`; thêm mutation + return:
```ts
const resolveCondition = useMutation({
  mutationFn: (p: { conditionId: number; resolved: boolean }) => patchConditionResolved(p.conditionId, p.resolved),
  onSuccess: () => qc.invalidateQueries({ queryKey: ['mold-trials', idRef.value] }),
})
// return thêm:
toggleResolved: (conditionId: number, resolved: boolean) => resolveCondition.mutateAsync({ conditionId, resolved }),
isResolving: resolveCondition.isPending,
```

- [ ] **Step 3c: ConditionTable** — import `AppCheckbox`; `const emit = defineEmits<{ 'toggle-resolved': [payload: { conditionId: number; resolved: boolean }] }>()`; thay ô cột cuối:
```vue
<td class="px-2 py-1.5">
  <AppCheckbox
    :model-value="c.resolved"
    :label="c.resolved ? 'Đã giải quyết' : 'Chưa'"
    @update:model-value="(v) => emit('toggle-resolved', { conditionId: c.id, resolved: v })"
  />
</td>
```
(bỏ import `StatusBadge` nếu không còn dùng.)

- [ ] **Step 3d: TrialTimeline (re-emit)** — `defineEmits<{ 'toggle-resolved': [p: { conditionId: number; resolved: boolean }] }>()`; render:
```vue
<ConditionTable v-if="t.conditions?.length" :conditions="t.conditions"
  @toggle-resolved="(p) => emit('toggle-resolved', p)" />
```

- [ ] **Step 3e: MoldTrialTab** — lấy `toggleResolved` từ `useMoldTrials`; bắt event + toast lỗi:
```ts
const { trials, isLoading, record, isRecording, toggleResolved } = useMoldTrials(() => props.moldId)
async function onToggleResolved(p: { conditionId: number; resolved: boolean }): Promise<void> {
  try { await toggleResolved(p.conditionId, p.resolved) }
  catch (err) { log.warn('resolveFailed', { ...p, err }); toast.add({ title: 'Cập nhật thất bại', color: 'error' }) }
}
```
render: `<TrialTimeline :trials="trials" :loading="isLoading" @toggle-resolved="onToggleResolved" />`.

- [ ] **Step 4: Pass + verify cuối** — `npm test -- --run src/features/mold-trial` PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit** — `feat(fe): checkbox toggle 'da giai quyet' hien trang (events up + invalidate)`.

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/CLAUDE.md`: callout hiện trạng — bỏ "PATCH … CHƯA có controller/service (slice 2)", ghi endpoint resolve đã có.
- `mold-profile-fe/CLAUDE.md`: ConditionTable checkbox toggle (Events Up qua TrialTimeline→MoldTrialTab).

## Self-check
- PATCH set resolved 2 chiều (0/1) qua selective; 404 khi không tồn tại/đã xóa; 403 không mold.edit. Response `$.data.resolved`. Events Up giữ ConditionTable thuần UI; invalidate `['mold-trials',moldId]` → badge/checkbox phản ánh ngay. Không commit `components.d.ts`. `mvn test -pl application/api` + `npm run build` xanh.

## Hoàn tất feature
Sau S2: feature "Ghi nhận hiện trạng thử khuôn" XONG (S1 model+ghi nhận+hiển thị, S2 resolve toggle).
