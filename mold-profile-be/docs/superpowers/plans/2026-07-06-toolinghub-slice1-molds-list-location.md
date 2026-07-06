# ToolingHub Slice 1 — Danh sách + Vị trí khuôn — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng 3 màn nghiệp vụ thật (Danh sách khuôn MP, Danh sách khuôn mới, Vị trí khuôn) + modal Thêm/Sửa khuôn đầy đủ + xuất Excel + xem lịch sử thay đổi khuôn (như v1), thay các placeholder hiện tại.

**Architecture:** Bảng `molds` đã có sẵn gần hết cột prototype cần → chỉ thêm 1 cột `runner_type` + enum `EMoldStatus`. BE mở rộng list response (thêm cột prototype + `productCodes` gộp không N+1) + endpoint xuất Excel bằng Apache POI (viết theo hướng nạp template sau). FE refactor `mold-list` từ `UTable` sang `DataTable` design-system, 3 page dùng chung 1 bảng lọc theo `stage`, form giữ 42 field NMD + thêm 2 field mới.

**Tech Stack:** BE — Spring Boot 3.3.5, Java 21, MyBatis, PostgreSQL 16 / H2 test, Apache POI (mới). FE — Vue 3.5 + Vite, Nuxt UI v3, TanStack Query, Zod, TypeScript.

## Global Constraints

- **Ngôn ngữ artifact hướng người dùng:** tiếng Việt (label, tiêu đề, message). Code/định danh theo convention dự án.
- **BE Feature CRUD pattern (mold-profile-be/CLAUDE.md):** list endpoint qua REQUEST→DXO (`bindingResultWithValidate`), KHÔNG `@RequestParam` rời rạc; path ở `endpoint.yml` + SpEL; `@PreAuthorize("hasAuthority('mold.view')")`; soft-delete `del_flag` qua `EDeleteFlag`; order-by qua `Entity.Column.x`; string DB-code qua enum `framework/enums`; integration test H2 KHÔNG mock.
- **MyBatis custom mapper:** chỉ tạo khi generated không làm được (ở đây: batch product-codes theo tập moldId = join/`IN` → cần custom). Mapper viết tay KHÔNG cần `@Mapper`; XML cùng package, có `resultMap`/projection tường minh.
- **route_permissions.path_pattern** viết theo servletPath, KHÔNG có `/api/v1`. Route chưa seed → 403.
- **Apache POI:** Spring Boot BOM 3.3.5 KHÔNG quản version POI → phải khai `<version>` tường minh (dùng `<poi.version>5.3.0</poi.version>`).
- **Migration mới:** timestamp phải > `20260702100000`; dùng `20260706120000_...`. Format: header `-- // <name>`, forward SQL, `-- //@UNDO`, reverse SQL; seed idempotent `WHERE NOT EXISTS`.
- **Regenerate entity cần DB sống** — không khả thi trong task runner. Thêm cột vào `Mold.java` bằng tay (mirror đúng output generator: field + `Column` enum entry). Ghi rõ đây là ngoại lệ có chủ đích.
- **Nhật ký thay đổi (yêu cầu user):** MỌI thao tác CUD khuôn ghi vào `activity_log` (BE đã có sẵn qua `MoldActivityEvent` — Slice 1 chỉ thêm `runnerType` vào `MoldDiff.TRACKED`; `status` đã track sẵn). Xem lại lịch sử trong modal Sửa (Task 10) qua `GET /molds/{id}/activities`. KHÔNG bỏ/nới lỏng logging hiện có.
- **Prototype (nguồn "giống i xì"):** `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` dòng 183. Cột Danh sách: No · Mã khuôn (đậm màu brand `#6b6fbf`) · Mã sản phẩm · Vật liệu · Số cavity · Runner · Vòng ring · Kích thước · Tình trạng. Cột Vị trí: No · Mã khuôn · Mã sản phẩm · Vị trí hiện tại · Trạng thái.
- **StatusBadge map (khớp `tokens.ts BADGE.status` + prototype):** active→`ok`(xanh) · maintenance→`warn`(cam) · repair→`danger`(đỏ) · stopped→`neutral`(xám); giá trị lạ → `neutral`.
- **FE component design-system:** dùng `DataTable`/`AppButton`/`AppInput`/`AppSelect`/`StatusBadge`/`ModalShell` ở `src/shared/components/`; KHÔNG dùng `UTable` cho bảng mới.
- **Verify FE:** `npm run typecheck` + `npm test` + (task cuối) `npm run build` phải xanh. KHÔNG commit `components.d.ts`.
- **Build BE cần JDK 21:** `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'`. Test API: `mvn test -pl application/api`.

---

## File Structure

**Backend (mold-profile-be):**
- `framework/.../enums/EMoldStatus.java` — **tạo**: enum 4 trạng thái khuôn (code+label).
- `mybatis-schema-migration/.../scripts/20260706120000_expand_molds_runner_status.sql` — **tạo**: ALTER add `runner_type` + seed route `/molds/export`.
- `entity/.../generator/Mold.java` — **sửa**: thêm field `runnerType` + `Column.runnerType`.
- `application/api/src/test/resources/schema.sql` — **sửa**: thêm cột `runner_type` vào bảng `molds` (test H2).
- `application/api/src/test/resources/data.sql` — **sửa**: seed `runner_type`/`status`/`mold_pos`/`core_material`/`cavity`/`locating_ring`/`size` cho molds + route `/molds/export`.
- `dto/.../mold/response/MoldResponse.java` + `MoldOverviewResponse.java` — **sửa**: thêm `runnerType`.
- `entity/.../projection/MoldProductCode.java` — **tạo**: projection {moldId, code} cho batch.
- `persistence/.../dao/custom/CustomMoldProductMapper.{java,xml}` — **tạo**: batch codes theo tập moldId.
- `business/business-interface/.../service/mold/MoldProductService.java` + impl — **sửa**: thêm `listCodesByMoldIds`.
- `business/business-interface/.../service/mold/MoldService.java` + impl — **sửa**: thêm `productCodesByMoldIds`, `exportMolds`.
- `dto/.../mold/response/MoldListResponse.java` — **sửa**: thêm cột prototype + `of(page, productMap)`.
- `application/api/.../api/controller/mold/MoldController.java` — **sửa**: list wiring + endpoint `export`.
- `dto/.../mold/request/{MoldCreateRequest,MoldUpdateRequest}.java` + dxo — **sửa**: thêm `runnerType`; create default `status=active`.
- `business/business-implementation/.../service/impl/mold/MoldExcelExporter.java` — **tạo**: POI workbook builder (template-ready).
- `application/api/src/main/resources/endpoint.yml` — **sửa**: thêm `mold.export`.
- `pom.xml` (root) + `business/business-implementation/pom.xml` — **sửa**: POI dependency.

**Frontend (mold-profile-fe):**
- `src/entities/mold/model/moldStatus.ts` — **tạo**: `MoldStatus` + label/options + `moldStatusToBadgeCode`.
- `src/entities/mold/model/mold.ts` + `index.ts` — **sửa**: mở rộng `MoldListItem`.
- `src/features/mold-list/api/moldListApi.ts` + `moldList.mock.ts` — **sửa**: cột mới + `exportMolds`.
- `src/features/mold-list/ui/MoldListTable.vue` — **sửa**: `UTable` → `DataTable`, cột prototype.
- `src/features/mold-list/api/moldDetailApi.ts` — **tạo**: `fetchMoldDetail(id)` cho row-click edit.
- `src/pages/MoldListPage.vue` + `LocationPage.vue` — **tạo**: page thật.
- `src/app/router/index.ts` — **sửa**: trỏ `mold-list`/`dev-molds`/`location` sang page thật.
- `src/shared/validation/moldSchema.ts` — **sửa**: thêm `runnerType`/`status`.
- `src/features/mold-form/ui/MoldFormModal.vue` — **sửa**: thêm 2 field + restyle App components + nhúng lịch sử (Task 10).
- `src/entities/activity/model/activity.ts` + `index.ts` — **tạo** (Task 10): type `MoldActivity` + parse detail.
- `src/features/mold-history/{api,model,ui,index}` — **tạo** (Task 10): api + composable + `MoldHistoryTimeline`.
- `business/business-implementation/.../util/MoldDiff.java` — **sửa** (Task 4): track `runnerType`.

---

## Task 1: Enum `EMoldStatus`

**Files:**
- Create: `mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/enums/EMoldStatus.java`
- Test: `mold-profile-be/framework/src/test/java/vn/htmp/moldprofile/framework/enums/EMoldStatusTest.java`

**Interfaces:**
- Produces: `EMoldStatus{ACTIVE("active","Hoạt động"),MAINTENANCE("maintenance","Bảo dưỡng"),REPAIR("repair","Sửa chữa"),STOPPED("stopped","Dừng")}`; `getCode()`, `getLabel()`, `static boolean isValid(String)`, `static EMoldStatus fromCode(String)` (null nếu không khớp).

- [ ] **Step 1: Viết test thất bại**

Create `EMoldStatusTest.java`:
```java
package vn.htmp.moldprofile.framework.enums;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EMoldStatusTest {
    @Test
    void codeAndLabelMatch() {
        assertEquals("active", EMoldStatus.ACTIVE.getCode());
        assertEquals("Hoạt động", EMoldStatus.ACTIVE.getLabel());
        assertEquals("Sửa chữa", EMoldStatus.REPAIR.getLabel());
    }

    @Test
    void isValidChecksKnownCodes() {
        assertTrue(EMoldStatus.isValid("maintenance"));
        assertFalse(EMoldStatus.isValid("unknown"));
        assertFalse(EMoldStatus.isValid(null));
    }

    @Test
    void fromCodeReturnsEnumOrNull() {
        assertEquals(EMoldStatus.STOPPED, EMoldStatus.fromCode("stopped"));
        assertNull(EMoldStatus.fromCode("xxx"));
        assertNull(EMoldStatus.fromCode(null));
    }
}
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl framework -Dtest=EMoldStatusTest` (JAVA_HOME=JDK21)
Expected: FAIL — `EMoldStatus` chưa tồn tại (compile error).

