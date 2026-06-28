# Activity Log Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bắt mọi business action (bắt đầu: tạo/sửa/xóa khuôn) vào bảng `activity_log` dùng chung, ngay từ P1b, để không mất lịch sử trước khi UI Nhật ký/Dashboard build ở P6. Lát này **chỉ ghi**.

**Architecture:** Event-driven — `MoldServiceImpl` publish `MoldActivityEvent` (Spring `ApplicationEvent`) sau khi create/update/delete; `ActivityLogEventListener` (`@EventListener`, đồng bộ, cùng transaction) ghi 1 dòng `activity_log` qua generated `ActivityLogMapper`. Actor/time do `AuditInterceptor` điền (`created_by`/`created_at`). `detail` = JSON diff (UPDATE) / snapshot (CREATE) / null (DELETE).

**Tech Stack:** Java 21 · Spring Boot 3.3.5 · MyBatis (generator + migrations) · PostgreSQL 16 (test H2 PostgreSQL-mode) · Jackson ObjectMapper · Spring ApplicationEvent.

## Global Constraints

- **cwd lệnh BE = `mold-profile-be/`.** Build full loại tooling: `mvn clean install -pl -mybatis-generator,-mybatis-schema-migration`. Test api: `mvn -pl application/api -am test`.
- **JDK 21** (`JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh` đã set máy dev — cần cho generator/migration nối Postgres).
- **mybatis-generator cần DB sống có sẵn bảng**: viết migration → `migrate.sh local up` (hoặc `mvn -pl mybatis-schema-migration migration:up -Dmigration.env=local`) → generate. Khi generate bảng mới, **tạm để chỉ `<table>` mới trong `generatorConfig.xml`** rồi khôi phục đủ bảng (tránh append/hỏng `*Mapper.xml` cũ).
- **Soft delete** `del_flag` qua `EDeleteFlag`; order-by qua `<Entity>.Column.x`; enum DB-code ở `framework/enums`. Generated code ở `*.generator.*` — không sửa tay.
- **Audit** `created_by/updated_by VARCHAR(50)` = empCode (AuditInterceptor) — KHÔNG set tay.
- **Tách commit theo task**; conventional commits; làm trên feature branch (KHÔNG commit `main`).
- **Cập nhật docs trước khi mở PR** (DATABASE.md…), theo cycle trong CLAUDE.md.

## Phụ thuộc (BẮT BUỘC đọc trước)

Capture hook vào `MoldServiceImpl.create/update/delete` — thuộc **#28 (PR #36)**. Plan này chỉ thực thi được **sau khi #36 merge vào `main`**; tạo branch từ `main` đã có MoldService write. (Nếu #36 chưa merge: dừng, báo user.)

## File Structure

- Create: `framework/.../framework/enums/EActivityAction.java`, `EActivityEntityType.java`
- Create: `mybatis-schema-migration/.../scripts/20260628120000_create_activity_log.sql`
- Modify: `application/api/src/test/resources/schema.sql` (mirror activity_log)
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml` (+`<table activity_log>`)
- Generated: `entity/.../entity/generator/ActivityLog.java` + `ActivityLogCriteria.java`; `persistence/.../dao/generator/ActivityLogMapper.{java,xml}`
- Create: `business/business-interface/.../business/event/MoldActivityEvent.java`
- Create: `business/business-implementation/.../business/util/MoldDiff.java` (+ test)
- Create: `business/business-implementation/.../business/event/ActivityLogEventListener.java`
- Modify: `business/business-implementation/.../service/impl/mold/MoldServiceImpl.java` (publish events)
- Create: `application/api/src/test/java/.../api/controller/mold/MoldActivityLogIntegrationTest.java`

---

### Task 1: Enums `EActivityAction` + `EActivityEntityType`

**Files:**
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EActivityAction.java`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EActivityEntityType.java`

**Interfaces:**
- Produces: `EActivityAction.CREATE/UPDATE/DELETE` `.getCode(): String`; `EActivityEntityType.MOLD.getCode(): String` (giá trị `"MOLD"`).

- [ ] **Step 1: `EActivityAction`**

```java
package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Loại hành động ghi vào activity_log. */
@Getter
public enum EActivityAction {
    CREATE("CREATE"),
    UPDATE("UPDATE"),
    DELETE("DELETE");

