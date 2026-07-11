# Ghi nhận shot khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`).
> **Code hiện tại (đọc trước):** `scratchpad/shot-be-context.md` (BE) + `scratchpad/shot-fe-context.md` (FE). Spec: `docs/superpowers/specs/2026-07-11-mold-shot-recording-design.md`. Nền: main `007c8e8` (bảo dưỡng #59 đã merge).

**Goal:** Nhập **số shot ban đầu** lúc tạo khuôn + **ghi nhận shot hàng ngày** (cộng dồn) → `shots_after_maint` chạm ngưỡng → khuôn tự vào màn Bảo dưỡng (#59).

**Architecture:** KHÔNG bảng/cột mới (dùng `molds.total_shots`/`shots_after_maint` + `activity_log`). `POST /molds/{id}/shots` cộng dồn (cho số âm để điều chỉnh) + ghi activity. FE: field create + read-only edit + `ShotRecordModal` từ action trên danh sách Khuôn MP.

**Tech Stack:** BE Spring Boot 3.3.5 / Java 21 / MyBatis / H2(test). FE Vue 3.5 + Vite + TanStack Query + vitest.

## Global Constraints
- Tạo khuôn: `initialShots` (≥0, default 0) → set **`total_shots = X` VÀ `shots_after_maint = X`**. Update request KHÔNG nhận 2 field này.
- Ghi nhận shot: **delta** (cho **âm** để điều chỉnh); `newTotal = (total_shots ?? 0) + shots`, `newAfter = (shots_after_maint ?? 0) + shots`; **`newTotal < 0` hoặc `newAfter < 0` → 400** "Số shot sau điều chỉnh không được âm". Cùng transaction + `MoldActivityEvent.forMold` UPDATE (detail JSON: shotDate/shots/before→after/note).
- KHÔNG migration bảng — **chỉ seed route** `POST /molds/{id}/shots` → `mold.edit` (+ test `data.sql`). Timestamp > `20260711100000`.
- Feature CRUD pattern (endpoint.yml+SpEL, REQUEST→DXO `bindingResultWithValidate`, `@PreAuthorize`, `ServiceException`). KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild + `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build`.

---

## Task 1: BE — `initialShots` (create) + `POST /molds/{id}/shots`

**Files:**
- Create: migration `.../scripts/20260711140000_route_mold_shots.sql`, `dto/.../mold/shot/{request/RecordShotRequest, dxo/RecordShotDxo, response/ShotRecordResponse}.java`
- Modify: `dto/.../mold/request/MoldCreateRequest.java`+`dxo/MoldCreateDxo.java` (+initialShots), `business-implementation/.../mold/MoldServiceImpl.java` (create set 2 cột + `recordShot`), `business-interface/.../mold/MoldService.java`, `application/api/.../controller/mold/MoldController.java`, `endpoint.yml`, test `data.sql`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:** Produces `POST /molds` (+`initialShots`); `POST /molds/{id}/shots` → `{moldId,totalShots,shotsAfterMaint,maintShotThreshold,dueByShot}`.

- [ ] **Step 1: Test fail** — thêm vào `MoldControllerIntegrationTest.java` (bám `@AfterEach` + helper `admin()`/`noMoldPermission()` trong `shot-be-context.md` mục 7):
```java
@Test
void createWithInitialShotsSetsBothColumns() throws Exception {
    // POST /molds với initialShots=5000 (giữ nguyên payload create hợp lệ hiện có + thêm field)
    // → assert DB: total_shots=5000 AND shots_after_maint=5000
}
@Test
void recordShotAccumulatesAndLogs() throws Exception {
    long moldId = jdbc.queryForObject("SELECT mold_id FROM molds WHERE code='K_S-1'", Long.class); // seed trong test
    mockMvc.perform(post("/molds/"+moldId+"/shots").servletPath("/molds/"+moldId+"/shots")
                    .contentType(MediaType.APPLICATION_JSON).content("{\"shotDate\":\"2026-07-11\",\"shots\":3000,\"note\":\"ca 1\"}")
                    .header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalShots").value(8000))      // seed 5000 + 3000
            .andExpect(jsonPath("$.data.shotsAfterMaint").value(8000));
    // activity_log có 1 dòng mới cho mold này
    Long logs = jdbc.queryForObject("SELECT COUNT(*) FROM activity_log WHERE mold_id=?", Long.class, moldId);
    org.junit.jupiter.api.Assertions.assertTrue(logs >= 1);
}
@Test
void recordNegativeShotAdjustsDown() throws Exception { /* shots=-1000 → total giảm 1000, không lỗi */ }
@Test
void recordNegativeTooLarge400() throws Exception { /* shots=-999999999 → 400 */ }
@Test
void recordShotDeniedWithoutEdit() throws Exception { /* noMoldPermission() → 403 */ }
```
Seed khuôn `K_S-1` (production, total_shots=5000, shots_after_maint=5000, maint_shot_threshold=100000) trong `@BeforeEach`/đầu test; `@AfterEach` dọn `activity_log` + molds `K_S%`.

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#recordShotAccumulatesAndLogs` → FAIL.

- [ ] **Step 3a: Migration seed route** — `20260711140000_route_mold_shots.sql`:
```sql
-- // route_mold_shots
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'POST', '/molds/{id}/shots', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.edit'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method='POST' AND rp.path_pattern='/molds/{id}/shots');
-- //@UNDO
DELETE FROM route_permissions WHERE http_method='POST' AND path_pattern='/molds/{id}/shots';
```
Test `data.sql`: thêm route `('POST','/molds/{id}/shots', <perm_id mold.edit>)`.

- [ ] **Step 3b: DTO** —
  - `MoldCreateRequest` + `MoldCreateDxo`: thêm `@PositiveOrZero private Long initialShots = 0L;` (mẫu `maintShotThreshold`).
  - `RecordShotRequest extends REQUEST` (folder `dto/.../mold/shot/request/`): `@Schema(hidden) Long moldId;` · `@JsonFormat(pattern="yyyy-MM-dd") private Date shotDate;` (null → hôm nay ở service) · `@NotNull private Long shots;` (**cho âm**) · `private String note;` · `toDxo()` BeanUtils. `RecordShotDxo extends DXO`. `ShotRecordResponse extends RESPONSE` (`@JsonProperty("data") ShotData` + `of(...)`; inner `ShotData{Long moldId; Long totalShots; Long shotsAfterMaint; Long maintShotThreshold; boolean dueByShot;}`).

- [ ] **Step 3c: Service** —
  - `MoldServiceImpl.create(...)`: sau khi build entity `Mold`, set `m.setTotalShots(dxo.getInitialShots() != null ? dxo.getInitialShots() : 0L)` + `m.setShotsAfterMaint(same)`.
  - `MoldService` + impl thêm:
```java
@Override
@Transactional
public ShotRecordResponse recordShot(RecordShotDxo dxo) {
    Mold m = findActiveOrThrow(dxo.getMoldId());           // 404 (dùng helper sẵn có)
    long before1 = m.getTotalShots() != null ? m.getTotalShots() : 0L;
    long before2 = m.getShotsAfterMaint() != null ? m.getShotsAfterMaint() : 0L;
    long delta = dxo.getShots();
    long after1 = before1 + delta, after2 = before2 + delta;
    if (after1 < 0 || after2 < 0) {
        throw new ServiceException(HttpStatus.BAD_REQUEST, "Số shot sau điều chỉnh không được âm");
    }
    Mold patch = new Mold();
    patch.setMoldId(m.getMoldId()); patch.setTotalShots(after1); patch.setShotsAfterMaint(after2);
    moldMapper.updateByPrimaryKeySelective(patch);
    Date shotDate = dxo.getShotDate() != null ? dxo.getShotDate() : new Date();
    log.info("RecordShot moldId={} shots={} total={}->{} afterMaint={}->{}", m.getMoldId(), delta, before1, after1, before2, after2);
    events.publishEvent(MoldActivityEvent.forMold(/* chữ ký THẬT — xem shot-be-context mục 2 */));
    // detail JSON: {shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note} qua JsonUtil.toJsonOrNull(objectMapper, map)
    boolean dueByShot = m.getMaintShotThreshold() != null && after2 >= m.getMaintShotThreshold();
    return ShotRecordResponse.of(m.getMoldId(), after1, after2, m.getMaintShotThreshold(), dueByShot);
}
```
  - `MoldController`: `@PostMapping("${endpoint.mold.shots}")` (`@PreAuthorize("hasAuthority('mold.edit')")`, `@Valid @RequestBody RecordShotRequest`, set moldId từ path, `bindingResultWithValidate(br, req, moldService::recordShot)`). `endpoint.yml` `mold.shots: /molds/{id}/shots`.

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.
```
mvn install -DskipTests -q -pl dto,business/business-interface,business/business-implementation -am
mvn test -pl application/api -Dtest=MoldControllerIntegrationTest
```

- [ ] **Step 5: Commit** — `feat(be): initialShots khi tao khuon + POST /molds/{id}/shots (cong don + activity log)`.

---

## Task 2: FE — field shot ban đầu + `ShotRecordModal` + action danh sách

**Files:**
- Create: `src/features/mold-shots/{api/moldShotApi.ts, model/useMoldShots.ts, ui/ShotRecordModal.vue, index.ts}`
- Modify: `src/shared/validation/moldSchema.ts` (+initialShots), `src/features/mold-form/ui/MoldFormModal.vue` (+field create, read-only edit), `src/features/mold-form/model/mapMoldToForm.ts`, `src/pages/MoldListPage.vue` + `src/features/mold-list/ui/MoldListTable.vue` (action)
- Test: `ShotRecordModal.spec.ts`, cập nhật `MoldFormModal.spec.ts`/`MoldListPage.spec.ts` nếu có

**Interfaces:** Produces `recordShot(moldId, body)`; `ShotRecordModal` props `{open, moldId}`.

- [ ] **Step 1: Test fail** — `ShotRecordModal.spec.ts` (field Ngày/Số shot/Ghi chú + submit emit body đúng; cho số âm). Cập nhật `MoldFormModal.spec.ts`: modal Thêm có "Số shot ban đầu"; modal Sửa KHÔNG có field đó (hiện read-only).

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-shots src/features/mold-form`.

- [ ] **Step 3: Implement** (bám `shot-fe-context.md`):
  - `moldSchema.ts`: `initialShots: z.coerce.number().int('Số shot phải là số nguyên').nonnegative('Số shot không được âm')` (chỉ dùng ở create). `mapMoldToForm`/`emptyForm`: `initialShots = '0'`.
  - `MoldFormModal.vue`: **chỉ modal Thêm** — thêm field `{ key: 'initialShots', label: 'Số shot ban đầu', number: true }` (cạnh 'Ngưỡng shot bảo trì'); payload create gửi `initialShots`. **Modal Sửa** — KHÔNG field đó; thêm dòng read-only: `Tổng shot: {{ mold.totalShots ?? 0 }} · Shot sau bảo dưỡng: {{ mold.shotsAfterMaint ?? 0 }} / {{ mold.maintShotThreshold }}` (tô đỏ khi `shotsAfterMaint >= maintShotThreshold`). (Nếu `MoldDetail` type/response chưa có 3 field → bổ sung, xem `shot-be-context.md` mục 5.)
  - `moldShotApi.ts`: `recordShot(moldId, {shotDate, shots, note})` → `httpClient.post('/molds/'+moldId+'/shots', body)` → unwrap `data.data`.
  - `useMoldShots(moldId)`: mutation → onSuccess invalidate `['molds']` + `['maintenance-due']` + `['mold-activities', moldId]`.
  - `ShotRecordModal.vue` (ModalShell, mẫu `HandoverModal`): **Ngày** (`AppInput type=date`, mặc định hôm nay) · **Số shot** (`AppInput` number, helper "Nhập số âm để điều chỉnh giảm") · **Ghi chú** (textarea). Submit → emit `submit({shotDate, shots, note})`.
  - `MoldListTable.vue` / `MoldListPage.vue`: thêm action **"Ghi nhận shot"** (nút icon mỗi dòng) — **chỉ khi `stage === 'production'`** (danh sách Khuôn MP) → mở `ShotRecordModal`; submit → `useMoldShots.record(...)` + toast "Đã ghi nhận shot" (+ toast phụ "Khuôn đã đến hạn bảo dưỡng" nếu `dueByShot`).

- [ ] **Step 4: Pass + typecheck** — spec PASS; `npm run typecheck` PASS.

- [ ] **Step 5: Commit** — `feat(fe): so shot ban dau + ShotRecordModal + action ghi nhan shot`.

---

## Task 3: FE — lịch sử shot + verify cuối

**Files:** Modify `src/features/mold-history/ui/MoldHistoryTimeline.vue`+spec (render detail event shot).

**Interfaces:** Consumes `activity_log` detail JSON của event shot.

- [ ] **Step 1: Cập nhật test** — `MoldHistoryTimeline.spec.ts`: activity có detail `{shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note}` → render "Ghi nhận shot: +3.000" + "Tổng: 5.000 → 8.000".

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-history`.

- [ ] **Step 3: Implement** — `MoldHistoryTimeline.vue`: nhận diện event shot (detail có key `shots`) → render dòng riêng: `Ghi nhận shot: {{ shots > 0 ? '+' : '' }}{{ shots }} (ngày dd/MM)` + `Tổng: {before} → {after}` + `Sau BD: {before} → {after}` + ghi chú. (Giữ nguyên render các event khác.)

- [ ] **Step 4: Pass + verify cuối** — spec PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit** — `feat(fe): hien thi ghi nhan shot trong lich su khuon`.

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/CLAUDE.md`: endpoint `POST /molds/{id}/shots` + `initialShots` ở create + khép vòng với bảo dưỡng. `mold-profile-be/docs/DATABASE.md`: ghi rõ `total_shots`/`shots_after_maint` giờ có nguồn nhập (không thêm bảng). `mold-profile-fe/CLAUDE.md`: feature `mold-shots` + field create + read-only edit.

## Self-check
- create set CẢ 2 cột = initialShots. recordShot cộng dồn + cho âm + 400 khi âm sau cộng + activity log detail. Update KHÔNG đụng shot. Action chỉ ở danh sách Khuôn MP. Invalidate `maintenance-due` (khép vòng #59). Không commit `components.d.ts`. `mvn test -pl application/api` + `npm run build` xanh.

## Ngoài phạm vi
Nhập hàng loạt/import Excel · bảng `mold_shot_logs` · chặn trùng ngày · lấy shot tự động từ máy/MES.
