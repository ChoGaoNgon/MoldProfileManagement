# Part B — Mốc 3 màu on-time (BE late redefine + FE 3 màu) Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`).
> **Code hiện tại:** `scratchpad/partB-context.md`. Spec: `docs/superpowers/specs/2026-07-08-trial-ng-ui-and-milestone-ontime-design.md` (Part B). Nền: main `93e00a6`.

**Goal:** Mốc đã có ghi nhận thực tế → coi đúng tiến độ (xanh lá) dù trễ; chỉ mốc chưa làm & quá hạn mới đỏ; dashboard "khuôn chậm" tính lại.

**Architecture:** BE đổi công thức `late` (bỏ vế `actual > plan`) ở 3 chỗ (findByMold + dashboard countNewMold + findList). FE `MilestoneTimeline` suy 3 màu.

**Tech Stack:** BE Spring Boot 3.3.5 / MyBatis / H2(test). FE Vue 3.5 + vitest.

## Global Constraints
- **`late` mới** (đỏ) = `actual_date IS NULL AND plan_date IS NOT NULL AND plan_date < CURRENT_DATE`. Bỏ vế `(actual_date IS NOT NULL AND actual_date > plan_date)` ở CẢ 3 chỗ.
- **FE 3 màu ưu tiên**: `actualDate` có → **xanh lá `#27ae60`** (đúng tiến độ); else `late` → **đỏ `#c0392b`** (chậm); else → **xanh dương** `bg-brand-500` (kế hoạch). (Nhất quán: BE late=0 khi actual set → FE green.)
- SQL H2-safe (`CURRENT_DATE`, EXISTS correlated). KHÔNG commit `components.d.ts`.
- **Verify BE (JDK21):** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`; rebuild + `mvn test -pl application/api`. **FE:** `npm run typecheck`+`npm test -- --run`+`npm run build`.

---

## Task 1: BE — đổi `late` (3 chỗ) + dashboard

**Files:**
- Modify: `persistence/.../dao/custom/CustomMoldMilestoneMapper.xml` (CASE late), `persistence/.../dao/custom/CustomMoldMapper.xml` (countNewMold + findList EXISTS)
- Test: `application/api/.../controller/mold/MoldMilestoneControllerIntegrationTest.java`, `MoldControllerIntegrationTest.java`

**Interfaces:** Produces `late`/dashboard delayed theo định nghĩa mới.

- [ ] **Step 1: Test fail** — 
  - `MoldMilestoneControllerIntegrationTest`: thêm test — mốc có `actual_date` TRỄ hơn plan (vd plan 2026-07-01, actual 2026-07-05) → `late=false` (GET milestones trả `late:false`); mốc `actual null, plan 2026-07-01 (<today)` → `late:true`.
```java
@Test
void milestoneWithActualNotLateEvenIfAfterPlan() throws Exception {
    jdbc.update("INSERT INTO mold_milestones (mold_id,code,seq,plan_date,actual_date,del_flag,created_by,updated_by) "
            + "VALUES (1,'T0',0,DATE '2026-07-01',DATE '2026-07-05',0,'system','system')");
    mockMvc.perform(get("/molds/1/milestones").servletPath("/molds/1/milestones").header("Authorization","Bearer "+admin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[?(@.code=='T0')].late").value(org.hamcrest.Matchers.hasItem(false)));
}
```
  - `MoldControllerIntegrationTest`: mốc `actual > plan` (đã ghi nhận trễ) → khuôn KHÔNG delayed (`new-mold-kpi.delayed` không đếm; `?delayed=true` không lọt); mốc `actual null & plan<today` → delayed. (Điều chỉnh test `listFilterDelayedByMilestone`/`newMoldKpiDelayedByMilestone` hiện có: đảm bảo seed mốc đỏ dùng `actual null & plan quá hạn`, và thêm case mốc actual-trễ KHÔNG bị tính.)

- [ ] **Step 2: Chạy fail** — `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest#milestoneWithActualNotLateEvenIfAfterPlan` → FAIL (hiện `actual>plan` → late=true).

- [ ] **Step 3a: `CustomMoldMilestoneMapper.xml`** — CASE `late` (bám `partB-context.md` mục 1):
```sql
CASE WHEN actual_date IS NULL AND plan_date IS NOT NULL AND plan_date &lt; CURRENT_DATE
     THEN 1 ELSE 0 END AS late
```
(bỏ vế `(actual_date IS NOT NULL AND actual_date > plan_date) OR`.)

- [ ] **Step 3b: `CustomMoldMapper.xml`** — `countNewMold` (SUM CASE EXISTS) + `findList` (`<if test="delayed">` EXISTS): đổi điều kiện trong EXISTS thành:
```sql
AND ms.actual_date IS NULL AND ms.plan_date IS NOT NULL AND ms.plan_date &lt; CURRENT_DATE
```
(bỏ vế `((ms.actual_date IS NOT NULL AND ms.actual_date > ms.plan_date) OR (...))` → chỉ giữ nhánh chưa-làm-quá-hạn). Sửa cả 2 query.

- [ ] **Step 4: Pass** — rebuild + `mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest,MoldControllerIntegrationTest` PASS + `mvn test -pl application/api` toàn bộ PASS.
```
mvn install -DskipTests -q -pl persistence -am
mvn test -pl application/api -Dtest=MoldMilestoneControllerIntegrationTest,MoldControllerIntegrationTest
```

- [ ] **Step 5: Commit** — `feat(be): moc da ghi nhan = dung tien do (late chi khi chua lam + qua han) + dashboard`.

---

## Task 2: FE — `MilestoneTimeline` 3 màu (verify cuối)

**Files:** Modify `src/features/mold-milestone/ui/MilestoneTimeline.vue`+`.spec.ts`.

**Interfaces:** Consumes `Milestone` (`late`, `actualDate`).

- [ ] **Step 1: Cập nhật test** — `MilestoneTimeline.spec.ts`: (a) mốc `actualDate` có (dù trễ, `late:false`) → markup chứa `#27ae60` (xanh lá); (b) mốc `late:true` (actual null) → `#c0392b`; (c) mốc tương lai (`late:false`, actual null) → KHÔNG `#27ae60`/`#c0392b` (dùng bg-brand-500). Cập nhật test cũ (`#c0392b` cho late) nếu cần. Thêm assert legend "Đúng tiến độ"/"Chậm"/"Kế hoạch".

- [ ] **Step 2: Chạy fail** — `npm test -- --run src/features/mold-milestone/ui/MilestoneTimeline.spec.ts`.

- [ ] **Step 3: Implement** — `MilestoneTimeline.vue`: thêm helper màu:
```ts
const GREEN = '#27ae60', RED = '#c0392b'
function dotColor(m: Milestone): string | undefined {
  if (m.actualDate) return GREEN      // đã ghi nhận (dù trễ) = đúng tiến độ
  if (m.late) return RED              // chưa làm + quá hạn = chậm
  return undefined                    // else = kế hoạch (bg-brand-500 mặc định)
}
```
Áp `:style="dotColor(m) ? { background: dotColor(m) } : undefined"` + `:class="!dotColor(m) && 'bg-brand-500'"` cho chấm; `:style="dotColor(m) ? { color: dotColor(m) } : undefined"` + `:class="!dotColor(m) && 'text-ink'"` cho code; text ngày tương tự. (Thay logic `m.late ? RED : ...` cũ.) Thêm legend hàng nhỏ dưới tiêu đề:
```vue
<div class="mb-2 flex gap-3 text-[11px] text-muted">
  <span class="flex items-center gap-1"><span class="size-2 rounded-full" style="background:#27ae60" />Đúng tiến độ</span>
  <span class="flex items-center gap-1"><span class="size-2 rounded-full" style="background:#c0392b" />Chậm</span>
  <span class="flex items-center gap-1"><span class="size-2 rounded-full bg-brand-500" />Kế hoạch</span>
</div>
```

- [ ] **Step 4: Pass + verify cuối** — spec PASS · `npm run typecheck` PASS · `npm test -- --run` TOÀN BỘ PASS · `npm run build` PASS.

- [ ] **Step 5: Commit** — `feat(fe): MilestoneTimeline 3 mau (xanh la dung tien do / do cham / xanh duong ke hoach) + legend`.

---

## Cập nhật tài liệu (trước PR)
- `mold-profile-be/CLAUDE.md`: đổi định nghĩa `late` (mốc đã ghi nhận trễ = đúng tiến độ) + dashboard delayed theo công thức mới.
- `mold-profile-fe/CLAUDE.md`: MilestoneTimeline 3 màu.

## Self-check
- `late` bỏ vế `actual>plan` ở CẢ 3 chỗ (findByMold + countNewMold + findList) — sửa đồng bộ. FE 3 màu ưu tiên actualDate→green. Dashboard delayed đổi theo. Không commit `components.d.ts`. `mvn test -pl application/api` + `npm run build` xanh.

## Ngoài phạm vi
Part A (UI thử NG). Tách `<sql>` fragment EXISTS dùng chung (nợ cũ, không bắt buộc slice này).