    private final String code;

    EActivityAction(String code) {
        this.code = code;
    }
}
```

- [ ] **Step 2: `EActivityEntityType`**

```java
package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Loại thực thể của một dòng activity_log (mở rộng cho P2–P5). */
@Getter
public enum EActivityEntityType {
    MOLD("MOLD");

    private final String code;

    EActivityEntityType(String code) {
        this.code = code;
    }
}
```

- [ ] **Step 3: Build** — Run (cwd `mold-profile-be`): `mvn -q -pl framework compile` → BUILD SUCCESS.

- [ ] **Step 4: Commit**
```bash
git add framework/src/main/java/vn/htmp/moldprofile/framework/enums/EActivityAction.java framework/src/main/java/vn/htmp/moldprofile/framework/enums/EActivityEntityType.java
git commit -m "feat(be): EActivityAction + EActivityEntityType enums"
```

---

### Task 2: Migration `activity_log` + generate entity + test mirror

**Files:**
- Create: `mybatis-schema-migration/.../scripts/20260628120000_create_activity_log.sql`
- Modify: `application/api/src/test/resources/schema.sql`
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Generated: `ActivityLog`, `ActivityLogCriteria`, `ActivityLogMapper.{java,xml}`

**Interfaces:**
- Produces: bảng `activity_log` (§4 spec) + entity/mapper generated (`insertSelective`, `selectByExample`, `ActivityLog.Column.*`, `ActivityLogCriteria`).

- [ ] **Step 1: Migration**

```sql
-- // create_activity_log