- [ ] **Step 3: Tạo enum**

Create `EMoldStatus.java`:
```java
package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Trạng thái vận hành khuôn (molds.status). DB-code + nhãn hiển thị. Slice 1 ToolingHub. */
@Getter
public enum EMoldStatus {
    ACTIVE("active", "Hoạt động"),
    MAINTENANCE("maintenance", "Bảo dưỡng"),
    REPAIR("repair", "Sửa chữa"),
    STOPPED("stopped", "Dừng");

    private final String code;
    private final String label;

    EMoldStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static boolean isValid(String code) {
        for (EMoldStatus s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    /** Enum theo code; null nếu code null/không khớp. */
    public static EMoldStatus fromCode(String code) {
        for (EMoldStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        return null;
    }
}
```

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl framework -Dtest=EMoldStatusTest`
Expected: PASS (3/3).

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/framework/src/main/java/vn/htmp/moldprofile/framework/enums/EMoldStatus.java mold-profile-be/framework/src/test/java/vn/htmp/moldprofile/framework/enums/EMoldStatusTest.java
git commit -m "feat(be): them enum EMoldStatus (4 trang thai khuon) cho slice 1"
```

---

## Task 2: Cột `runner_type` — migration + entity + schema/seed test + detail response

**Files:**
- Create: `mold-profile-be/mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260706120000_expand_molds_runner_status.sql`
- Modify: `mold-profile-be/entity/src/main/java/vn/htmp/moldprofile/entity/generator/Mold.java`
- Modify: `mold-profile-be/application/api/src/test/resources/schema.sql`
- Modify: `mold-profile-be/application/api/src/test/resources/data.sql`
- Modify: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/mold/response/MoldResponse.java`
- Modify: `mold-profile-be/dto/src/main/java/vn/htmp/moldprofile/dto/mold/response/MoldOverviewResponse.java`
- Test: `mold-profile-be/application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/MoldControllerIntegrationTest.java` (thêm 1 method)

**Interfaces:**
- Produces: cột `molds.runner_type VARCHAR(20)`; `Mold.getRunnerType()/setRunnerType()` + `Mold.Column.runnerType`; `MoldResponse.MoldData.runnerType` + `MoldOverviewResponse.OverviewData.runnerType`. Route `/molds/export` (GET, `mold.view`) seed sẵn ở test.

- [ ] **Step 1: Viết test thất bại** (assert GET /molds/{id} trả `runnerType`)

Mở `MoldControllerIntegrationTest.java`. Tìm seed mold id 1 (`K_TEST-001`). Thêm method (đặt cạnh test detail hiện có; dùng đúng helper login/token của file — xem các test khác trong file để lấy `bearer(...)`):
```java
@Test
void detailReturnsRunnerType() throws Exception {
    mockMvc.perform(get("/molds/1").header("Authorization", bearerAdmin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.runnerType").value("Hot"));
}
```
> Lưu ý: dùng đúng tên helper token có sẵn trong file (vd `bearerAdmin()`/`token()`); nếu khác, thay cho khớp. Endpoint `/molds/1` = servletPath (MockMvc không có context-path).

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#detailReturnsRunnerType` (JAVA_HOME=JDK21)
Expected: FAIL — `runnerType` không có trong response (null/no-path) hoặc cột `runner_type` chưa có ở schema test.

- [ ] **Step 3a: Tạo migration (prod)**

Create `20260706120000_expand_molds_runner_status.sql`:
```sql
-- // expand_molds_runner_status
-- Slice 1 ToolingHub: cột runner_type (Hot/Cold — khác hot_runner là SỐ LƯỢNG) + route xuất Excel.
-- Trạng thái khuôn dùng cột status (VARCHAR đã có) chuẩn hoá qua enum EMoldStatus ở tầng app.

ALTER TABLE molds ADD COLUMN IF NOT EXISTS runner_type VARCHAR(20);

-- Backfill status mặc định 'active' cho khuôn chưa có trạng thái (khớp default khi tạo mới).
UPDATE molds SET status = 'active' WHERE status IS NULL OR status = '';

-- Route xuất Excel (servletPath, không /api/v1) → mold.view.
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/export', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.view'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp
                   WHERE rp.http_method = 'GET' AND rp.path_pattern = '/molds/export');

-- //@UNDO
DELETE FROM route_permissions WHERE http_method = 'GET' AND path_pattern = '/molds/export';
ALTER TABLE molds DROP COLUMN IF EXISTS runner_type;
```

- [ ] **Step 3b: Thêm cột vào schema test (H2)**

Mở `application/api/src/test/resources/schema.sql`, tìm `CREATE TABLE ... molds (` và thêm dòng cột `runner_type VARCHAR(20),` (đặt cạnh `status`/`condition` cho dễ đọc; vị trí cột không quan trọng với H2). Nếu file test dùng `bootstrap`/nguồn schema khác, thêm vào đúng nơi định nghĩa bảng `molds`.

- [ ] **Step 3c: Thêm field vào entity `Mold`** (ngoại lệ hand-edit — mirror generator)

Mở `Mold.java`. Trong khối field (cạnh `private String status;`) thêm:
```java
    private String runnerType;
```
Trong `enum Column`, thêm entry `runnerType` mirror các entry khác (dùng đúng cấu trúc constructor `Column(column, javaProperty, jdbcType, ...)` như các cột `String` khác trong file — copy y hệt dòng của `status` và đổi tên cột `"runner_type"` / property `"runnerType"`):
```java
        runnerType("runner_type", "runnerType", "VARCHAR", false),
```
> Đối chiếu chữ ký constructor thực tế của `enum Column` trong file (số tham số có thể khác) và mirror đúng dòng `status`.

- [ ] **Step 3d: Seed test data**

Mở `data.sql`. Sửa INSERT `molds` để mold 1 có `runner_type='Hot'` + các cột prototype, mold 2 develop. Thay block INSERT molds hiện tại (2 hàng) bằng:
```sql
INSERT INTO molds (mold_id, code, name, customer, model, stage, status, runner_type,
                   core_material, cavity, locating_ring, size, mold_pos, total_shots,
                   shots_after_maint, maint_shot_threshold, max_maint_days, created_by, updated_by)
VALUES (1, 'K_TEST-001', 'Khuôn test 1', 'Denso',   'V353', 'production', 'active', 'Hot',
        'SKD61', 4, 6, '400×500', 'Kho A – Kệ 3 – Tầng 2', 50000, 50000, 100000, 240, 'system', 'system'),
       (2, 'K_TEST-002', 'Khuôn test 2', 'Stanley', 'A12',  'develop',    'active', 'Cold',
        'NAK80', 2, 4, '300×350', 'Máy IM-015',            0,     0,     100000, 240, 'system', 'system');
```
Thêm route seed `/molds/export` (cạnh block route molds hiện có):
```sql
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/molds/export', 4, 'system', 'system');
```
> `4` = permission_id của `mold.view` (đã dùng cho `/molds` trong file).

- [ ] **Step 3e: Thêm `runnerType` vào 2 response**

`MoldResponse.java` — trong `MoldData`, thêm `runnerType` vào danh sách field String (cạnh `status`):
```java
        private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
                sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
                specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, stage, maintNote, note;
```
`MoldOverviewResponse.java` — thêm `runnerType` tương tự vào `OverviewData` (cạnh `status`). (Cả hai dùng `BeanUtils.copyProperties(mold, d)` nên field tự map từ `Mold.runnerType`.)

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#detailReturnsRunnerType`
Expected: PASS. Rồi chạy full file để chắc không vỡ seed cũ: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest`
Expected: tất cả PASS.

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/mybatis-schema-migration mold-profile-be/entity mold-profile-be/application/api/src/test mold-profile-be/dto
git commit -m "feat(be): them cot runner_type + seed route export + response tra runnerType (slice 1)"
```

---

## Task 3: List API trả cột prototype + `productCodes` gộp (không N+1)

**Files:**
- Create: `mold-profile-be/entity/src/main/java/vn/htmp/moldprofile/entity/projection/MoldProductCode.java`
- Create: `mold-profile-be/persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldProductMapper.java` + `.xml`
- Modify: `mold-profile-be/business/business-interface/.../service/mold/MoldProductService.java`
- Modify: `mold-profile-be/business/business-implementation/.../service/impl/mold/MoldProductServiceImpl.java`
- Modify: `mold-profile-be/business/business-interface/.../service/mold/MoldService.java`
- Modify: `mold-profile-be/business/business-implementation/.../service/impl/mold/MoldServiceImpl.java`
- Modify: `mold-profile-be/dto/.../mold/response/MoldListResponse.java`
- Modify: `mold-profile-be/application/api/.../api/controller/mold/MoldController.java`
- Test: `MoldControllerIntegrationTest.java` (thêm method)

**Interfaces:**
- Consumes: `Mold.getRunnerType()` (Task 2).
- Produces: `MoldProductCode{Long moldId; String code}` (projection); `CustomMoldProductMapper.findCodesByMoldIds(Collection<Long>): List<MoldProductCode>`; `MoldProductService.listCodesByMoldIds(Collection<Long>): Map<Long,List<String>>`; `MoldService.productCodesByMoldIds(Collection<Long>): Map<Long,List<String>>`; `MoldListResponse.of(Page<Mold>, Map<Long,List<String>>)`; `MoldListData` mới có `productCodes, coreMaterial, cavity, runnerType, locatingRing, size, status, moldPos`.

- [ ] **Step 1: Viết test thất bại**

Thêm vào `MoldControllerIntegrationTest.java`:
```java
@Test
void listReturnsPrototypeColumnsAndGroupedProductCodes() throws Exception {
    mockMvc.perform(get("/molds").param("stage", "production").header("Authorization", bearerAdmin()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].code").value("K_TEST-001"))
            .andExpect(jsonPath("$.data[0].coreMaterial").value("SKD61"))
            .andExpect(jsonPath("$.data[0].cavity").value(4))
            .andExpect(jsonPath("$.data[0].runnerType").value("Hot"))
            .andExpect(jsonPath("$.data[0].locatingRing").value(6))
            .andExpect(jsonPath("$.data[0].size").value("400×500"))
            .andExpect(jsonPath("$.data[0].status").value("active"))
            .andExpect(jsonPath("$.data[0].productCodes").isArray())
            .andExpect(jsonPath("$.data[0].productCodes[0]").value("SP-001"))
            .andExpect(jsonPath("$.data[0].productCodes[1]").value("SP-002"));
}
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#listReturnsPrototypeColumnsAndGroupedProductCodes`
Expected: FAIL — các field `coreMaterial/runnerType/productCodes...` chưa có.

- [ ] **Step 3a: Projection**

Create `entity/projection/MoldProductCode.java`:
```java
package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection {moldId, code} cho batch lấy mã SP theo nhiều khuôn (tránh N+1). */
@Data
public class MoldProductCode {
    private Long moldId;
    private String code;
}
```

- [ ] **Step 3b: Custom mapper**

Create `persistence/.../dao/custom/CustomMoldProductMapper.java`:
```java
package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.MoldProductCode;

import java.util.Collection;
import java.util.List;

/** Batch mã SP active theo tập moldId (không biểu diễn được bằng generated Criteria — cần IN + projection). */
public interface CustomMoldProductMapper {
    List<MoldProductCode> findCodesByMoldIds(@Param("moldIds") Collection<Long> moldIds);
}
```
Create `CustomMoldProductMapper.xml` (cùng package):
```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="vn.htmp.moldprofile.persistence.dao.custom.CustomMoldProductMapper">

    <resultMap id="CodeResult" type="vn.htmp.moldprofile.entity.projection.MoldProductCode">
        <result column="mold_id" property="moldId" jdbcType="BIGINT"/>
        <result column="code" property="code" jdbcType="VARCHAR"/>
    </resultMap>

    <select id="findCodesByMoldIds" resultMap="CodeResult">
        SELECT mold_id, code
        FROM mold_products
        WHERE del_flag = 0
          AND mold_id IN
          <foreach item="id" collection="moldIds" open="(" separator="," close=")">
              #{id}
          </foreach>
        ORDER BY mold_id, code
    </select>
</mapper>
```

- [ ] **Step 3c: MoldProductService batch**

`MoldProductService.java` — thêm method:
```java
    /**
     * Batch: mã SP active gộp theo moldId (Map moldId -> [codes] sắp theo code).
     * moldIds rỗng → trả map rỗng (KHÔNG chạy IN () lỗi cú pháp).
     */
    java.util.Map<Long, java.util.List<String>> listCodesByMoldIds(java.util.Collection<Long> moldIds);
```
`MoldProductServiceImpl.java` — inject `CustomMoldProductMapper customMoldProductMapper;` (thêm vào constructor deps) + impl:
```java
    @Override
    public Map<Long, List<String>> listCodesByMoldIds(Collection<Long> moldIds) {
        if (moldIds == null || moldIds.isEmpty()) {
            return Map.of();
        }
        return customMoldProductMapper.findCodesByMoldIds(moldIds).stream()
                .collect(Collectors.groupingBy(
                        MoldProductCode::getMoldId,
                        Collectors.mapping(MoldProductCode::getCode, Collectors.toList())));
    }
```
Thêm import: `java.util.Collection, java.util.Map, vn.htmp.moldprofile.entity.projection.MoldProductCode, vn.htmp.moldprofile.persistence.dao.custom.CustomMoldProductMapper` (List/Collectors đã có).

- [ ] **Step 3d: MoldService delegate**

`MoldService.java` — thêm:
```java
    /** Batch mã SP theo tập moldId (Map moldId -> codes) — dùng dựng cột "Mã sản phẩm" ở danh sách. */
    java.util.Map<Long, java.util.List<String>> productCodesByMoldIds(java.util.Collection<Long> moldIds);
```
`MoldServiceImpl.java` — impl (delegate; `moldProductService` đã được inject):
```java
    @Override
    public Map<Long, List<String>> productCodesByMoldIds(Collection<Long> moldIds) {
        return moldProductService.listCodesByMoldIds(moldIds);
    }
```
Thêm import `java.util.Collection, java.util.Map` (List đã có).

- [ ] **Step 3e: Mở rộng `MoldListResponse`**

Thay `MoldListData` + `of(...)` trong `MoldListResponse.java`:
```java
    public static MoldListResponse of(Page<Mold> page, java.util.Map<Long, java.util.List<String>> productCodesByMold) {
        MoldListResponse r = new MoldListResponse();
        r.setData(page.getResult().stream()
                .map(m -> MoldListData.of(m, productCodesByMold.getOrDefault(m.getMoldId(), java.util.List.of())))
                .collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }

    /** Cột danh sách (prototype ToolingHub) + field thô cho gauge bảo trì (FE tự tính %). */
    @Data
    public static class MoldListData {
        private Long moldId;
        private String code, name, customer, model, stage, condition, status;
        private String coreMaterial, size, runnerType, moldPos;
        private Integer cavity, locatingRing;
        private java.util.List<String> productCodes;
        private Long totalShots, shotsAfterMaint, maintShotThreshold;
        private Date lastMaintDate;
        private Integer maxMaintDays;

        public static MoldListData of(Mold m, java.util.List<String> productCodes) {
            MoldListData d = new MoldListData();
            d.setMoldId(m.getMoldId());
            d.setCode(m.getCode());
            d.setName(m.getName());
            d.setCustomer(m.getCustomer());
            d.setModel(m.getModel());
            d.setStage(m.getStage());
            d.setCondition(m.getCondition());
            d.setStatus(m.getStatus());
            d.setCoreMaterial(m.getCoreMaterial());
            d.setSize(m.getSize());
            d.setRunnerType(m.getRunnerType());
            d.setMoldPos(m.getMoldPos());
            d.setCavity(m.getCavity());
            d.setLocatingRing(m.getLocatingRing());
            d.setProductCodes(productCodes);
            d.setTotalShots(m.getTotalShots());
            d.setShotsAfterMaint(m.getShotsAfterMaint());
            d.setMaintShotThreshold(m.getMaintShotThreshold());
            d.setLastMaintDate(m.getLastMaintDate());
            d.setMaxMaintDays(m.getMaxMaintDays());
            return d;
        }
    }
```
Xoá `of(Page<Mold>)` cũ (1 tham số) — không còn dùng.

- [ ] **Step 3f: Controller list wiring**

Trong `MoldController.list`:
```java
        Page<Mold> page = (Page<Mold>) bindingResultWithValidate(bindingResult, request, moldService::listMolds);
        java.util.List<Long> ids = page.getResult().stream().map(Mold::getMoldId).collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(MoldListResponse.of(page, moldService.productCodesByMoldIds(ids)));
```

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest`
Expected: tất cả PASS (gồm method mới + cũ). Đảm bảo build persistence/business không lỗi mapper: `mvn -q -pl persistence,business/business-implementation -am test-compile` nếu cần.

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/entity mold-profile-be/persistence mold-profile-be/business mold-profile-be/dto mold-profile-be/application/api
git commit -m "feat(be): list khuon tra cot prototype + productCodes gop (batch, khong N+1)"
```

---

## Task 4: Create/Update nhận `runnerType` + default `status=active`

**Files:**
- Modify: `dto/.../mold/request/MoldCreateRequest.java`, `MoldUpdateRequest.java`
- Modify: `dto/.../mold/dxo/MoldCreateDxo.java`, `MoldUpdateDxo.java`
- Modify: `business/business-implementation/.../util/MoldDiff.java` (track `runnerType`)
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `Mold.getRunnerType()` (Task 2), `EMoldStatus` (Task 1).
- Produces: create/update chấp nhận `runnerType`, `status`; create rỗng `status` → `"active"`; đổi `runnerType`/`status` ghi vào `activity_log` (đọc lại ở Task 10). `status` đã sẵn trong `MoldDiff.TRACKED` — chỉ thêm `runnerType`.

- [ ] **Step 1: Viết test thất bại**

Thêm 2 test (dùng đúng helper POST + token của file; body JSON tối thiểu hợp lệ: code/name/customer + maintShotThreshold + maxMaintDays):
```java
@Test
void createAcceptsRunnerTypeAndDefaultsStatusActive() throws Exception {
    String body = "{\"code\":\"K_NEW-RUN\",\"name\":\"Khuôn runner\",\"customer\":\"Denso\","
            + "\"runnerType\":\"Cold\",\"maintShotThreshold\":100000,\"maxMaintDays\":240}";
    String location = mockMvc.perform(post("/molds").header("Authorization", bearerAdmin())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.runnerType").value("Cold"))
            .andExpect(jsonPath("$.data.status").value("active"))
            .andExpect(jsonPath("$.data.stage").value("develop"))
            .andReturn().getResponse().getContentAsString();
}
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#createAcceptsRunnerTypeAndDefaultsStatusActive`
Expected: FAIL — `runnerType` không được lưu (null) / `status` null (không default).

- [ ] **Step 3a: Request/DXO thêm `runnerType`**

`MoldCreateRequest.java` + `MoldUpdateRequest.java`: thêm field (cạnh `status`):
```java
    private String runnerType;
```
`MoldCreateDxo.java` + `MoldUpdateDxo.java`: thêm `runnerType` vào khai báo String group (cạnh `status`):
```java
    private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
            sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
            specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, maintNote, note;
```
(BeanUtils.copyProperties tự map Request→Dxo→Entity theo tên.)

- [ ] **Step 3b: Default status active khi tạo**

`MoldCreateDxo.toEntity()` — sau `BeanUtils.copyProperties(this, m);` thêm:
```java
        // Khuôn mới mặc định trạng thái "Hoạt động" nếu không nhập (spec §3.2/§4.3).
        if (m.getStatus() == null || m.getStatus().isBlank()) {
            m.setStatus(vn.htmp.moldprofile.framework.enums.EMoldStatus.ACTIVE.getCode());
        }
```

- [ ] **Step 3c: Track `runnerType` trong nhật ký thay đổi**

Mở `mold-profile-be/business/business-implementation/src/main/java/vn/htmp/moldprofile/business/util/MoldDiff.java`. Trong khối `static { ... }` (cạnh `TRACKED.put("status", Mold::getStatus);`) thêm:
```java
        TRACKED.put("runnerType", Mold::getRunnerType);
```
> `status` ĐÃ được track sẵn (không cần thêm). `runnerType` giờ có trên entity (Task 2) nên `Mold::getRunnerType` compile được. Nhờ vậy CUD khuôn ghi `activity_log` gồm cả runner/trạng thái — xem lại được ở Task 10.

- [ ] **Step 3d: Test — update runnerType hiện trong nhật ký**

Thêm test (update khuôn 1 đổi `runnerType`, rồi GET activities thấy bản UPDATE có `detail` chứa `runnerType`):
```java
@Test
void updateRunnerTypeIsLoggedInActivities() throws Exception {
    String body = "{\"code\":\"K_TEST-001\",\"name\":\"Khuôn test 1\",\"customer\":\"Denso\","
            + "\"runnerType\":\"Cold\",\"maintShotThreshold\":100000,\"maxMaintDays\":240}";
    mockMvc.perform(put("/molds/1").header("Authorization", bearerAdmin())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
    mockMvc.perform(get("/molds/1/activities").header("Authorization", bearerAdmin()))
            .andExpect(status().isOk())
            // bản ghi cuối (mới nhất) là UPDATE, detail JSON chứa "runnerType"
            .andExpect(jsonPath("$.data[-1:].action").value(org.hamcrest.Matchers.hasItem("UPDATE")))
            .andExpect(jsonPath("$.data[-1:].detail").value(
                    org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("runnerType"))));
}
```
> Seed mold 1 có `runner_type='Hot'` (Task 2) → đổi sang `Cold` sinh diff. Nếu cú pháp jsonPath `[-1:]` không hợp, dùng cách khác lấy phần tử cuối (list order cũ→mới) cho khớp helper của file.

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest`
Expected: tất cả PASS. Chạy thêm `mvn test -pl application/api -Dtest=MoldActivityHistoryIntegrationTest` — vẫn PASS (không vỡ log cũ).

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/dto mold-profile-be/business
git commit -m "feat(be): create/update nhan runnerType + default status=active + track runnerType vao activity_log"
```

---

## Task 5: Endpoint xuất Excel (Apache POI)

**Files:**
- Modify: `mold-profile-be/pom.xml` (root — poi property + dependencyManagement)
- Modify: `mold-profile-be/business/business-implementation/pom.xml` (dependency poi-ooxml)
- Create: `business/business-implementation/.../service/impl/mold/MoldExcelExporter.java`
- Modify: `business/business-interface/.../service/mold/MoldService.java` + `MoldServiceImpl.java`
- Modify: `application/api/src/main/resources/endpoint.yml`
- Modify: `application/api/.../api/controller/mold/MoldController.java`
- Test: `MoldControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `CustomMoldMapper.findList`, `MoldProductService.listCodesByMoldIds`, `EMoldStatus`.
- Produces: `MoldExcelExporter.buildWorkbook(List<Mold>, Map<Long,List<String>>): byte[]`; `MoldService.exportMolds(MoldListDxo): byte[]`; endpoint `GET /molds/export`.

- [ ] **Step 1: Viết test thất bại**

Thêm test (xác nhận trả xlsx không rỗng + đúng content-type + có magic bytes `PK`):
```java
@Test
void exportReturnsXlsxBytes() throws Exception {
    byte[] body = mockMvc.perform(get("/molds/export").param("stage", "production")
                    .header("Authorization", bearerAdmin()))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .andExpect(header().string("Content-Disposition",
                    org.hamcrest.Matchers.containsString("attachment")))
            .andReturn().getResponse().getContentAsByteArray();
    assertTrue(body.length > 0);
    // xlsx là zip → 2 byte đầu 'P','K'
    assertEquals('P', body[0]);
    assertEquals('K', body[1]);
}

@Test
void exportDeniedWithoutPermission() throws Exception {
    mockMvc.perform(get("/molds/export").header("Authorization", bearerNoPerm()))
            .andExpect(status().isForbidden());
}
```
> `bearerNoPerm()` = token user thiếu `mold.view` (dùng helper sẵn có trong file nếu tên khác).

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest#exportReturnsXlsxBytes`
Expected: FAIL — 404/no-handler (endpoint chưa có) hoặc compile fail (POI chưa có).

- [ ] **Step 3a: POI dependency**

Root `pom.xml` — trong `<properties>` (cạnh `opencsv`) thêm:
```xml
        <poi.version>5.3.0</poi.version>
```
Root `pom.xml` — trong `<dependencyManagement><dependencies>` thêm:
```xml
            <dependency>
                <groupId>org.apache.poi</groupId>
                <artifactId>poi-ooxml</artifactId>
                <version>${poi.version}</version>
            </dependency>
```
`business/business-implementation/pom.xml` — trong `<dependencies>` thêm:
```xml
    <dependency>
        <groupId>org.apache.poi</groupId>
        <artifactId>poi-ooxml</artifactId>
    </dependency>
```

- [ ] **Step 3b: `MoldExcelExporter`**

Create `business/business-implementation/.../service/impl/mold/MoldExcelExporter.java`:
```java
package vn.htmp.moldprofile.business.service.impl.mold;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/**
 * Sinh workbook Excel danh sách khuôn (cột theo prototype ToolingHub).
 * Hiện sinh sheet phẳng (header đậm). TODO(slice-1+): khi có file mẫu, thay bằng
 * new XSSFWorkbook(getClass().getResourceAsStream("/excel/molds-template.xlsx")) rồi đổ data từ dòng N.
 */
@Component
public class MoldExcelExporter {

    private static final String[] HEADERS = {
            "No", "Mã khuôn", "Mã sản phẩm", "Vật liệu", "Số cavity",
            "Runner", "Vòng ring", "Kích thước", "Tình trạng"
    };

    public byte[] buildWorkbook(List<Mold> molds, Map<Long, List<String>> productCodesByMold) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Danh sách khuôn");

            CellStyle headerStyle = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            Row header = sheet.createRow(0);
            for (int c = 0; c < HEADERS.length; c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(HEADERS[c]);
                cell.setCellStyle(headerStyle);
            }

            int r = 1;
            for (Mold m : molds) {
                Row row = sheet.createRow(r);
                List<String> codes = productCodesByMold.getOrDefault(m.getMoldId(), List.of());
                row.createCell(0).setCellValue(r);                       // No
                row.createCell(1).setCellValue(nz(m.getCode()));
                row.createCell(2).setCellValue(String.join(", ", codes));
                row.createCell(3).setCellValue(nz(m.getCoreMaterial()));
                if (m.getCavity() != null) row.createCell(4).setCellValue(m.getCavity());
                row.createCell(5).setCellValue(nz(m.getRunnerType()));
                if (m.getLocatingRing() != null) row.createCell(6).setCellValue(m.getLocatingRing());
                row.createCell(7).setCellValue(nz(m.getSize()));
                row.createCell(8).setCellValue(statusLabel(m.getStatus()));
                r++;
            }
            for (int c = 0; c < HEADERS.length; c++) sheet.autoSizeColumn(c);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Không tạo được file Excel danh sách khuôn", e);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String statusLabel(String code) {
        EMoldStatus s = EMoldStatus.fromCode(code);
        return s != null ? s.getLabel() : nz(code);
    }
}
```

- [ ] **Step 3c: Service `exportMolds`**

`MoldService.java` — thêm:
```java
    /** Xuất Excel danh sách khuôn khớp filter (KHÔNG phân trang) → byte[] .xlsx. */
    byte[] exportMolds(vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo dxo);
```
`MoldServiceImpl.java` — inject `MoldExcelExporter moldExcelExporter;` (thêm vào constructor deps) + impl:
```java
    @Override
    public byte[] exportMolds(MoldListDxo dxo) {
        List<Mold> molds = customMoldMapper.findList(dxo.getKeyword(), dxo.getStage());
        List<Long> ids = molds.stream().map(Mold::getMoldId).collect(java.util.stream.Collectors.toList());
        Map<Long, List<String>> products = moldProductService.listCodesByMoldIds(ids);
        log.info("MoldExport count={} stage={} keyword={}", molds.size(), dxo.getStage(), dxo.getKeyword());
        return moldExcelExporter.buildWorkbook(molds, products);
    }
```
(Import `MoldExcelExporter` cùng package nên không cần import; `Map`/`List` đã có từ Task 3.)

- [ ] **Step 3d: endpoint.yml + controller**

`endpoint.yml` — dưới `mold:` thêm (cạnh `activities`):
```yaml
    export:     /molds/export
```
`MoldController.java` — thêm import `org.springframework.http.ContentDisposition, org.springframework.http.HttpHeaders, org.springframework.http.MediaType, vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo` + handler:
```java
    @Operation(summary = "Xuất Excel danh sách khuôn (theo filter hiện tại)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.export}")
    public ResponseEntity<byte[]> export(MoldListRequest request) throws Exception {
        MoldListDxo dxo = request.toDxo();
        byte[] body = moldService.exportMolds(dxo);
        ContentDisposition cd = ContentDisposition.attachment()
                .filename("danh-sach-khuon.xlsx", java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
```
> `MoldListRequest.toDxo()` ném checked exceptions → khai `throws Exception` (khớp các handler khác trong file) hoặc xử lý gọn. `request` không cần `@Valid`/`BindingResult` vì chỉ dùng filter tùy chọn cho export.

- [ ] **Step 4: Chạy test để xác nhận pass**

Run: `mvn test -pl application/api -Dtest=MoldControllerIntegrationTest`
Expected: tất cả PASS (gồm `exportReturnsXlsxBytes`, `exportDeniedWithoutPermission`).

- [ ] **Step 5: Commit**

```bash
git add mold-profile-be/pom.xml mold-profile-be/business mold-profile-be/application/api
git commit -m "feat(be): endpoint xuat Excel danh sach khuon bang Apache POI (template-ready)"
```

---

## Task 6: FE entities/mold — MoldStatus + mở rộng MoldListItem

**Files:**
- Create: `mold-profile-fe/src/entities/mold/model/moldStatus.ts`
- Modify: `mold-profile-fe/src/entities/mold/model/mold.ts`
- Modify: `mold-profile-fe/src/entities/mold/index.ts`
- Test: `mold-profile-fe/src/entities/mold/model/moldStatus.spec.ts`

**Interfaces:**
- Produces: `type MoldStatus`, `MOLD_STATUS_LABEL`, `MOLD_STATUS_OPTIONS`, `moldStatusToBadgeCode(status: string|null): 'ok'|'warn'|'danger'|'neutral'`; `MoldListItem` mở rộng `productCodes/coreMaterial/cavity/runnerType/locatingRing/size/status/moldPos`.

- [ ] **Step 1: Viết test thất bại**

Create `moldStatus.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { moldStatusToBadgeCode, MOLD_STATUS_LABEL, MOLD_STATUS_OPTIONS } from './moldStatus'

describe('moldStatusToBadgeCode', () => {
  it('maps 4 mã trạng thái sang badge code', () => {
    expect(moldStatusToBadgeCode('active')).toBe('ok')
    expect(moldStatusToBadgeCode('maintenance')).toBe('warn')
    expect(moldStatusToBadgeCode('repair')).toBe('danger')
    expect(moldStatusToBadgeCode('stopped')).toBe('neutral')
  })
  it('fallback neutral cho giá trị lạ/null', () => {
    expect(moldStatusToBadgeCode('xxx')).toBe('neutral')
    expect(moldStatusToBadgeCode(null)).toBe('neutral')
  })
  it('label + options khớp', () => {
    expect(MOLD_STATUS_LABEL.active).toBe('Hoạt động')
    expect(MOLD_STATUS_OPTIONS).toHaveLength(4)
    expect(MOLD_STATUS_OPTIONS[0]).toEqual({ value: 'active', label: 'Hoạt động' })
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run (cwd `mold-profile-fe`): `npm test -- --run src/entities/mold/model/moldStatus.spec.ts`
Expected: FAIL — module `moldStatus` chưa tồn tại.

- [ ] **Step 3a: Tạo `moldStatus.ts`**

```ts
/** Trạng thái vận hành khuôn — khớp DB-code BE (EMoldStatus). */
export type MoldStatus = 'active' | 'maintenance' | 'repair' | 'stopped'

export const MOLD_STATUS_LABEL: Record<MoldStatus, string> = {
  active: 'Hoạt động',
  maintenance: 'Bảo dưỡng',
  repair: 'Sửa chữa',
  stopped: 'Dừng',
}

/** Options cho AppSelect trạng thái (form Thêm/Sửa). */
export const MOLD_STATUS_OPTIONS: { value: MoldStatus; label: string }[] = (
  Object.keys(MOLD_STATUS_LABEL) as MoldStatus[]
).map((value) => ({ value, label: MOLD_STATUS_LABEL[value] }))

type BadgeCode = 'ok' | 'warn' | 'danger' | 'neutral'

/** Map trạng thái → key badge design-system (khớp prototype). Giá trị lạ/null → neutral. */
export function moldStatusToBadgeCode(status: string | null | undefined): BadgeCode {
  switch (status) {
    case 'active':
      return 'ok'
    case 'maintenance':
      return 'warn'
    case 'repair':
      return 'danger'
    case 'stopped':
      return 'neutral'
    default:
      return 'neutral'
  }
}
```

- [ ] **Step 3b: Mở rộng `MoldListItem` + `MoldDetail`**

`mold.ts` — thêm vào interface `MoldListItem` (sau `model`):
```ts
  status: string | null
  productCodes: string[]
  coreMaterial: string | null
  cavity: number | null
  runnerType: string | null
  locatingRing: number | null
  size: string | null
  moldPos: string | null
```
`mold.ts` — thêm vào interface `MoldDetail` (cạnh `status?`):
```ts
  runnerType?: string | null
```
(Task 9 `mapMoldToForm` đọc `m.runnerType` từ `MoldDetail`.)

- [ ] **Step 3c: Export từ barrel**

`index.ts` — thêm:
```ts
export type { MoldStatus } from './model/moldStatus'
export { MOLD_STATUS_LABEL, MOLD_STATUS_OPTIONS, moldStatusToBadgeCode } from './model/moldStatus'
```

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/entities/mold/model/moldStatus.spec.ts` → PASS.
Run: `npm run typecheck` → **fail dự kiến** ở `moldList.mock.ts` (thiếu field mới) — sẽ vá ở Task 7. Nếu muốn giữ typecheck xanh ở task này, tạm thêm field mới vào `MOLD_FIXTURE` (Task 7 sẽ hoàn thiện). Để đơn giản, task này chỉ chạy unit test; typecheck toàn cục xanh sau Task 7.

- [ ] **Step 5: Commit**

```bash
git add src/entities/mold
git commit -m "feat(fe): MoldStatus + map badge + mo rong MoldListItem (slice 1)"
```

---

## Task 7: FE mold-list — refactor DataTable + cột prototype + export API

**Files:**
- Modify: `mold-profile-fe/src/features/mold-list/api/moldListApi.ts`
- Modify: `mold-profile-fe/src/features/mold-list/api/moldList.mock.ts`
- Modify: `mold-profile-fe/src/features/mold-list/ui/MoldListTable.vue`
- Create: `mold-profile-fe/src/features/mold-list/api/moldDetailApi.ts`
- Modify: `mold-profile-fe/src/features/mold-list/index.ts`
- Test: `mold-profile-fe/src/features/mold-list/ui/MoldListTable.spec.ts`

**Interfaces:**
- Consumes: `MoldListItem`, `moldStatusToBadgeCode`, `StatusBadge`, `DataTable` (`columns: {key,label,align?,mono?}[]`, `rows`, slot `cell-<key>` với `{row,value}`).
- Produces: `MoldListTable` props `{ rows: MoldListItem[]; loading: boolean; startIndex: number; variant: 'list'|'location'; page?: number; pageSize?: number; total?: number }` + emit `row-click: [MoldListItem]`, `update:page: [number]`; `exportMolds(params)`; `fetchMoldDetail(id): Promise<MoldDetail>`.

- [ ] **Step 1: Viết test thất bại**

Create `MoldListTable.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MoldListTable from './MoldListTable.vue'
import type { MoldListItem } from '@/entities/mold'

const row: MoldListItem = {
  moldId: 1, code: 'KH-MP-001', name: 'Khuôn 1', customer: 'Denso', model: 'V1',
  stage: 'production', condition: null, status: 'active',
  productCodes: ['BBB0', 'CCC1'], coreMaterial: 'SKD61', cavity: 4, runnerType: 'Hot',
  locatingRing: 6, size: '400×500', moldPos: 'Kho A', totalShots: 0, shotsAfterMaint: 0,
  maintShotThreshold: 100000, lastMaintDate: null, maxMaintDays: 240,
}

describe('MoldListTable (variant list)', () => {
  it('hiển thị cột prototype + mã SP gộp + badge trạng thái', () => {
    const w = mount(MoldListTable, { props: { rows: [row], loading: false, startIndex: 0, variant: 'list' } })
    const text = w.text()
    expect(text).toContain('KH-MP-001')
    expect(text).toContain('BBB0, CCC1')
    expect(text).toContain('SKD61')
    expect(text).toContain('Hoạt động')
  })
  it('emit row-click khi bấm hàng', async () => {
    const w = mount(MoldListTable, { props: { rows: [row], loading: false, startIndex: 0, variant: 'list' } })
    await w.find('tbody tr').trigger('click')
    expect(w.emitted('row-click')?.[0]?.[0]).toMatchObject({ moldId: 1 })
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/features/mold-list/ui/MoldListTable.spec.ts`
Expected: FAIL — MoldListTable còn dùng UTable/cột cũ, chưa có props mới.

- [ ] **Step 3a: Refactor `MoldListTable.vue`** (thay toàn bộ file)

```vue
<script setup lang="ts">
import type { MoldListItem } from '@/entities/mold'
import { MOLD_STATUS_LABEL, moldStatusToBadgeCode, type MoldStatus } from '@/entities/mold'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'

const props = defineProps<{
  rows: MoldListItem[]
  loading: boolean
  /** Số thứ tự bắt đầu (cho cột No) = (pageNum-1)*pageSize. */
  startIndex: number
  /** 'list' = Danh sách (9 cột) · 'location' = Vị trí (5 cột). */
  variant: 'list' | 'location'
  /** Phân trang tùy chọn — forward xuống DataTable (chỉ hiện khi đủ cả 3). */
  page?: number
  pageSize?: number
  total?: number
}>()

const emit = defineEmits<{ 'row-click': [MoldListItem]; 'update:page': [number] }>()

const LIST_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'coreMaterial', label: 'Vật liệu' },
  { key: 'cavity', label: 'Số cavity', align: 'center' },
  { key: 'runnerType', label: 'Runner', align: 'center' },
  { key: 'locatingRing', label: 'Vòng ring', align: 'center' },
  { key: 'size', label: 'Kích thước' },
  { key: 'status', label: 'Tình trạng', align: 'center' },
]

const LOCATION_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'moldPos', label: 'Vị trí hiện tại' },
  { key: 'status', label: 'Trạng thái', align: 'center' },
]

const columns = (): DataTableColumn[] => (props.variant === 'location' ? LOCATION_COLUMNS : LIST_COLUMNS)

function statusLabel(status: string | null): string {
  return status ? (MOLD_STATUS_LABEL[status as MoldStatus] ?? status) : '—'
}
function joinCodes(codes: string[] | null): string {
  return codes && codes.length ? codes.join(', ') : '—'
}
</script>

<template>
  <DataTable
    :columns="columns()"
    :rows="rows"
    :loading="loading"
    :page="page"
    :page-size="pageSize"
    :total="total"
    @update:page="(p: number) => emit('update:page', p)"
  >
    <template #cell-no="{ row }">
      {{ startIndex + rows.indexOf(row as MoldListItem) + 1 }}
    </template>
    <template #cell-code="{ row }">
      <button
        type="button"
        class="font-semibold text-[#6b6fbf] hover:underline"
        @click="emit('row-click', row as MoldListItem)"
      >
        {{ (row as MoldListItem).code }}
      </button>
    </template>
    <template #cell-productCodes="{ row }">
      {{ joinCodes((row as MoldListItem).productCodes) }}
    </template>
    <template #cell-coreMaterial="{ row }">{{ (row as MoldListItem).coreMaterial ?? '—' }}</template>
    <template #cell-cavity="{ row }">{{ (row as MoldListItem).cavity ?? '—' }}</template>
    <template #cell-runnerType="{ row }">{{ (row as MoldListItem).runnerType ?? '—' }}</template>
    <template #cell-locatingRing="{ row }">{{ (row as MoldListItem).locatingRing ?? '—' }}</template>
    <template #cell-size="{ row }">{{ (row as MoldListItem).size ?? '—' }}</template>
    <template #cell-moldPos="{ row }">{{ (row as MoldListItem).moldPos ?? '—' }}</template>
    <template #cell-status="{ row }">
      <StatusBadge
        kind="status"
        :code="moldStatusToBadgeCode((row as MoldListItem).status)"
        :label="statusLabel((row as MoldListItem).status)"
      />
    </template>
  </DataTable>
</template>
```
> Ghi chú: click nằm ở nút "Mã khuôn" (giữ ngữ nghĩa điều hướng của prototype: mã khuôn màu brand); test bấm `tbody tr` vẫn bắt được vì event bubble lên. Nếu test yêu cầu bấm cả hàng, giữ nút bên trong `td` là đủ (bubble).

- [ ] **Step 3b: `exportMolds` + cập nhật mock**

`moldListApi.ts` — thêm:
```ts
/** Tải Excel danh sách khuôn (server-side POI) theo filter hiện tại. */
export async function exportMolds(params: { keyword?: string; stage?: string }): Promise<Blob> {
  const { data } = await httpClient.get('/molds/export', { params, responseType: 'blob' })
  return data as Blob
}
```
`moldList.mock.ts` — bổ sung field mới vào `MOLD_FIXTURE` map (giữ deterministic):
```ts
    status: (['active', 'maintenance', 'repair', 'stopped'] as const)[i % 4],
    productCodes: [`SP-${String(n).padStart(3, '0')}`],
    coreMaterial: ['SKD61', 'NAK80', 'S136', 'STAVAX'][i % 4],
    cavity: (i % 8) + 1,
    runnerType: i % 2 === 0 ? 'Hot' : 'Cold',
    locatingRing: (i % 6) + 1,
    size: `${300 + n}×${400 + n}`,
    moldPos: ['Kho A – Kệ 3', 'Máy IM-015', 'Xưởng sửa – Bàn 4', 'Kho B – Kệ 1'][i % 4],
```

- [ ] **Step 3c: `fetchMoldDetail`**

Create `moldDetailApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldDetail } from '@/entities/mold'

/** Chi tiết khuôn cho form Sửa (GET /molds/{id}). */
export async function fetchMoldDetail(id: number): Promise<MoldDetail> {
  const { data } = await httpClient.get<{ data: MoldDetail }>(`/molds/${id}`)
  return data.data
}
```
`index.ts` — thêm:
```ts
export { fetchMoldList, exportMolds } from './api/moldListApi'
export { fetchMoldDetail } from './api/moldDetailApi'
```

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/features/mold-list/ui/MoldListTable.spec.ts` → PASS.
Run: `npm run typecheck` → PASS (mock đã đủ field).

- [ ] **Step 5: Commit**

```bash
git add src/features/mold-list
git commit -m "feat(fe): mold-list dung DataTable + cot prototype + export Excel API"
```

---

## Task 8: FE page thật — MoldListPage + LocationPage + router

**Files:**
- Create: `mold-profile-fe/src/pages/MoldListPage.vue`
- Create: `mold-profile-fe/src/pages/LocationPage.vue`
- Modify: `mold-profile-fe/src/app/router/index.ts`
- Test: `mold-profile-fe/src/pages/MoldListPage.spec.ts`

**Interfaces:**
- Consumes: `useMoldList(pageNum, keyword, stage)` (trả `molds/page/isLoading/isFetching`), `MoldListTable`, `exportMolds`, `fetchMoldDetail`, `MoldFormModal` + `mapMoldToForm`, `AppButton`, `AppInput`, `DataTable`(pagination qua `page/pageSize/total`).
- Produces: route `mold-list`→`MoldListPage` (stage=production), `dev-molds`→`MoldListPage` (stage=develop), `location`→`LocationPage`.

- [ ] **Step 1: Viết test thất bại**

Create `MoldListPage.spec.ts` (mock composable + api để không gọi mạng):
```ts
import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

vi.mock('@/features/mold-list', () => ({
  useMoldList: () => ({
    molds: { value: [] },
    page: { value: { total: 0, pageNum: 1, pageSize: 10, pages: 0 } },
    isLoading: { value: false },
    isFetching: { value: false },
  }),
  MoldListTable: { name: 'MoldListTable', template: '<div />' },
  exportMolds: vi.fn(),
  fetchMoldDetail: vi.fn(),
}))

import MoldListPage from './MoldListPage.vue'

describe('MoldListPage', () => {
  it('render tiêu đề + nút Thêm mới + Xuất Excel', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    const text = w.text()
    expect(text).toContain('Danh mục khuôn MP')
    expect(text).toContain('Thêm mới')
    expect(text).toContain('Xuất Excel')
  })
})
```
> Nếu `MoldFormModal` import làm test nặng, mock thêm `@/features/mold-form`. Điều chỉnh mock cho khớp import thực tế của page.

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/pages/MoldListPage.spec.ts`
Expected: FAIL — `MoldListPage.vue` chưa tồn tại.

- [ ] **Step 3a: `MoldListPage.vue`**

```vue
<script setup lang="ts">
import { ref, computed } from 'vue'
import { useMoldList, MoldListTable, exportMolds, fetchMoldDetail } from '@/features/mold-list'
import { MOLD_PAGE_SIZE } from '@/features/mold-list'
import { MoldFormModal, mapMoldToForm } from '@/features/mold-form'
import type { MoldFormState } from '@/shared/validation/moldSchema'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ stage: string; title: string }>()
const log = createLogger('mold-list-page')

const pageNum = ref(1)
const keyword = ref('')
const { molds, page, isLoading, isFetching } = useMoldList(pageNum, keyword, () => props.stage)

const startIndex = computed(() => (pageNum.value - 1) * MOLD_PAGE_SIZE)

// Modal Thêm/Sửa
const modalOpen = ref(false)
const modalMode = ref<'create' | 'edit'>('create')
const editMoldId = ref<number | undefined>(undefined)
const editInitial = ref<Partial<MoldFormState> | undefined>(undefined)

function openCreate(): void {
  modalMode.value = 'create'
  editMoldId.value = undefined
  editInitial.value = undefined
  modalOpen.value = true
}

async function openEdit(moldId: number): Promise<void> {
  try {
    const detail = await fetchMoldDetail(moldId)
    editMoldId.value = moldId
    editInitial.value = mapMoldToForm(detail)
    modalMode.value = 'edit'
    modalOpen.value = true
  } catch (err) {
    log.warn('openEditFailed', { moldId, err })
  }
}

const isExporting = ref(false)
async function onExport(): Promise<void> {
  isExporting.value = true
  try {
    const blob = await exportMolds({ keyword: keyword.value || undefined, stage: props.stage })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'danh-sach-khuon.xlsx'
    a.click()
    URL.revokeObjectURL(url)
  } catch (err) {
    log.warn('exportFailed', { err })
  } finally {
    isExporting.value = false
  }
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <header class="flex items-center justify-between gap-3">
      <h1 class="text-[15px] font-bold text-ink">{{ title }}</h1>
      <div class="flex items-center gap-2">
        <AppInput v-model="keyword" placeholder="Tìm mã / tên / khách hàng…" class="w-64" />
        <AppButton variant="primary" icon="add" @click="openCreate">Thêm mới</AppButton>
        <AppButton variant="secondary" icon="download" :loading="isExporting" @click="onExport">
          Xuất Excel
        </AppButton>
      </div>
    </header>

    <MoldListTable
      :rows="molds"
      :loading="isLoading || isFetching"
      :start-index="startIndex"
      variant="list"
      :page="pageNum"
      :page-size="MOLD_PAGE_SIZE"
      :total="page?.total ?? 0"
      @row-click="(m) => openEdit(m.moldId)"
      @update:page="(p) => (pageNum = p)"
    />

    <MoldFormModal
      v-if="modalOpen"
      :open="modalOpen"
      :mode="modalMode"
      :mold-id="editMoldId"
      :initial="editInitial"
      @close="modalOpen = false"
      @saved="modalOpen = false"
    />
  </section>
</template>
```
> **Pagination:** dùng props `page/pageSize/total` + `@update:page` mà `MoldListTable` đã expose (Task 7) — `MoldListTable` forward xuống `DataTable` để render phân trang tích hợp. KHÔNG cần bảng `DataTable` rỗng ở page.

- [ ] **Step 3b: `LocationPage.vue`**

```vue
<script setup lang="ts">
import { ref, computed } from 'vue'
import { useMoldList, MoldListTable, MOLD_PAGE_SIZE } from '@/features/mold-list'

const pageNum = ref(1)
const keyword = ref('')
// Vị trí hiển thị mọi khuôn (không lọc stage) — dùng chung API list.
const { molds, page, isLoading, isFetching } = useMoldList(pageNum, keyword, () => '')
const startIndex = computed(() => (pageNum.value - 1) * MOLD_PAGE_SIZE)
</script>

<template>
  <section class="flex flex-col gap-4">
    <h1 class="text-[15px] font-bold text-ink">Vị trí khuôn</h1>
    <MoldListTable
      :rows="molds"
      :loading="isLoading || isFetching"
      :start-index="startIndex"
      variant="location"
      :page="pageNum"
      :page-size="MOLD_PAGE_SIZE"
      :total="page?.total ?? 0"
      @update:page="(p) => (pageNum = p)"
    />
  </section>
</template>
```

- [ ] **Step 3c: Router wiring**

`router/index.ts` — đổi `component` cho 3 route:
```ts
  {
    path: '/molds',
    name: 'mold-list',
    component: () => import('@/pages/MoldListPage.vue'),
    props: { stage: 'production', title: 'Danh mục khuôn MP' },
    meta: { title: 'Danh sách khuôn', requiresAuth: true },
  },
```
```ts
  {
    path: '/dev/molds',
    name: 'dev-molds',
    component: () => import('@/pages/MoldListPage.vue'),
    props: { stage: 'develop', title: 'Danh mục khuôn mới' },
    meta: { title: 'Khuôn mới — Danh sách', requiresAuth: true },
  },
```
```ts
  {
    path: '/location',
    name: 'location',
    component: () => import('@/pages/LocationPage.vue'),
    meta: { title: 'Vị trí khuôn', requiresAuth: true },
  },
```
> `props` object tĩnh cho route: vue-router truyền như props. (`MoldListPage` yêu cầu `stage`+`title`.)

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/pages/MoldListPage.spec.ts` → PASS.
Run: `npm run typecheck` → PASS. Nếu `MoldListTable` cần thêm props pagination (theo ghi chú 3a), cập nhật file + test Task 7 cho nhất quán rồi chạy lại cả 2 spec.

- [ ] **Step 5: Commit**

```bash
git add src/pages src/app/router src/features/mold-list
git commit -m "feat(fe): MoldListPage + LocationPage + wiring 3 route thay placeholder"
```

---

## Task 9: FE form — thêm `runnerType` + `status` + restyle design-system

**Files:**
- Modify: `mold-profile-fe/src/shared/validation/moldSchema.ts`
- Modify: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue`
- Modify: `mold-profile-fe/src/features/mold-form/model/mapMoldToForm.ts`
- Test: `mold-profile-fe/src/shared/validation/moldSchema.spec.ts` (thêm) + `npm run build` cuối.

**Interfaces:**
- Consumes: `MOLD_STATUS_OPTIONS` (Task 6), `AppSelect`.
- Produces: schema + form có `runnerType` (Hot/Cold) + `status` (4 giá trị); build xanh.

- [ ] **Step 1: Viết test thất bại**

Create/append `moldSchema.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { moldFormSchema, emptyMoldForm } from './moldSchema'

describe('moldFormSchema runner/status', () => {
  it('chấp nhận runnerType + status; bỏ field rỗng', () => {
    const base = { ...emptyMoldForm(), code: 'K1', name: 'N', customer: 'C', runnerType: 'Hot', status: 'active' }
    const parsed = moldFormSchema.parse(base)
    expect(parsed.runnerType).toBe('Hot')
    expect(parsed.status).toBe('active')
    const empty = moldFormSchema.parse({ ...emptyMoldForm(), code: 'K1', name: 'N', customer: 'C' })
    expect(empty.runnerType).toBeUndefined()
  })
  it('emptyMoldForm có runnerType/status rỗng', () => {
    expect(emptyMoldForm().runnerType).toBe('')
    expect(emptyMoldForm().status).toBe('')
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run: `npm test -- --run src/shared/validation/moldSchema.spec.ts`
Expected: FAIL — `runnerType` chưa có trong schema/`emptyMoldForm`.

- [ ] **Step 3a: Schema**

`moldSchema.ts` — trong `z.object({...})` (nhóm "Tiếp nhận & vị trí", cạnh `status: optText`) thêm:
```ts
  runnerType: optText,
```
(`status: optText` đã có.) Trong `emptyMoldForm()` mảng `keys`, thêm `'runnerType'` (cạnh `'status'`). `status` đã nằm trong keys.

- [ ] **Step 3b: mapMoldToForm** — thêm `runnerType`

`mapMoldToForm.ts` — trong object trả về (cạnh `status: s(m.status)`) thêm:
```ts
    runnerType: s(m.runnerType),
```
> `MoldDetail.runnerType` đã thêm ở Task 6.

- [ ] **Step 3c: Form — thêm 2 field bằng AppSelect**

`MoldFormModal.vue` — trong `MOLD_INFO_SECTIONS`, section "Tiếp nhận & vị trí", thêm 2 field (thay 2 dòng `condition`/`status` để bổ sung select). Vì `FieldDef` hiện chỉ hỗ trợ text/number/date/list/textarea, thêm hỗ trợ `select`:
- Thêm vào type `FieldDef`: `select?: { value: string; label: string }[]`.
- Trong render `<section v-for=...>`, thêm nhánh `AppSelect` trước nhánh `<input v-else>`:
```vue
            <AppSelect
              v-else-if="f.select"
              v-model="values[f.key]"
              :items="f.select"
              placeholder="Chọn…"
            />
```
- Field mới trong section "Tiếp nhận & vị trí":
```ts
      { key: 'runnerType', label: 'Runner', select: [{ value: 'Hot', label: 'Hot' }, { value: 'Cold', label: 'Cold' }] },
      { key: 'status', label: 'Trạng thái', select: MOLD_STATUS_OPTIONS },
```
(bỏ dòng `{ key: 'status', label: 'Trạng thái' }` text cũ). Import: `import AppSelect from '@/shared/components/AppSelect.vue'` + `import { MOLD_STATUS_OPTIONS } from '@/entities/mold'`.
> Restyle input thô → App component là tùy chọn nâng cao; phạm vi bắt buộc Task 9 = 2 field mới hoạt động + build xanh. Nếu thời gian cho phép, thay `<input>`/`<textarea>` thô bằng `AppInput`; KHÔNG bắt buộc để tránh phình task.

- [ ] **Step 4: Chạy test + typecheck + build**

Run: `npm test -- --run src/shared/validation/moldSchema.spec.ts` → PASS.
Run: `npm run typecheck` → PASS.
Run: `npm test -- --run` → toàn bộ PASS.
Run: `npm run build` → PASS (dist build được).

- [ ] **Step 5: Commit**

```bash
git add src/shared/validation src/features/mold-form src/entities/mold
git commit -m "feat(fe): form them field Runner + Trang thai (AppSelect) + map detail"
```

---

## Task 10: FE — Lịch sử thay đổi khuôn trong modal Sửa

**Files:**
- Create: `mold-profile-fe/src/entities/activity/model/activity.ts` + `index.ts`
- Create: `mold-profile-fe/src/features/mold-history/api/moldHistoryApi.ts`
- Create: `mold-profile-fe/src/features/mold-history/model/useMoldActivities.ts`
- Create: `mold-profile-fe/src/features/mold-history/ui/MoldHistoryTimeline.vue`
- Create: `mold-profile-fe/src/features/mold-history/index.ts`
- Modify: `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue` (thêm mục "Lịch sử thay đổi" khi mode=edit)
- Test: `mold-profile-fe/src/features/mold-history/ui/MoldHistoryTimeline.spec.ts`

**Bối cảnh:** BE đã có `GET /molds/{id}/activities` (route + permission `mold.view` seed sẵn; CUD khuôn ghi log đủ). Response `{ data: [{ id, action:'CREATE'|'UPDATE'|'DELETE', entityType:'MOLD'|'MOLD_PRODUCT', code, summary, detail (JSON string thô, nullable), createdBy, createdAt }] }`, sắp xếp **cũ→mới**. `detail`: CREATE = snapshot `{field: value}`; UPDATE = diff `{field: {from, to}}`; DELETE = null. Slice 0 đã gỡ toàn bộ FE activity → dựng lại type+api+composable+component. `TimelineItem.vue` là orphan v1 (props không khớp) — có thể tái dùng khung CSS nhưng viết component mới.

**Interfaces:**
- Consumes: `httpClient`, TanStack `useQuery`, `StatusBadge`.
- Produces: `MoldActivity` type; `fetchMoldActivities(id): Promise<MoldActivity[]>`; `useMoldActivities(moldId)`; `MoldHistoryTimeline` props `{ activities: MoldActivity[]; loading: boolean }`.

- [ ] **Step 1: Viết test thất bại**

Create `MoldHistoryTimeline.spec.ts`:
```ts
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MoldHistoryTimeline from './MoldHistoryTimeline.vue'
import type { MoldActivity } from '@/entities/activity'

const acts: MoldActivity[] = [
  { id: 1, action: 'CREATE', entityType: 'MOLD', code: 'K1', summary: 'Tạo khuôn K1',
    detail: JSON.stringify({ code: 'K1', runnerType: 'Hot' }), createdBy: 'e001', createdAt: '2026-07-06T02:00:00Z' },
  { id: 2, action: 'UPDATE', entityType: 'MOLD', code: 'K1', summary: 'Sửa khuôn K1',
    detail: JSON.stringify({ runnerType: { from: 'Hot', to: 'Cold' } }), createdBy: 'e002', createdAt: '2026-07-06T03:00:00Z' },
]

describe('MoldHistoryTimeline', () => {
  it('render summary + diff from→to cho UPDATE', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: acts, loading: false } })
    const text = w.text()
    expect(text).toContain('Sửa khuôn K1')
    expect(text).toContain('runnerType')
    expect(text).toContain('Hot')
    expect(text).toContain('Cold')
    expect(text).toContain('e002')
  })
  it('trạng thái rỗng khi không có nhật ký', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: [], loading: false } })
    expect(w.text()).toContain('Chưa có lịch sử')
  })
})
```

- [ ] **Step 2: Chạy test để xác nhận fail**

Run (cwd `mold-profile-fe`): `npm test -- --run src/features/mold-history/ui/MoldHistoryTimeline.spec.ts`
Expected: FAIL — module chưa tồn tại.

- [ ] **Step 3a: Type `activity.ts`**

```ts
/** Nhật ký hoạt động khuôn — khớp BE MoldActivityListResponse.ActivityItemData. */
export type ActivityAction = 'CREATE' | 'UPDATE' | 'DELETE'