CREATE TABLE IF NOT EXISTS activity_log (
    id          BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    action      VARCHAR(20)  NOT NULL,
    entity_type VARCHAR(30)  NOT NULL,
    entity_id   BIGINT       NOT NULL,
    mold_id     BIGINT,
    code        VARCHAR(100),
    summary     VARCHAR(500) NOT NULL,
    detail      TEXT,
    created_by  VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by  VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag    SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS activity_log_created_idx ON activity_log (created_at);
CREATE INDEX IF NOT EXISTS activity_log_mold_idx    ON activity_log (mold_id) WHERE del_flag = 0;
CREATE INDEX IF NOT EXISTS activity_log_entity_idx  ON activity_log (entity_type);

-- //@UNDO
DROP TABLE IF EXISTS activity_log;
```

- [ ] **Step 2: Mirror vào test `schema.sql`** (index thường, không partial — theo §11 convention)

```sql
DROP TABLE IF EXISTS activity_log;
CREATE TABLE activity_log (
    id          BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    action      VARCHAR(20)  NOT NULL,
    entity_type VARCHAR(30)  NOT NULL,
    entity_id   BIGINT       NOT NULL,
    mold_id     BIGINT,
    code        VARCHAR(100),
    summary     VARCHAR(500) NOT NULL,
    detail      TEXT,
    created_by  VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by  VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag    SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX activity_log_created_idx ON activity_log (created_at);
CREATE INDEX activity_log_mold_idx    ON activity_log (mold_id);
CREATE INDEX activity_log_entity_idx  ON activity_log (entity_type);
```

- [ ] **Step 3: Apply migration local** — Run (cwd `mold-profile-be`): `mvn -pl mybatis-schema-migration migration:up "-Dmigration.env=local"`. Verify: `docker exec pms-postgres psql -U postgres -d mold_profile -c "SELECT to_regclass('public.activity_log');"` → `activity_log`.

- [ ] **Step 4: generatorConfig + generate** — Thêm vào `generatorConfig.xml`:
```xml
<table tableName="activity_log" domainObjectName="ActivityLog" mapperName="ActivityLogMapper">
    <generatedKey column="id" sqlStatement="JDBC" identity="true"/>
</table>
```
Tạm comment các `<table>` khác để chỉ generate `activity_log` (tránh hỏng xml cũ). Run (cwd `mold-profile-be/mybatis-generator`): `mvn -q mybatis-generator:generate`. Sau đó **khôi phục** đủ các `<table>` (giữ `activity_log`).

- [ ] **Step 5: Build** — Run: `mvn -q -pl entity,persistence -am compile` → BUILD SUCCESS.

- [ ] **Step 6: Commit**
```bash
git add mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260628120000_create_activity_log.sql mybatis-generator/src/main/resources/generatorConfig.xml entity/src/main/java/vn/htmp/moldprofile/entity/generator/ActivityLog*.java persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/generator/ActivityLogMapper.* application/api/src/test/resources/schema.sql
git commit -m "feat(be): activity_log table + generated entity/mapper + H2 mirror"
```

---

### Task 3: `MoldActivityEvent` + `MoldDiff` util (+ unit test)

**Files:**
- Create: `business/business-interface/src/main/java/vn/htmp/moldprofile/business/event/MoldActivityEvent.java`
- Create: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/util/MoldDiff.java`
- Test: `business/business-implementation/src/test/java/vn/htmp/moldprofile/business/util/MoldDiffTest.java`

**Interfaces:**
- Produces:
  - `MoldActivityEvent(String action, Long moldId, String code, String summary, String detailJson)` + getters.
  - `MoldDiff.snapshot(Mold m) -> Map<String,Object>` (field nghiệp vụ non-null); `MoldDiff.changes(Mold old, Mold cur) -> Map<String,Map<String,Object>>` (`{field:{from,to}}` các field đổi); `MoldDiff.TRACKED` (LinkedHashMap field→getter).

- [ ] **Step 1: `MoldActivityEvent`** (POJO, Lombok)

```java
package vn.htmp.moldprofile.business.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Sự kiện thay đổi khuôn để ghi activity_log (publish bởi MoldServiceImpl). */
@Getter
@RequiredArgsConstructor
public class MoldActivityEvent {
    private final String action;      // EActivityAction.getCode()
    private final Long moldId;
    private final String code;
    private final String summary;
    private final String detailJson;  // nullable
}
```

- [ ] **Step 2: Viết failing test `MoldDiffTest`**

```java
package vn.htmp.moldprofile.business.util;

import org.junit.jupiter.api.Test;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MoldDiffTest {

    private Mold mold(String code, String name, Integer cavity) {
        Mold m = new Mold();
        m.setCode(code);
        m.setName(name);
        m.setCavity(cavity);
        return m;
    }

    @Test
    void changes_returnsOnlyChangedFields_withFromTo() {
        Mold before = mold("K1", "Tên cũ", 2);
        Mold after = mold("K1", "Tên mới", 2);

        Map<String, Map<String, Object>> diff = MoldDiff.changes(before, after);

        assertTrue(diff.containsKey("name"));
        assertEquals("Tên cũ", diff.get("name").get("from"));
        assertEquals("Tên mới", diff.get("name").get("to"));
        assertFalse(diff.containsKey("code"));   // không đổi
        assertFalse(diff.containsKey("cavity")); // không đổi
    }

    @Test
    void snapshot_includesOnlyNonNullTrackedFields() {
        Map<String, Object> snap = MoldDiff.snapshot(mold("K2", "Tên", null));
        assertEquals("K2", snap.get("code"));
        assertEquals("Tên", snap.get("name"));
        assertFalse(snap.containsKey("cavity")); // null -> bỏ
    }
}
```

- [ ] **Step 3: Chạy test → FAIL** — Run: `mvn -q -pl business/business-implementation -am test -Dtest=MoldDiffTest` → FAIL (cannot find symbol `MoldDiff`).

- [ ] **Step 4: `MoldDiff`** (so sánh tập field nghiệp vụ; loại field vòng đời/audit)

```java
package vn.htmp.moldprofile.business.util;

import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Tính snapshot / diff các field nghiệp vụ của Mold (loại field vòng đời + audit). */
public final class MoldDiff {

    /** field -> getter. Bám tập field NMD/bảo trì (§8.1/§8.2) trừ stage/total_shots/shots*/last*Date. */
    public static final Map<String, Function<Mold, Object>> TRACKED = new LinkedHashMap<>();
    static {
        TRACKED.put("code", Mold::getCode);
        TRACKED.put("name", Mold::getName);
        TRACKED.put("customer", Mold::getCustomer);
        TRACKED.put("model", Mold::getModel);
        TRACKED.put("hiCode", Mold::getHiCode);
        TRACKED.put("dieNo", Mold::getDieNo);
        TRACKED.put("type", Mold::getType);
        TRACKED.put("cavity", Mold::getCavity);
        TRACKED.put("gateType", Mold::getGateType);
        TRACKED.put("hotRunner", Mold::getHotRunner);
        TRACKED.put("waterScrew", Mold::getWaterScrew);
        TRACKED.put("oilValve", Mold::getOilValve);
        TRACKED.put("weight", Mold::getWeight);
        TRACKED.put("sprueDia", Mold::getSprueDia);
        TRACKED.put("locatingRing", Mold::getLocatingRing);
        TRACKED.put("size", Mold::getSize);
        TRACKED.put("surface", Mold::getSurface);
        TRACKED.put("insertSets", Mold::getInsertSets);
        TRACKED.put("lifters", Mold::getLifters);
        TRACKED.put("sliders", Mold::getSliders);
        TRACKED.put("datePins", Mold::getDatePins);
        TRACKED.put("connectors", Mold::getConnectors);
        TRACKED.put("gasCoils", Mold::getGasCoils);
        TRACKED.put("dateYear", Mold::getDateYear);
        TRACKED.put("dateMonth", Mold::getDateMonth);
        TRACKED.put("dateDay", Mold::getDateDay);
        TRACKED.put("moldTemp", Mold::getMoldTemp);
        TRACKED.put("plasticColor", Mold::getPlasticColor);
        TRACKED.put("plasticProp", Mold::getPlasticProp);
        TRACKED.put("coreMaterial", Mold::getCoreMaterial);
        TRACKED.put("specialNote", Mold::getSpecialNote);
        TRACKED.put("receiveDate", Mold::getReceiveDate);
        TRACKED.put("hskClass", Mold::getHskClass);
        TRACKED.put("hskPos", Mold::getHskPos);
        TRACKED.put("moldPos", Mold::getMoldPos);
        TRACKED.put("condition", Mold::getCondition);
        TRACKED.put("status", Mold::getStatus);
        TRACKED.put("warrantyShots", Mold::getWarrantyShots);
        TRACKED.put("maintShotThreshold", Mold::getMaintShotThreshold);
        TRACKED.put("maxMaintDays", Mold::getMaxMaintDays);
        TRACKED.put("maintNote", Mold::getMaintNote);
        TRACKED.put("note", Mold::getNote);
    }

    private MoldDiff() {}

    public static Map<String, Object> snapshot(Mold m) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (var e : TRACKED.entrySet()) {
            Object v = e.getValue().apply(m);
            if (v != null) out.put(e.getKey(), v);
        }
        return out;
    }

    public static Map<String, Map<String, Object>> changes(Mold before, Mold after) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (var e : TRACKED.entrySet()) {
            Object a = e.getValue().apply(before);
            Object b = e.getValue().apply(after);
            if (!Objects.equals(a, b)) {
                Map<String, Object> fromTo = new LinkedHashMap<>();
                fromTo.put("from", a);
                fromTo.put("to", b);
                out.put(e.getKey(), fromTo);
            }
        }
        return out;
    }
}
```

> **Lưu ý update diff:** trong `updateMold`, đối tượng "after" được dựng từ DXO (`dxo.toEntity()`) chỉ chứa field client gửi — field không gửi sẽ null và bị tính là "đổi về null". Để diff đúng, Task 4 truyền **`after` = bản đã `selectByPrimaryKey` sau update** (đầy đủ field) so với `current` (trước update).

- [ ] **Step 5: Chạy test → PASS** — Run: `mvn -q -pl business/business-implementation -am test -Dtest=MoldDiffTest` → PASS (2).

- [ ] **Step 6: Commit**
```bash
git add business/business-interface/src/main/java/vn/htmp/moldprofile/business/event/ business/business-implementation/src/main/java/vn/htmp/moldprofile/business/util/MoldDiff.java business/business-implementation/src/test/java/vn/htmp/moldprofile/business/util/MoldDiffTest.java
git commit -m "feat(be): MoldActivityEvent + MoldDiff (snapshot/diff) + unit test"
```

---

### Task 4: `ActivityLogEventListener` + publish events trong `MoldServiceImpl`

**Files:**
- Create: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/event/ActivityLogEventListener.java`
- Modify: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/MoldServiceImpl.java`

**Interfaces:**
- Consumes: `MoldActivityEvent`, `ActivityLogMapper`, `MoldDiff`, `EActivityAction`, `EActivityEntityType`, `ApplicationEventPublisher`, Jackson `ObjectMapper`.
- Produces: mỗi create/update/delete khuôn → 1 dòng `activity_log` (cùng transaction).

- [ ] **Step 1: `ActivityLogEventListener`**

```java
package vn.htmp.moldprofile.business.event;

import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.ActivityLog;
import vn.htmp.moldprofile.framework.enums.EActivityEntityType;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.ActivityLogMapper;

/**
 * Ghi 1 dòng activity_log cho mỗi MoldActivityEvent. Đồng bộ + cùng transaction với thao tác khuôn
 * (atomic). created_by/created_at do AuditInterceptor điền (actor/time).
 */
@Component
@AllArgsConstructor
public class ActivityLogEventListener {

    private final ActivityLogMapper activityLogMapper;

    @EventListener
    public void onMoldActivity(MoldActivityEvent e) {
        ActivityLog row = new ActivityLog();
        row.setAction(e.getAction());
        row.setEntityType(EActivityEntityType.MOLD.getCode());
        row.setEntityId(e.getMoldId());
        row.setMoldId(e.getMoldId());
        row.setCode(e.getCode());
        row.setSummary(e.getSummary());
        row.setDetail(e.getDetailJson());
        row.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        activityLogMapper.insertSelective(row);
    }
}
```

- [ ] **Step 2: Wire `MoldServiceImpl`** — thêm field + publish trong 3 method.

Thêm import + field (constructor `@AllArgsConstructor` tự inject):
```java
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.util.MoldDiff;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
// fields:
private final ApplicationEventPublisher events;
private final ObjectMapper objectMapper;
```

Helper (trong class):
```java
private String toJson(Object v) {
    try {
        return objectMapper.writeValueAsString(v);
    } catch (Exception ex) {
        log.warn("ActivityDetailSerializeFailed: {}", ex.getMessage());
        return null;
    }
}
```

`createMold` — sau `Mold saved = moldMapper.selectByPrimaryKey(entity.getMoldId());`, trước `return saved;`:
```java
events.publishEvent(new MoldActivityEvent(
        EActivityAction.CREATE.getCode(), saved.getMoldId(), saved.getCode(),
        "Tạo khuôn " + saved.getCode(), toJson(MoldDiff.snapshot(saved))));
return saved;
```

`updateMold` — sau update + `Mold saved = moldMapper.selectByPrimaryKey(dxo.getMoldId());`:
```java
events.publishEvent(new MoldActivityEvent(
        EActivityAction.UPDATE.getCode(), saved.getMoldId(), saved.getCode(),
        "Sửa khuôn " + saved.getCode(), toJson(MoldDiff.changes(current, saved))));
return saved;
```
*(Dùng `current` (trước update) so với `saved` (đã selectByPrimaryKey sau update, đầy đủ field) — không dùng `dxo.toEntity()`.)*

`deleteMold` — sau khi soft-delete; dùng `Mold m = findActiveOrThrow(moldId)` (đổi để giữ tham chiếu):
```java
Mold m = findActiveOrThrow(moldId);
Mold patch = new Mold();
patch.setMoldId(moldId);
patch.setDelFlag(EDeleteFlag.DELETED.getCode());
moldMapper.updateByPrimaryKeySelective(patch);
log.info("MoldDeleted moldId={}", moldId);
events.publishEvent(new MoldActivityEvent(
        EActivityAction.DELETE.getCode(), moldId, m.getCode(),
        "Xóa khuôn " + m.getCode(), null));
```

- [ ] **Step 3: Build** — Run: `mvn -q -pl application/api -am compile -DskipTests` → BUILD SUCCESS.

- [ ] **Step 4: Commit**
```bash
git add business/business-implementation/src/main/java/vn/htmp/moldprofile/business/event/ActivityLogEventListener.java business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/MoldServiceImpl.java
git commit -m "feat(be): publish mold activity events + listener ghi activity_log"
```

---

### Task 5: Integration test (mold CRUD → activity_log)

**Files:**
- Create: `application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/MoldActivityLogIntegrationTest.java`

**Interfaces:**
- Consumes: `MockMvc`, `JwtTokenService` (token `HPM01`=MOLD_ADMIN), `JdbcTemplate`, `ObjectMapper`, test seed (route `/molds*` + perms mold.* từ #28).

- [ ] **Step 1: Viết test** (qua API thật → query activity_log)

```java
package vn.htmp.moldprofile.api.controller.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldActivityLogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM activity_log WHERE code LIKE 'K_AL%'");
        jdbc.update("DELETE FROM molds WHERE code LIKE 'K_AL%'");
    }

    private long createMold(String code) throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", code, "name", "Tên gốc", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        String resp = mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(resp).at("/data/moldId").asLong();
    }

    @Test
    void create_writesActivityRow() throws Exception {
        createMold("K_AL-1");
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT action, entity_type, code, summary, created_by, detail FROM activity_log WHERE code=?", "K_AL-1");
        assertThat(row.get("action")).isEqualTo("CREATE");
        assertThat(row.get("entity_type")).isEqualTo("MOLD");
        assertThat(row.get("created_by")).isEqualTo("HPM01");          // actor qua AuditInterceptor
        assertThat((String) row.get("summary")).contains("K_AL-1");
        assertThat((String) row.get("detail")).contains("\"code\"");   // snapshot JSON
    }

    @Test
    void update_writesDiffDetail() throws Exception {
        long id = createMold("K_AL-2");
        String body = om.writeValueAsString(Map.of(
                "code", "K_AL-2", "name", "Tên mới", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        mockMvc.perform(put("/molds/" + id).servletPath("/molds/" + id)
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT detail FROM activity_log WHERE code=? AND action='UPDATE'", "K_AL-2");
        assertThat(rows).hasSize(1);
        assertThat((String) rows.get(0).get("detail")).contains("name").contains("Tên mới");
    }

    @Test
    void delete_writesDeleteRow() throws Exception {
        long id = createMold("K_AL-3");
        mockMvc.perform(delete("/molds/" + id).servletPath("/molds/" + id)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM activity_log WHERE code=? AND action='DELETE'", Integer.class, "K_AL-3");
        assertThat(n).isEqualTo(1);
    }
}
```

- [ ] **Step 2: Chạy test → PASS** — Run: `mvn -pl application/api -am test -Dtest=MoldActivityLogIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` → PASS (3).

- [ ] **Step 3: Full suite** — Run: `mvn -pl application/api -am test` → BUILD SUCCESS, tất cả xanh.

- [ ] **Step 4: Commit**
```bash
git add application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/MoldActivityLogIntegrationTest.java
git commit -m "test(be): activity_log ghi đúng khi tạo/sửa/xóa khuôn"
```

---

## Cập nhật tài liệu (trước PR)
- `docs/DATABASE.md`: thêm bảng `activity_log` (mô tả cột + index) + migration history `20260628120000`.
- `docs/ROADMAP.md`: ghi nhận activity-log capture (P1b) đã có; UI Nhật ký/Dashboard vẫn P6 (đọc bảng này).
- `mold-profile-be/CLAUDE.md`: 1 dòng về pattern activity-log (publish `MoldActivityEvent` → listener ghi `activity_log`; action mới ở P2–P5 publish tương tự).

## Self-review
- **Spec coverage:** §3 kiến trúc event-driven → Task 4; §4 bảng → Task 2; §5 capture (create/update/delete + summary + detail rule) → Task 4; diff → Task 3; §7 test → Task 5; enums → Task 1. ✓
- **Placeholder:** không — code đầy đủ mỗi step.
- **Type consistency:** `MoldActivityEvent(action, moldId, code, summary, detailJson)` dùng nhất quán publisher↔listener; `MoldDiff.snapshot/changes` khớp test; `EActivityAction/EntityType.getCode()`; generated `ActivityLog` setters (action/entityType/entityId/moldId/code/summary/detail/delFlag).
- **Gotcha:** update diff dùng `current` vs `saved`(selectByPrimaryKey sau update), KHÔNG `dxo.toEntity()` (tránh field null giả). Listener đồng bộ cùng transaction.