export interface MoldActivity {
  id: number
  action: ActivityAction
  entityType: 'MOLD' | 'MOLD_PRODUCT'
  code: string | null
  summary: string
  /** JSON thô: CREATE = {field: value}; UPDATE = {field: {from, to}}; DELETE = null. */
  detail: string | null
  createdBy: string
  createdAt: string
}

export const ACTIVITY_ACTION_LABEL: Record<ActivityAction, string> = {
  CREATE: 'Tạo',
  UPDATE: 'Sửa',
  DELETE: 'Xóa',
}

/** 1 field đổi trong UPDATE. */
export interface ActivityChange {
  from: unknown
  to: unknown
}

/** Parse detail JSON an toàn → object (rỗng nếu null/lỗi). */
export function parseActivityDetail(detail: string | null): Record<string, unknown> {
  if (!detail) return {}
  try {
    return JSON.parse(detail) as Record<string, unknown>
  } catch {
    return {}
  }
}

/** true nếu value là dạng diff {from, to} (UPDATE). */
export function isChange(v: unknown): v is ActivityChange {
  return typeof v === 'object' && v !== null && 'from' in v && 'to' in v
}
```
`index.ts`:
```ts
export type { MoldActivity, ActivityAction, ActivityChange } from './model/activity'
export { ACTIVITY_ACTION_LABEL, parseActivityDetail, isChange } from './model/activity'
```

- [ ] **Step 3b: API + composable**

`moldHistoryApi.ts`:
```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldActivity } from '@/entities/activity'

/** Nhật ký hoạt động của khuôn (cũ→mới). GET /molds/{id}/activities. */
export async function fetchMoldActivities(moldId: number): Promise<MoldActivity[]> {
  const { data } = await httpClient.get<{ data: MoldActivity[] }>(`/molds/${moldId}/activities`)
  return data.data
}
```
`useMoldActivities.ts`:
```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchMoldActivities } from '../api/moldHistoryApi'

/** Server-state nhật ký khuôn. Query key ['mold-activities', moldId]. */
export function useMoldActivities(moldId: MaybeRefOrGetter<number>, enabled: MaybeRefOrGetter<boolean> = true) {
  const idRef = computed(() => toValue(moldId))
  const query = useQuery({
    queryKey: ['mold-activities', idRef] as const,
    queryFn: () => fetchMoldActivities(idRef.value),
    enabled: computed(() => Boolean(toValue(enabled)) && idRef.value > 0),
  })
  return {
    activities: computed(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
```

- [ ] **Step 3c: `MoldHistoryTimeline.vue`**

```vue
<script setup lang="ts">
import type { MoldActivity } from '@/entities/activity'
import { ACTIVITY_ACTION_LABEL, parseActivityDetail, isChange } from '@/entities/activity'

defineProps<{ activities: MoldActivity[]; loading: boolean }>()

/** Định dạng thời điểm theo giờ địa phương. */
function fmt(iso: string): string {
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(d.getDate())}/${p(d.getMonth() + 1)}/${d.getFullYear()} ${p(d.getHours())}:${p(d.getMinutes())}`
}

/** Các dòng thay đổi để render (UPDATE: field: from → to; CREATE: field: value). */
function lines(a: MoldActivity): { field: string; text: string }[] {
  const detail = parseActivityDetail(a.detail)
  return Object.entries(detail).map(([field, v]) => {
    if (isChange(v)) return { field, text: `${String(v.from ?? '—')} → ${String(v.to ?? '—')}` }
    return { field, text: String(v ?? '—') }
  })
}
</script>

<template>
  <div class="flex flex-col">
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!activities.length" class="text-sm text-muted">Chưa có lịch sử thay đổi.</p>
    <!-- Mới nhất lên đầu: đảo mảng cũ→mới của BE. -->
    <div
      v-for="a in [...activities].reverse()"
      :key="a.id"
      class="relative flex gap-3 border-l border-line pb-4 pl-4 last:pb-0"
    >
      <span class="absolute -left-[4.5px] top-1.5 size-2 rounded-full bg-brand-500" />
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-[13px] font-semibold text-ink">{{ a.summary }}</span>
          <span class="text-[11px] text-muted">{{ ACTIVITY_ACTION_LABEL[a.action] }} · {{ a.createdBy }} · {{ fmt(a.createdAt) }}</span>
        </div>
        <ul v-if="lines(a).length" class="mt-1 flex flex-col gap-0.5">
          <li v-for="l in lines(a)" :key="l.field" class="text-[12px] text-ink-soft">
            <span class="font-medium">{{ l.field }}</span>: {{ l.text }}
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>
```
`index.ts`:
```ts
export { default as MoldHistoryTimeline } from './ui/MoldHistoryTimeline.vue'
export { useMoldActivities } from './model/useMoldActivities'
```

- [ ] **Step 3d: Nhúng vào `MoldFormModal.vue`** (chỉ khi mode=edit)

Trong `MoldFormModal.vue`, import:
```ts
import { MoldHistoryTimeline, useMoldActivities } from '@/features/mold-history'
```
Sau block `THÔNG TIN BẢO DƯỠNG`, thêm section (chỉ hiện khi có `moldId`):
```vue
      <div v-if="mode === 'edit' && props.moldId" class="flex flex-col gap-3 border-t-4 border-line pt-6">
        <h2 class="text-base font-bold text-ink">Lịch sử thay đổi</h2>
        <MoldHistoryTimeline :activities="history" :loading="historyLoading" />
      </div>
```
Trong `<script setup>`:
```ts
const { activities: history, isLoading: historyLoading } = useMoldActivities(
  () => props.moldId ?? 0,
  () => props.mode === 'edit' && !!props.moldId,
)
```
> Sau khi Sửa lưu thành công, modal đóng (MoldListPage `@saved`), mở lại sẽ fetch mới. (Tùy chọn: `useMoldForm.onSuccess` invalidate thêm `['mold-activities', id]` — không bắt buộc.)

- [ ] **Step 4: Chạy test + typecheck**

Run: `npm test -- --run src/features/mold-history/ui/MoldHistoryTimeline.spec.ts` → PASS.
Run: `npm run typecheck` → PASS. Run: `npm test -- --run` → toàn bộ PASS. Run: `npm run build` → PASS.

- [ ] **Step 5: Commit**

```bash
git add src/entities/activity src/features/mold-history src/features/mold-form
git commit -m "feat(fe): xem lich su thay doi khuon (timeline) trong modal Sua"
```

---

## Cập nhật tài liệu (trước PR — BẮT BUỘC theo root CLAUDE.md)

Sau Task 9, trước khi mở PR, cập nhật (chỉ tài liệu liên quan slice 1):
- `mold-profile-be/docs/DATABASE.md` — thêm cột `molds.runner_type`; ghi chú `status` chuẩn hoá qua `EMoldStatus`.
- `mold-profile-be/CLAUDE.md` — thêm `EMoldStatus` vào danh sách enum `framework/enums`; ghi endpoint `/molds/export` (POI) + dependency POI.
- `mold-profile-fe/CLAUDE.md` — ghi 3 màn thật (mold-list/dev-molds/location) thay placeholder; pattern page dùng chung `MoldListTable variant`; feature `mold-history` (xem lịch sử khuôn trong modal Sửa) + `entities/activity`.
- `docs/ROADMAP.md` — đánh dấu slice 1 (#57) chuyển sang hoàn thành/in-progress phù hợp.

---

## Global Constraints self-check (khi review)

- Migration timestamp > `20260702100000`; format header/UNDO đúng; route `/molds/export` servletPath.
- POI khai version tường minh (BOM không quản).
- List KHÔNG N+1 (1 query batch product-codes cho cả trang).
- BE list/create/update qua REQUEST→DXO; `@PreAuthorize('mold.view'/'mold.create'/'mold.edit')`.
- FE bảng dùng `DataTable` (không UTable); StatusBadge map đúng active/maintenance/repair/stopped → ok/warn/danger/neutral.
- Khuôn tạo mới: stage=develop + status=active → hiện tab Khuôn mới.
- CUD khuôn ghi `activity_log` (không bỏ logging cũ); `runnerType` đã thêm vào `MoldDiff.TRACKED`; lịch sử xem được trong modal Sửa.
- `npm run build` + `mvn test -pl application/api` xanh; KHÔNG commit `components.d.ts`.

## Ngoài phạm vi (defer)

- Dọn nợ `EMoldStage` 3 giá trị (handover/maintenance/storage) — **defer**: gỡ enum value có blast radius riêng (FE `MoldStage`/`STAGE_LABEL` dùng cả 5), không cần cho slice 1.
- File template Excel thật (POI sinh sheet phẳng; thả template sau).
- Danh mục vị trí có cấu trúc (dùng `mold_pos` text).
- Sort theo cột từ client (giữ `updated_at DESC`).
- Tab "Vấn đề" (dev-problem) — placeholder.
