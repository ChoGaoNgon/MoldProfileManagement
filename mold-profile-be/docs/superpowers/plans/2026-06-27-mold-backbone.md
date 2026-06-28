# Mold Backbone (P1b) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng xương sống quản lý khuôn — entity `Mold` + CRUD + danh sách (tìm kiếm/lọc/phân trang) + chi tiết tab Tổng quan + sản phẩm + upload/quản lý file CAD bất đồng bộ — đầy đủ BE (Spring Boot) và FE (Vue 3 SPA).

**Architecture:** BE theo "Feature CRUD pattern 10 mục" (controller `application/api` → service `business-implementation` → MyBatis generated mapper + custom mapper cho query đặc thù; DTO flow REQUEST→DXO→…→RESPONSE; path ở `endpoint.yml`+SpEL; `@PreAuthorize`). CAD upload tách 2 pha: pha 1 đồng bộ lưu file + tạo row `files(STORED)`, pha 2 `@Async` checksum→`READY/FAILED`; trạng thái nằm trên hàng `files`, không dùng jobs-table/MQ. FE theo Feature-Sliced Design, TanStack Query cho server-state, VeeValidate+Zod cho form, tái dùng base components (`DataTable`, `StatusBadge`, `GaugeBar`, `ModalShell`, `PageTabs`).

**Tech Stack:** Java 21 · Spring Boot 3.3.5 · MyBatis 3.0.3 (mybatis-generator + mybatis-migrations) · PostgreSQL 16 (test H2 `MODE=PostgreSQL`) · PageHelper 2.1.0 · Spring Security 6 + JWT · Vue 3 + TS + Vite · TanStack Query · VeeValidate 4 + Zod 4 · Nuxt UI.

> **Trạng thái thực thi (cập nhật 2026-06-28):** #26 (nền tảng) ✅ merged · #27 (xem khuôn: list+detail) đang ở PR · #28 (CRUD ghi) · #29 (sản phẩm+overview) · #30 (CAD upload) ⬜.

## Tổ chức theo EPIC & Issue (roadmap)

Toàn bộ plan thuộc **EPIC P1 (#19) — Mold backbone**, milestone **M1 · Mold backbone**, khung **04–17/07/2026** trên project "HTMP Roadmap" (#5). Lát P1b này chia thành **5 issue con (vertical slice)**:

| Issue | Tên | Tasks trong plan | Start → Target |
|---|---|---|---|
| [#26](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/26) | Nền tảng (enum + lưu file & async) | Task 1–4 | 06–07/07 |
| [#27](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/27) | Xem khuôn (danh sách + chi tiết) | Task 5–7 · **phần List/Detail** của Task 8–11 · FE Task 12–14 | 08–09/07 |
| [#28](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/28) | Thêm/Sửa/Xóa khuôn | **phần Create/Update/Delete** của Task 8–11 · FE Task 15 | 10–13/07 |
| [#29](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/29) | Sản phẩm + endpoint Overview | Task 16–19 | 14/07 |
| [#30](https://github.com/ChoGaoNgon/MoldProfileManagement/issues/30) | Upload CAD bất đồng bộ 2 pha | Task 20–23 | 15–17/07 |

> **Lưu ý ranh giới #27 ↔ #28:** Task 8–11 (DTO/Service/Controller/Test của Mold) phục vụ **cả hai issue** — các bước **List/Detail** thuộc #27, các bước **Create/Update/Delete** thuộc #28 (mỗi task đã chú thích step nào về issue nào). Khi thực thi, tách commit theo ranh giới đọc/ghi để khớp 2 issue. Master Data (P1a) + 3D viewer (P6) của EPIC P1 đã hoãn ngoài phạm vi P1b.

---

## Global Constraints

- **Build cần JDK 21.** Windows PowerShell: `$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'` trước khi `mvn`.
- **cwd của mọi lệnh BE = `mold-profile-be/`** (KHÔNG phải root monorepo). cwd của FE = `mold-profile-fe/`.
- **Build full LOẠI TRỪ tooling:** `mvn clean install -pl -mybatis-generator,-mybatis-schema-migration` (2 module này cần DB sống khi build).
- **Chỉ test BE api:** `mvn test -pl application/api` (integration test trên H2, KHÔNG mock).
- **Context-path API:** `/api/v1`. Path nghiệp vụ khuôn ở domain `/molds`, `/cad-files` (KHÔNG `/admin/`).
- **Identity & audit:** PK nghiệp vụ `mold_id BIGINT GENERATED ... IDENTITY`; `code VARCHAR(100)` UNIQUE. Audit `created_by/updated_by VARCHAR(50)` = empCode, do `AuditInterceptor` tự điền (KHÔNG set tay). `created_at/updated_at TIMESTAMP`.
- **Soft delete:** cột `del_flag SMALLINT DEFAULT 0`; mọi query lọc `del_flag = 0` qua `EDeleteFlag.NOT_DELETED.getCode()`.
- **Literal constants:** order-by → `<Entity>.Column.<field>.asc()/.desc()`; enum DB-code (stage, file status) → enum prefix `E` ở `framework/enums/`; regex → `framework/validation/ValidationPatterns.java`; pagination defaults → `framework/constants/Pagination.java`. CẤM hardcode string literal rải rác.
- **Permission codes** (đã seed ở migration `20260626000000`): `mold.view`, `mold.create`, `mold.edit`, `mold.delete`. Authority string trong `@PreAuthorize` = chính permission_code (vd `hasAuthority('mold.view')`).
- **List endpoints**: REQUEST→DXO, KHÔNG `@RequestParam` rời rạc; phân trang qua `PageHelper`.
- **Generated code** ở `*.generator.*` — KHÔNG sửa tay (bị ghi đè). Sinh: `cd mybatis-generator && mvn mybatis-generator:generate` (cần DB sống, chạy TỪ TRONG thư mục module).
- **FE rules:** `<script setup lang="ts">` + Composition API; strict TS, KHÔNG `any`; KHÔNG gọi axios trong component (qua `features/*/api`); server-state qua TanStack Query (KHÔNG Pinia cho data); KHÔNG `console.*` (dùng `createLogger`).
- **Logging:** business event INFO (tạo/sửa/xóa khuôn kèm `mold_id`/`code`, upload CAD kèm `fileId`+size, xử lý READY/FAILED). KHÔNG log nội dung file/dữ liệu nhạy cảm.
- **Git:** feature branch (KHÔNG commit `main`), conventional commits, commit thường xuyên theo từng task.

---

## File Structure

### Backend (`mold-profile-be/`)

**Migration & test DB (Slice theo từng bảng):**
- Create: `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260627100000_create_molds.sql`
- Create: `.../scripts/20260627100001_create_mold_products.sql`
- Create: `.../scripts/20260627100002_create_files_and_mold_cad.sql`
- Modify: `application/api/src/test/resources/schema.sql` (mirror 4 bảng cho H2)
- Modify: `application/api/src/test/resources/data.sql` (seed mold test rows + route_permissions)
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml` (4 `<table>` entries)

**Generated (sinh tự động — không viết tay):**
- `entity/src/main/java/vn/htmp/moldprofile/entity/generator/{Mold,MoldProduct,FileEntity,MoldCadFile}.java` + `*Criteria.java`
- `persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/generator/{Mold,MoldProduct,FileEntity,MoldCadFile}Mapper.java` + `.xml`

**Enums / constants (framework):**
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EMoldStage.java`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EFileStatus.java`
- Modify: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EPermissionCode.java` (thêm mold.*)
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/constants/CadFile.java` (whitelist ext, max size)

**Custom mapper (persistence):**
- Create: `persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldMapper.java` + `.xml`

**File storage (framework):**
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/storage/FileStorageService.java` (interface)
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/storage/LocalFileStorageService.java` (impl)
- Create: `framework/src/test/java/vn/htmp/moldprofile/framework/storage/LocalFileStorageServiceTest.java`

**Config (application/api):**
- Create: `application/api/src/main/java/vn/htmp/moldprofile/api/config/properties/AppFileProperties.java`
- Modify: `application/api/src/main/java/vn/htmp/moldprofile/api/config/AsyncConfig.java` (thêm `cadUploadExecutor`)
- Modify: `application/api/src/main/resources/application.yml` (`app.files.*` + multipart limits)
- Modify: `application/api/src/test/resources/application-test.yml` (`app.files.path` = tmp)

**DTO (`dto/.../dto/mold/...` — domain `mold`, KHÔNG `admin`):**
- Create: `dto/src/main/java/vn/htmp/moldprofile/dto/mold/{request,dxo,response}/` (Mold list/create/update + response + detail + overview)
- Create: `dto/src/main/java/vn/htmp/moldprofile/dto/mold/product/{request,response}/`
- Create: `dto/src/main/java/vn/htmp/moldprofile/dto/mold/cad/{response}/`

**Projection (entity):**
- Create: `entity/src/main/java/vn/htmp/moldprofile/entity/projection/MoldOverview.java` (nếu cần gộp)

**Service (business):**
- Create: `business/business-interface/src/main/java/vn/htmp/moldprofile/business/service/mold/{MoldService,MoldProductService,CadFileService}.java`
- Create: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/{MoldServiceImpl,MoldProductServiceImpl,CadFileServiceImpl,CadUploadProcessor}.java`

**Controller (application/api):**
- Create: `application/api/src/main/java/vn/htmp/moldprofile/api/controller/mold/{MoldController,MoldProductController,CadFileController}.java`
- Modify: `application/api/src/main/resources/endpoint.yml` (block `endpoint.mold.*`, `endpoint.cad_file.*`)

**Tests (application/api):**
- Create: `application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/{MoldControllerIntegrationTest,MoldProductControllerIntegrationTest,CadFileControllerIntegrationTest}.java`

### Frontend (`mold-profile-fe/`)

- Modify: `src/entities/mold/model/mold.ts` (đồng bộ vocab `stage`, thêm full fields)
- Create: `src/entities/mold/model/moldStage.ts` (STAGE_META map nếu cần)
- Create: `src/features/mold-detail/{api,model,ui}/...`
- Create: `src/features/mold-form/{api,model,ui}/...`
- Create: `src/features/mold-products/{api,model,ui}/...`
- Create: `src/features/mold-cad/{api,model,ui}/...`
- Modify: `src/features/mold-list/...` (search + filter + add button + cột theo spec)
- Modify: `src/pages/MoldListPage.vue`, `src/pages/MoldDetailPage.vue`
- Create: `src/shared/constants/moldOptions.ts` (datalist hardcode tạm — thay bằng Master Data ở P1a)
- Create: `src/shared/validation/moldSchema.ts` (Zod)

---

## EPIC P1 (#19) · Issue #26 — Nền tảng dùng chung (config · file storage · async executor) — 06–07/07

> Prefactor: hạ tầng file storage + executor là nền cho Slice 3 (CAD). Làm trước để "make the change easy". Slice này KHÔNG có UI demo riêng — verify bằng unit test + build xanh.

### Task 1: `EMoldStage` + `EFileStatus` + `EPermissionCode` (mold.*) + `CadFile` constants

**Files:**
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EMoldStage.java`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EFileStatus.java`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/constants/CadFile.java`
- Modify: `framework/src/main/java/vn/htmp/moldprofile/framework/enums/EPermissionCode.java`

**Interfaces:**
- Produces: `EMoldStage.DEVELOP/HANDOVER/PRODUCTION/MAINTENANCE/STORAGE` mỗi cái `.getCode(): String` + `EMoldStage.isValid(String)`; `EFileStatus.STORED/PROCESSING/READY/FAILED.getCode()`; `EPermissionCode.MOLD_VIEW/MOLD_CREATE/MOLD_EDIT/MOLD_DELETE.getCode()`; `CadFile.MAX_SIZE_BYTES (long)`, `CadFile.ALLOWED_EXT (Set<String>, lowercase, không dấu chấm)`.

- [ ] **Step 1: Tạo `EMoldStage`**

```java
package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Giai đoạn vòng đời khuôn (CONTEXT §6). DB-code lưu ở cột molds.stage. */
@Getter
public enum EMoldStage {
    DEVELOP("develop"),
    HANDOVER("handover"),
    PRODUCTION("production"),
    MAINTENANCE("maintenance"),
    STORAGE("storage");

    private final String code;

    EMoldStage(String code) { this.code = code; }

    public static boolean isValid(String code) {
        for (EMoldStage s : values()) {
            if (s.code.equals(code)) return true;
        }
        return false;
    }
}
```

- [ ] **Step 2: Tạo `EFileStatus`**

```java
package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Vòng đời files.status: STORED -> PROCESSING -> READY | FAILED (spec §6). */
@Getter
public enum EFileStatus {
    STORED("STORED"),
    PROCESSING("PROCESSING"),
    READY("READY"),
    FAILED("FAILED");

    private final String code;

    EFileStatus(String code) { this.code = code; }
}
```

- [ ] **Step 3: Tạo `CadFile` constants**

```java
package vn.htmp.moldprofile.framework.constants;

import java.util.Set;

/** Ràng buộc upload file CAD (CONTEXT §16.2). */
public final class CadFile {
    /** 200MB. */
    public static final long MAX_SIZE_BYTES = 209_715_200L;
    /** Whitelist phần mở rộng (lowercase, không dấu chấm). */
    public static final Set<String> ALLOWED_EXT = Set.of("elt", "dwg", "gltf", "glb", "ifc", "stp");

    private CadFile() {}
}
```

- [ ] **Step 4: Thêm mold.* vào `EPermissionCode`** (giữ nguyên 3 code cũ)

```java
@Getter
public enum EPermissionCode {
    USER_READ("USER_READ"),
    USER_WRITE("USER_WRITE"),
    RBAC_MANAGE("RBAC_MANAGE"),
    MOLD_VIEW("mold.view"),
    MOLD_CREATE("mold.create"),
    MOLD_EDIT("mold.edit"),
    MOLD_DELETE("mold.delete");

    private final String code;
    EPermissionCode(String code) { this.code = code; }
}
```

- [ ] **Step 5: Build framework verify compile**

Run (cwd `mold-profile-be`): `mvn -q -pl framework compile`
Expected: BUILD SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add framework/src/main/java/vn/htmp/moldprofile/framework/enums/EMoldStage.java framework/src/main/java/vn/htmp/moldprofile/framework/enums/EFileStatus.java framework/src/main/java/vn/htmp/moldprofile/framework/enums/EPermissionCode.java framework/src/main/java/vn/htmp/moldprofile/framework/constants/CadFile.java
git commit -m "feat(be): mold enums (stage/file-status) + mold.* permission codes + CAD constants"
```

---

### Task 2: `app.files` config + `AppFileProperties` + multipart limits

**Files:**
- Create: `application/api/src/main/java/vn/htmp/moldprofile/api/config/properties/AppFileProperties.java`
- Modify: `application/api/src/main/resources/application.yml`
- Modify: `application/api/src/test/resources/application-test.yml`
- Modify: `docker/api/docker-compose.dev.yaml`

**Interfaces:**
- Produces: bean `AppFileProperties` với `getPath(): String`.

- [ ] **Step 1: Tạo `AppFileProperties`** (mẫu theo `AwsConfigurationProperties`)

```java
package vn.htmp.moldprofile.api.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.files")
@Data
public class AppFileProperties {
    /** Thư mục gốc lưu file (mount Docker volume ở prod). */
    private String path = "/app/files";
}
```

- [ ] **Step 2: Sửa multipart limits + thêm `app.files` trong `application.yml`**

`spring.servlet.multipart` (đang `-1`) đổi thành:

```yaml
spring:
  servlet:
    multipart:
      enabled: true
      max-file-size: 210MB
      max-request-size: 220MB
```

Thêm vào block `app:`:

```yaml
app:
  files:
    path: ${FILES_PATH:/app/files}
```

- [ ] **Step 3: Override path test (tmp) trong `application-test.yml`**

```yaml
app:
  files:
    path: ${java.io.tmpdir}/mold-profile-test-files
```

- [ ] **Step 4: Mount volume trong `docker/api/docker-compose.dev.yaml`**

Thêm vào service `api` và cuối file:

```yaml
    volumes:
      - app-files:/app/files
volumes:
  app-files:
```

- [ ] **Step 5: Build api verify binding**

Run: `mvn -q -pl application/api -am compile -DskipTests`
Expected: BUILD SUCCESS.

- [ ] **Step 6: Commit**

```bash
git add application/api/src/main/java/vn/htmp/moldprofile/api/config/properties/AppFileProperties.java application/api/src/main/resources/application.yml application/api/src/test/resources/application-test.yml docker/api/docker-compose.dev.yaml
git commit -m "feat(be): app.files config + AppFileProperties + 200MB multipart limit"
```

---

### Task 3: `FileStorageService` (streaming + path-traversal guard) + unit test

**Files:**
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/storage/FileStorageService.java`
- Create: `framework/src/main/java/vn/htmp/moldprofile/framework/storage/LocalFileStorageService.java`
- Test: `framework/src/test/java/vn/htmp/moldprofile/framework/storage/LocalFileStorageServiceTest.java`

> **Module:** `framework` không phụ thuộc Spring web. `LocalFileStorageService` chỉ dùng `java.nio` + `@Component`; root path inject qua `@Value("${app.files.path}")` để không phụ thuộc `AppFileProperties` (ở application/api).

**Interfaces:**
- Produces: `interface FileStorageService { long store(String relativePath, InputStream in) throws IOException; Path resolve(String relativePath); boolean delete(String relativePath); boolean exists(String relativePath); }`. `store` ghi streaming + tạo thư mục cha, trả số byte. `resolve` canonicalize + đảm bảo nằm trong root. Caller dựng `relativePath = "mold_cad/{moldId}/{uuid}.{ext}"`.

- [ ] **Step 1: Viết failing test**

```java
package vn.htmp.moldprofile.framework.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageServiceTest {

    @Test
    void store_then_read_roundtrip(@TempDir Path root) throws Exception {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        byte[] payload = "hello-cad".getBytes(StandardCharsets.UTF_8);

        long written = svc.store("mold_cad/7/abc.stp", new ByteArrayInputStream(payload));

        assertEquals(payload.length, written);
        assertTrue(svc.exists("mold_cad/7/abc.stp"));
        assertArrayEquals(payload, Files.readAllBytes(svc.resolve("mold_cad/7/abc.stp")));
    }

    @Test
    void resolve_rejects_path_traversal(@TempDir Path root) {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        assertThrows(IllegalArgumentException.class, () -> svc.resolve("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> svc.resolve("mold_cad/../../secret"));
    }

    @Test
    void delete_removes_file(@TempDir Path root) throws Exception {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        svc.store("a/b.stp", new ByteArrayInputStream(new byte[]{1, 2, 3}));
        assertTrue(svc.delete("a/b.stp"));
        assertFalse(svc.exists("a/b.stp"));
    }
}
```

- [ ] **Step 2: Chạy test → FAIL**

Run: `mvn -q -pl framework test -Dtest=LocalFileStorageServiceTest`
Expected: FAIL — cannot find symbol `LocalFileStorageService`.

- [ ] **Step 3: Tạo interface**

```java
package vn.htmp.moldprofile.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Lưu trữ file theo đường dẫn tương đối dưới thư mục gốc cấu hình.
 * Side effects: ghi/xóa file trên đĩa. resolve() chống path-traversal.
 */
public interface FileStorageService {
    long store(String relativePath, InputStream in) throws IOException;
    Path resolve(String relativePath);
    boolean delete(String relativePath);
    boolean exists(String relativePath);
}
```

- [ ] **Step 4: Tạo impl**

```java
package vn.htmp.moldprofile.framework.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Slf4j
@Component
public class LocalFileStorageService implements FileStorageService {

    private final Path root;

    public LocalFileStorageService(@Value("${app.files.path}") String rootPath) {
        this.root = Paths.get(rootPath).toAbsolutePath().normalize();
    }

    @Override
    public Path resolve(String relativePath) {
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Path traversal detected: " + relativePath);
        }
        return target;
    }

    @Override
    public long store(String relativePath, InputStream in) throws IOException {
        Path target = resolve(relativePath);
        Files.createDirectories(target.getParent());
        try (OutputStream out = Files.newOutputStream(target,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            return in.transferTo(out);
        }
    }

    @Override
    public boolean delete(String relativePath) {
        try {
            return Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            log.warn("FileDeleteFailed path={} error={}", relativePath, e.getMessage());
            return false;
        }
    }

    @Override
    public boolean exists(String relativePath) {
        return Files.exists(resolve(relativePath));
    }
}
```

- [ ] **Step 5: Chạy test → PASS**

Run: `mvn -q -pl framework test -Dtest=LocalFileStorageServiceTest`
Expected: PASS (3 tests).

- [ ] **Step 6: Commit**

```bash
git add framework/src/main/java/vn/htmp/moldprofile/framework/storage/ framework/src/test/java/vn/htmp/moldprofile/framework/storage/
git commit -m "feat(be): FileStorageService streaming + path-traversal guard + unit test"
```

---

### Task 4: `cadUploadExecutor` ThreadPoolTaskExecutor

**Files:**
- Modify: `application/api/src/main/java/vn/htmp/moldprofile/api/config/AsyncConfig.java`

**Interfaces:**
- Produces: bean tên `"cadUploadExecutor"` (kiểu `Executor`) cho `@Async("cadUploadExecutor")` ở Slice 3.

- [ ] **Step 1: Thêm bean `cadUploadExecutor`** (giữ `taskExecutor()` mặc định)

```java
package vn.htmp.moldprofile.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    @Override
    public Executor getAsyncExecutor() {
        return taskExecutor();
    }

    @Bean
    TaskExecutor taskExecutor() {
        return new SimpleAsyncTaskExecutor();
    }

    /** Executor riêng cho xử lý hậu-upload CAD (checksum; sau này thumbnail/3D-metadata). */
    @Bean(name = "cadUploadExecutor")
    Executor cadUploadExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(2);
        ex.setMaxPoolSize(4);
        ex.setQueueCapacity(50);
        ex.setThreadNamePrefix("cad-upload-");
        ex.initialize();
        return ex;
    }
}
```

> **Lưu ý:** kiểm tra `AsyncConfig` hiện tại (đang là field/bean anonymous) — giữ semantics `@Async` mặc định không đổi; chỉ THÊM bean `cadUploadExecutor`.

- [ ] **Step 2: Build verify**

Run: `mvn -q -pl application/api -am compile -DskipTests`
Expected: BUILD SUCCESS.

- [ ] **Step 3: Commit**

```bash
git add application/api/src/main/java/vn/htmp/moldprofile/api/config/AsyncConfig.java
git commit -m "feat(be): dedicated cadUploadExecutor thread pool for async CAD processing"
```

---
## EPIC P1 (#19) · Issue #27 + #28 — Mold core (BE): migration · entity · CRUD · list · detail

> **Ánh xạ issue:** Task 5–7 + **phần List/Detail** của Task 8–11 → **#27 (Xem khuôn, 08–09/07)**; **phần Create/Update/Delete** của Task 8–11 → **#28 (Thêm/Sửa/Xóa, 10–13/07)**. Mỗi task dưới đây ghi rõ step nào thuộc issue nào.
>
> Hết phần này: GET/POST/PUT/DELETE `/molds` + `/molds/{id}` chạy thật trên H2 test, RBAC + validate + 409 trùng code đầy đủ. Demoable qua integration test.

### Task 5: Migration `molds` + test DB mirror + seed permissions/routes

**Files:**
- Create: `mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260627100000_create_molds.sql`
- Modify: `application/api/src/test/resources/schema.sql`
- Modify: `application/api/src/test/resources/data.sql`

**Interfaces:**
- Produces: bảng `molds` (cột theo §4.1) + index `stage`, `customer`, unique `code`. Test DB có sẵn bảng + 2 mold seed (id 1,2) + permissions `mold.*` (id 4..7) cấp cho role ADMIN (full) và USER (chỉ `mold.view`).

- [ ] **Step 1: Tạo migration `20260627100000_create_molds.sql`** (style theo `20221013045051_create_main_tables.sql`)

```sql
-- // create_molds

CREATE TABLE IF NOT EXISTS molds (
    mold_id              BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    code                 VARCHAR(100) NOT NULL UNIQUE,
    name                 VARCHAR(255) NOT NULL,
    customer             VARCHAR(255),
    model                VARCHAR(255),
    hi_code              VARCHAR(100),
    die_no               VARCHAR(100),
    type                 VARCHAR(100),
    cavity               INT,
    gate_type            VARCHAR(100),
    hot_runner           INT,
    water_screw          VARCHAR(100),
    oil_valve            INT,
    weight               DECIMAL(10,2),
    sprue_dia            VARCHAR(100),
    locating_ring        INT,
    size                 VARCHAR(100),
    surface              VARCHAR(100),
    insert_sets          INT,
    lifters              INT,
    sliders              INT,
    date_pins            INT,
    connectors           INT,
    gas_coils            INT,
    date_year            INT,
    date_month           INT,
    date_day             INT,
    mold_temp            VARCHAR(100),
    plastic_color        VARCHAR(100),
    plastic_prop         VARCHAR(100),
    core_material        VARCHAR(100),
    special_note         TEXT,
    receive_date         DATE,
    hsk_class            VARCHAR(50),
    hsk_pos              VARCHAR(100),
    mold_pos             VARCHAR(100),
    condition            VARCHAR(100),
    status               VARCHAR(100),
    stage                VARCHAR(20) NOT NULL DEFAULT 'develop',
    warranty_shots       BIGINT,
    total_shots          BIGINT NOT NULL DEFAULT 0,
    last_prod_date       DATE,
    last_maint_date      DATE,
    shots_at_last_maint  BIGINT,
    shots_after_maint    BIGINT,
    maint_shot_threshold BIGINT NOT NULL DEFAULT 100000,
    max_maint_days       INT NOT NULL DEFAULT 240,
    maint_note           TEXT,
    note                 TEXT,
    created_by           VARCHAR(50),
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by           VARCHAR(50),
    updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag             SMALLINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS molds_stage_idx    ON molds (stage)    WHERE del_flag = 0;
CREATE INDEX IF NOT EXISTS molds_customer_idx ON molds (customer) WHERE del_flag = 0;

-- Dynamic authz: route -> mold.* (path pattern khớp lookupPath sau context-path /api/v1).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/api/v1/molds',                'mold.view'),
    ('GET',    '/api/v1/molds/{id}',           'mold.view'),
    ('GET',    '/api/v1/molds/{id}/overview',  'mold.view'),
    ('POST',   '/api/v1/molds',                'mold.create'),
    ('PUT',    '/api/v1/molds/{id}',           'mold.edit'),
    ('DELETE', '/api/v1/molds/{id}',           'mold.delete')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (
    SELECT 1 FROM route_permissions rp
    WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p
);

-- //@UNDO

DELETE FROM route_permissions WHERE path_pattern LIKE '/api/v1/molds%';
DROP TABLE molds;
```

> **Reserved-word note:** `type`, `size`, `condition`, `status` là non-reserved trong Postgres → OK. Nếu H2 (PostgreSQL mode) báo lỗi cột nào, bọc `"..."` ở schema.sql. Generated mapper tự escape qua `getEscapedColumnName()`.

> **Permissions `mold.*` đã được seed** ở migration `20260626000000_sso_identity_refactor.sql` (prod) — KHÔNG seed lại ở đây, chỉ seed route_permissions.

- [ ] **Step 2: Mirror bảng `molds` vào test `schema.sql`** (đặt cạnh các CREATE TABLE khác; bỏ `WHERE del_flag=0` ở index vì H2 không hỗ trợ partial index — theo cách đã làm cho user_permissions)

```sql
CREATE TABLE molds (
    mold_id              BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    code                 VARCHAR(100) NOT NULL UNIQUE,
    name                 VARCHAR(255) NOT NULL,
    customer             VARCHAR(255),
    model                VARCHAR(255),
    hi_code              VARCHAR(100),
    die_no               VARCHAR(100),
    type                 VARCHAR(100),
    cavity               INT,
    gate_type            VARCHAR(100),
    hot_runner           INT,
    water_screw          VARCHAR(100),
    oil_valve            INT,
    weight               DECIMAL(10,2),
    sprue_dia            VARCHAR(100),
    locating_ring        INT,
    size                 VARCHAR(100),
    surface              VARCHAR(100),
    insert_sets          INT, lifters INT, sliders INT, date_pins INT,
    connectors           INT, gas_coils INT,
    date_year            INT, date_month INT, date_day INT,
    mold_temp            VARCHAR(100),
    plastic_color        VARCHAR(100),
    plastic_prop         VARCHAR(100),
    core_material        VARCHAR(100),
    special_note         TEXT,
    receive_date         DATE,
    hsk_class            VARCHAR(50),
    hsk_pos              VARCHAR(100),
    mold_pos             VARCHAR(100),
    condition            VARCHAR(100),
    status               VARCHAR(100),
    stage                VARCHAR(20) NOT NULL DEFAULT 'develop',
    warranty_shots       BIGINT,
    total_shots          BIGINT NOT NULL DEFAULT 0,
    last_prod_date       DATE, last_maint_date DATE,
    shots_at_last_maint  BIGINT, shots_after_maint BIGINT,
    maint_shot_threshold BIGINT NOT NULL DEFAULT 100000,
    max_maint_days       INT NOT NULL DEFAULT 240,
    maint_note           TEXT, note TEXT,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX molds_stage_idx ON molds (stage);
CREATE INDEX molds_customer_idx ON molds (customer);
```

- [ ] **Step 3: Seed test data trong `data.sql`** (thêm permissions mold.* + grant + 2 mold rows)

```sql
-- Mold permissions (ids 4..7 nối tiếp 1..3 đã có)
INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (4, 'mold.view',   'Xem khuôn',  'system', 'system'),
       (5, 'mold.create', 'Thêm khuôn', 'system', 'system'),
       (6, 'mold.edit',   'Sửa khuôn',  'system', 'system'),
       (7, 'mold.delete', 'Xóa khuôn',  'system', 'system');

-- ADMIN (role 1): full mold.*; USER (role 2): chỉ mold.view
INSERT INTO role_permissions (role_id, permission_id) VALUES
    (1, 4), (1, 5), (1, 6), (1, 7),
    (2, 4);

INSERT INTO molds (mold_id, code, name, customer, model, stage, total_shots,
                   shots_after_maint, maint_shot_threshold, max_maint_days, created_by, updated_by)
VALUES (1, 'K_TEST-001', 'Khuôn test 1', 'Denso',   'V353', 'production',  50000, 50000, 100000, 240, 'system', 'system'),
       (2, 'K_TEST-002', 'Khuôn test 2', 'Stanley', 'A12',  'develop',         0,     0, 100000, 240, 'system', 'system');
```

> **route_permissions ở test**: KHÔNG bắt buộc seed cho `/molds` vì test profile `fail-fast-on-missing=false` (route chưa khai vẫn lọt filter), RBAC do `@PreAuthorize` enforce. Test 403 dựa vào quyền hiệu lực của token (HP0002 chỉ có mold.view).

- [ ] **Step 4: Verify migration up trên Postgres local** (cần DB sống — bước thủ công của dev)

Run (cwd `mold-profile-be/mybatis-schema-migration`): `./migrate.sh local up` rồi `./migrate.sh local status`
Expected: `20260627100000_create_molds` ở trạng thái applied; `\d molds` thấy bảng.

- [ ] **Step 5: Commit**

```bash
git add mybatis-schema-migration/src/main/resources/vn/htmp/moldprofile/migration/scripts/20260627100000_create_molds.sql application/api/src/test/resources/schema.sql application/api/src/test/resources/data.sql
git commit -m "feat(be): molds table migration + H2 test mirror + mold.* perms/routes seed"
```

---

### Task 6: Generate `Mold` entity + mapper

**Files:**
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Generated (không viết tay): `entity/.../entity/generator/Mold.java` + `MoldCriteria.java`; `persistence/.../dao/generator/MoldMapper.java` + `.xml`

**Interfaces:**
- Produces: `Mold` (POJO + `Mold.Column.<field>` enum), `MoldMapper` (`insertSelective`, `selectByExample`, `selectOneByExample`, `selectByPrimaryKey`, `updateByPrimaryKeySelective`, `countByExample`...), `MoldCriteria` (`createCriteria().andDelFlagEqualTo(...)`, `andCodeEqualTo(...)`, `andMoldIdEqualTo(...)`).

- [ ] **Step 1: Thêm `<table>` vào `generatorConfig.xml`** (cạnh các table khác)

```xml
<table tableName="molds" domainObjectName="Mold" mapperName="MoldMapper">
    <generatedKey column="mold_id" sqlStatement="JDBC" identity="true"/>
</table>
```

- [ ] **Step 2: Generate** (cần DB sống có bảng `molds` từ Task 5)

Run (cwd `mold-profile-be/mybatis-generator`): `mvn mybatis-generator:generate`
Expected: sinh `Mold.java`, `MoldCriteria.java`, `MoldMapper.java` + `MoldMapper.xml`.

- [ ] **Step 3: Verify build entity + persistence**

Run (cwd `mold-profile-be`): `mvn -q -pl entity,persistence -am compile`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Commit** (commit cả code generated)

```bash
git add entity/src/main/java/vn/htmp/moldprofile/entity/generator/Mold*.java persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/generator/MoldMapper.* mybatis-generator/src/main/resources/generatorConfig.xml
git commit -m "feat(be): generate Mold entity + mapper (mybatis-generator)"
```

---

### Task 7: `CustomMoldMapper` — list keyword + stage filter

**Files:**
- Create: `persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldMapper.java`
- Create: `persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldMapper.xml`

> Generated `Criteria` không gói được điều kiện `(code OR name OR model OR customer) AND del_flag=0 AND stage=?` (oredCriteria là OR cấp cao nhất, phá nhóm AND). Dùng custom mapper. Mapper extends generated → MyBatis tự resolve về namespace cha; resultMap tái dùng `BaseResultMap` của generated qua FQN.

**Interfaces:**
- Produces: `interface CustomMoldMapper extends MoldMapper { List<Mold> findList(@Param("keyword") String keyword, @Param("stage") String stage); }`. Trả về `Mold` đầy đủ cột, lọc `del_flag=0`, keyword ILIKE 4 cột (null = bỏ qua), stage equal (null = bỏ qua), order by `updated_at DESC`. Dùng với `PageHelper.startPage(...).doSelectPage(...)`.

- [ ] **Step 1: Tạo interface**

```java
package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.util.List;

/** Query khuôn đa điều kiện không biểu diễn được bằng generated Criteria. */
public interface CustomMoldMapper extends MoldMapper {
    List<Mold> findList(@Param("keyword") String keyword, @Param("stage") String stage);
}
```

- [ ] **Step 2: Tạo XML** (namespace = interface; resultMap trỏ về BaseResultMap generated)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMapper">

    <select id="findList"
            resultMap="vn.htmp.moldprofile.persistence.dao.generator.MoldMapper.BaseResultMap">
        SELECT *
        FROM molds
        WHERE del_flag = 0
        <if test="stage != null and stage != ''">
            AND stage = #{stage}
        </if>
        <if test="keyword != null and keyword != ''">
            AND (
                code ILIKE '%' || #{keyword} || '%'
                OR name ILIKE '%' || #{keyword} || '%'
                OR model ILIKE '%' || #{keyword} || '%'
                OR customer ILIKE '%' || #{keyword} || '%'
            )
        </if>
        ORDER BY updated_at DESC
    </select>
</mapper>
```

> **H2 note:** `ILIKE` được H2 (PostgreSQL mode) hỗ trợ. Nếu test fail, đổi sang `LOWER(col) LIKE LOWER(...)`. Verify ở Task 11.

- [ ] **Step 3: Verify build**

Run: `mvn -q -pl persistence -am compile`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Commit**

```bash
git add persistence/src/main/java/vn/htmp/moldprofile/persistence/dao/custom/CustomMoldMapper.*
git commit -m "feat(be): CustomMoldMapper.findList (keyword OR-search + stage filter)"
```

---

### Task 8: DTO layer (list/create/update/response/detail)

> **Issue:** Step 1 (MoldListRequest/Dxo), Step 4 (MoldResponse/MoldData), Step 5 (MoldListResponse) → **#27**. Step 2 (MoldCreateRequest/Dxo), Step 3 (MoldUpdateRequest/Dxo) → **#28**.

**Files (tạo dưới `dto/.../dto/mold/`):**
- `request/MoldListRequest.java`, `request/MoldCreateRequest.java`, `request/MoldUpdateRequest.java`
- `dxo/MoldListDxo.java`, `dxo/MoldCreateDxo.java`, `dxo/MoldUpdateDxo.java`
- `response/MoldResponse.java` (single, có nested `MoldData` đầy đủ field — dùng cho create/update/detail), `response/MoldListResponse.java` (list rút gọn cột)
- Thêm regex/constant nếu cần ở `framework/validation/ValidationPatterns.java`

**Interfaces:**
- Consumes: `Mold` (entity), `PaginatedListRequest/Dxo`, `PageMeta`, `Page<Mold>`, `EMoldStage`.
- Produces:
  - `MoldListRequest extends PaginatedListRequest { String keyword; String stage; MoldListDxo toDxo(); }`
  - `MoldCreateRequest extends REQUEST { ... validated fields ...; MoldCreateDxo toDxo(); }`
  - `MoldUpdateRequest extends REQUEST { Long moldId (set bởi controller từ path); ...; MoldUpdateDxo toDxo(); }`
  - `MoldCreateDxo/MoldUpdateDxo extends DXO { ...; Mold toEntity(); }`
  - `MoldResponse.of(Mold) -> MoldResponse` (field `data` = `MoldData` đầy đủ)
  - `MoldListResponse.of(Page<Mold>) -> { data: List<MoldListData>, page: PageMeta }`

- [ ] **Step 1: `MoldListRequest` + `MoldListDxo`** (mẫu theo `RoutePermissionListRequest`)

```java
// dto/mold/request/MoldListRequest.java
package vn.htmp.moldprofile.dto.mold.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListRequest;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class MoldListRequest extends PaginatedListRequest {

    @Schema(description = "Tìm theo mã/tên/model/khách hàng", example = "K_TEST")
    private String keyword;

    @Schema(description = "Lọc theo giai đoạn", example = "production")
    private String stage;

    @Override
    public MoldListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        MoldListDxo dxo = new MoldListDxo();
        dxo.setPageNum(getPageNum());
        dxo.setPageSize(getPageSize());
        dxo.setKeyword(keyword);
        dxo.setStage(stage);
        return dxo;
    }
}
```

```java
// dto/mold/dxo/MoldListDxo.java
package vn.htmp.moldprofile.dto.mold.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListDxo;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
@EqualsAndHashCode(callSuper = true)
public class MoldListDxo extends PaginatedListDxo {
    private String keyword;
    private String stage;

    @Override
    public <T extends PRM> T toPrm() { return null; }
}
```

- [ ] **Step 2: `MoldCreateRequest` + `MoldCreateDxo`** (validate §15; field NMD/bảo trì §8.1/§8.2; dropdown free-text nên không enum hoá ngoài stage)

```java
// dto/mold/request/MoldCreateRequest.java
package vn.htmp.moldprofile.dto.mold.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;

import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldCreateRequest extends REQUEST {

    @NotBlank @Size(max = 100)
    private String code;

    @NotBlank @Size(max = 255)
    private String name;

    @NotBlank
    private String customer;

    private String model;
    private String hiCode;
    private String dieNo;
    private String type;
    private Integer cavity;
    private String gateType;
    private Integer hotRunner;
    private String waterScrew;
    private Integer oilValve;
    private BigDecimal weight;
    private String sprueDia;
    private Integer locatingRing;
    private String size;
    private String surface;
    private Integer insertSets;
    private Integer lifters;
    private Integer sliders;
    private Integer datePins;
    private Integer connectors;
    private Integer gasCoils;
    private Integer dateYear;
    private Integer dateMonth;
    private Integer dateDay;
    private String moldTemp;
    private String plasticColor;
    private String plasticProp;
    private String coreMaterial;
    private String specialNote;
    private Date receiveDate;
    private String hskClass;
    private String hskPos;
    private String moldPos;
    private String condition;
    private String status;
    private Long warrantyShots;

    @NotNull @Positive
    private Long maintShotThreshold = 100000L;

    @NotNull @Min(1) @Max(730)
    private Integer maxMaintDays = 240;

    private String maintNote;
    private String note;

    @Override
    public MoldCreateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        MoldCreateDxo dxo = new MoldCreateDxo();
        org.apache.commons.beanutils.BeanUtils.copyProperties(dxo, this);
        return dxo;
    }
}
```

> **`BeanUtils.copyProperties`** (commons-beanutils — đã có transitively; nếu chưa, dùng Spring `org.springframework.beans.BeanUtils.copyProperties(this, dxo)`). Kiểm tra dependency ở Step build; ưu tiên Spring `BeanUtils` (no extra dep): `org.springframework.beans.BeanUtils.copyProperties(this, dxo);`.

```java
// dto/mold/dxo/MoldCreateDxo.java
package vn.htmp.moldprofile.dto.mold.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EMoldStage;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldCreateDxo extends DXO {
    private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
            sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
            specialNote, hskClass, hskPos, moldPos, condition, status, maintNote, note;
    private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
            datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
    private BigDecimal weight;
    private Long warrantyShots, maintShotThreshold;
    private Date receiveDate;

    /** Khuôn mới luôn ở giai đoạn develop (spec §5). Audit do AuditInterceptor điền. */
    public Mold toEntity() {
        Mold m = new Mold();
        org.springframework.beans.BeanUtils.copyProperties(this, m);
        m.setStage(EMoldStage.DEVELOP.getCode());
        m.setTotalShots(0L);
        m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return m;
    }

    @Override
    public <T extends PRM> T toPrm() { return null; }
}
```

- [ ] **Step 3: `MoldUpdateRequest` + `MoldUpdateDxo`** (giống create nhưng KHÔNG đổi stage; có `moldId` set từ path; `code` vẫn validate unique ở service)

```java
// dto/mold/request/MoldUpdateRequest.java — giống MoldCreateRequest nhưng thêm:
//   private Long moldId;   // controller set từ @PathVariable, KHÔNG @NotNull (client không gửi)
//   toDxo() copy thêm moldId; trả MoldUpdateDxo.
// dto/mold/dxo/MoldUpdateDxo.java — giống MoldCreateDxo + field moldId;
//   toEntity() KHÔNG set stage/totalShots (giữ nguyên giá trị hiện có), set moldId + delFlag NOT_DELETED.
```

> Viết đầy đủ field y như Task 8 Step 2/Step 2-dxo (lặp lại để người đọc out-of-order không thiếu) — chỉ khác: thêm `private Long moldId;`, bỏ default `stage`/`totalShots` trong `toEntity()`.

- [ ] **Step 4: `MoldResponse`** (single — field đầy đủ; dùng cho create/update/detail)

```java
// dto/mold/response/MoldResponse.java
package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

@Data
public class MoldResponse extends RESPONSE {

    @JsonProperty("data")
    private MoldData data;

    public static MoldResponse of(Mold m) {
        MoldResponse r = new MoldResponse();
        MoldData d = new MoldData();
        BeanUtils.copyProperties(m, d);   // copy mọi field trùng tên + audit
        r.setData(d);
        return r;
    }

    /** Toàn bộ field khuôn (đầy đủ cho tab Tổng quan). */
    @Data
    public static class MoldData {
        private Long moldId;
        private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
                sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
                specialNote, hskClass, hskPos, moldPos, condition, status, stage, maintNote, note;
        private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
                datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
        private java.math.BigDecimal weight;
        private Long warrantyShots, totalShots, shotsAtLastMaint, shotsAfterMaint, maintShotThreshold;
        private java.util.Date receiveDate, lastProdDate, lastMaintDate, createdAt, updatedAt;
        private String createdBy, updatedBy;
    }
}
```

- [ ] **Step 5: `MoldListResponse`** (list rút gọn — cột bảng §3.2 + field thô cho gauge maint)

```java
// dto/mold/response/MoldListResponse.java
package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.PageMeta;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class MoldListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<MoldListData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static MoldListResponse of(Page<Mold> page) {
        MoldListResponse r = new MoldListResponse();
        r.setData(page.getResult().stream().map(MoldListData::of).collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }

    @Data
    public static class MoldListData {
        private Long moldId;
        private String code, name, customer, model, stage, condition;
        private Long totalShots, shotsAfterMaint, maintShotThreshold;
        private java.util.Date lastMaintDate;
        private Integer maxMaintDays;

        public static MoldListData of(Mold m) {
            MoldListData d = new MoldListData();
            d.setMoldId(m.getMoldId());
            d.setCode(m.getCode());
            d.setName(m.getName());
            d.setCustomer(m.getCustomer());
            d.setModel(m.getModel());
            d.setStage(m.getStage());
            d.setCondition(m.getCondition());
            d.setTotalShots(m.getTotalShots());
            d.setShotsAfterMaint(m.getShotsAfterMaint());
            d.setMaintShotThreshold(m.getMaintShotThreshold());
            d.setLastMaintDate(m.getLastMaintDate());
            d.setMaxMaintDays(m.getMaxMaintDays());
            return d;
        }
    }
}
```

- [ ] **Step 6: Build dto**

Run: `mvn -q -pl dto -am compile`
Expected: BUILD SUCCESS.

- [ ] **Step 7: Commit**

```bash
git add dto/src/main/java/vn/htmp/moldprofile/dto/mold/
git commit -m "feat(be): Mold DTO layer (list/create/update request+dxo+response)"
```

---

### Task 9: `MoldService` interface + impl

> **Issue:** `listMolds`/`getMold` + helper `findActiveOrThrow` → **#27**. `createMold`/`updateMold`/`deleteMold` + helper `ensureCodeFree` → **#28**. (Interface khai đủ 5 method ngay; impl phần write có thể thêm ở #28.)

**Files:**
- Create: `business/business-interface/src/main/java/vn/htmp/moldprofile/business/service/mold/MoldService.java`
- Create: `business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/MoldServiceImpl.java`

**Interfaces:**
- Consumes: `MoldMapper`, `CustomMoldMapper`, `MoldCriteria`, DXOs, `Mold`, `PageHelper`, `ServiceException`, `EDeleteFlag`.
- Produces:
  - `Page<Mold> listMolds(MoldListDxo dxo)`
  - `Mold getMold(Long moldId)` — 404 nếu không có/đã xóa
  - `Mold createMold(MoldCreateDxo dxo)` — 409 nếu trùng code
  - `Mold updateMold(MoldUpdateDxo dxo)` — 404 nếu không có; 409 nếu đổi code trùng
  - `void deleteMold(Long moldId)` — soft delete, 404 nếu không có

- [ ] **Step 1: Interface**

```java
package vn.htmp.moldprofile.business.service.mold;

import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldUpdateDxo;
import vn.htmp.moldprofile.entity.generator.Mold;

public interface MoldService {
    Page<Mold> listMolds(MoldListDxo dxo);
    Mold getMold(Long moldId);
    Mold createMold(MoldCreateDxo dxo);
    Mold updateMold(MoldUpdateDxo dxo);
    void deleteMold(Long moldId);
}
```

- [ ] **Step 2: Impl**

```java
package vn.htmp.moldprofile.business.service.impl.mold;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldUpdateDxo;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

@Slf4j
@Service
@AllArgsConstructor
public class MoldServiceImpl extends AbstractBaseService implements MoldService {

    private final MoldMapper moldMapper;
    private final CustomMoldMapper customMoldMapper;

    @Override
    public Page<Mold> listMolds(MoldListDxo dxo) {
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> customMoldMapper.findList(dxo.getKeyword(), dxo.getStage()));
    }

    @Override
    public Mold getMold(Long moldId) {
        Mold m = findActiveOrThrow(moldId);
        return m;
    }

    @Override
    @Transactional
    public Mold createMold(MoldCreateDxo dxo) {
        ensureCodeFree(dxo.getCode(), null);
        Mold entity = dxo.toEntity();
        moldMapper.insertSelective(entity);
        log.info("MoldCreated moldId={} code={}", entity.getMoldId(), entity.getCode());
        return moldMapper.selectByPrimaryKey(entity.getMoldId());
    }

    @Override
    @Transactional
    public Mold updateMold(MoldUpdateDxo dxo) {
        Mold current = findActiveOrThrow(dxo.getMoldId());
        if (!current.getCode().equals(dxo.getCode())) {
            ensureCodeFree(dxo.getCode(), dxo.getMoldId());
        }
        Mold entity = dxo.toEntity();           // đã có moldId, KHÔNG đổi stage/totalShots
        moldMapper.updateByPrimaryKeySelective(entity);
        log.info("MoldUpdated moldId={} code={}", entity.getMoldId(), entity.getCode());
        return moldMapper.selectByPrimaryKey(dxo.getMoldId());
    }

    @Override
    @Transactional
    public void deleteMold(Long moldId) {
        findActiveOrThrow(moldId);
        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);
        log.info("MoldDeleted moldId={}", moldId);
    }

    /** Lấy khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private Mold findActiveOrThrow(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Mold m = moldMapper.selectOneByExample(c);
        if (m == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
        return m;
    }

    /** 409 nếu code đã tồn tại ở khuôn active khác. */
    private void ensureCodeFree(String code, Long excludeMoldId) {
        MoldCriteria c = new MoldCriteria();
        MoldCriteria.Criteria crit = c.createCriteria()
                .andCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (excludeMoldId != null) {
            crit.andMoldIdNotEqualTo(excludeMoldId);
        }
        if (moldMapper.countByExample(c) > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Mold code already exists: " + code, "ECONFLICT");
        }
    }
}
```

- [ ] **Step 3: Build business**

Run: `mvn -q -pl business/business-implementation -am compile`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Commit**

```bash
git add business/business-interface/src/main/java/vn/htmp/moldprofile/business/service/mold/ business/business-implementation/src/main/java/vn/htmp/moldprofile/business/service/impl/mold/
git commit -m "feat(be): MoldService CRUD (list/get/create/update/soft-delete) + conflict/404"
```

---

### Task 10: `MoldController` + `endpoint.yml`

> **Issue:** handler `list` + `detail` (+ endpoint.yml `list`/`detail`/`overview`) → **#27**. handler `create`/`update`/`delete` (+ endpoint.yml `create`/`update`/`delete`) → **#28**.

**Files:**
- Create: `application/api/src/main/java/vn/htmp/moldprofile/api/controller/mold/MoldController.java`
- Modify: `application/api/src/main/resources/endpoint.yml`

**Interfaces:**
- Consumes: `MoldService`, REQUESTs, `bindingResultWithValidate`, response factories.
- Produces: REST endpoints `/molds` (GET/POST), `/molds/{id}` (GET/PUT/DELETE) với `@PreAuthorize` mold.*.

- [ ] **Step 1: Thêm block `endpoint.mold` vào `endpoint.yml`**

```yaml
endpoint:
  mold:
    list:     /molds
    detail:   /molds/{id}
    overview: /molds/{id}/overview
    create:   /molds
    update:   /molds/{id}
    delete:   /molds/{id}
```

- [ ] **Step 2: Controller**

```java
package vn.htmp.moldprofile.api.controller.mold;

import com.github.pagehelper.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.dto.mold.request.MoldCreateRequest;
import vn.htmp.moldprofile.dto.mold.request.MoldListRequest;
import vn.htmp.moldprofile.dto.mold.request.MoldUpdateRequest;
import vn.htmp.moldprofile.dto.mold.response.MoldListResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldResponse;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "MoldController", description = "Quản lý khuôn (CRUD + danh sách + chi tiết)")
@RestController
@AllArgsConstructor
public class MoldController extends AbstractBaseController {

    private final MoldService moldService;

    @Operation(summary = "Danh sách khuôn (paginate + filter)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<MoldListResponse> list(@Valid MoldListRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<Mold> page = (Page<Mold>) bindingResultWithValidate(bindingResult, request, moldService::listMolds);
        return ResponseEntity.ok(MoldListResponse.of(page));
    }

    @Operation(summary = "Chi tiết khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.detail}")
    public ResponseEntity<MoldResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(MoldResponse.of(moldService.getMold(id)));
    }

    @Operation(summary = "Tạo khuôn (stage=develop)")
    @PreAuthorize("hasAuthority('mold.create')")
    @PostMapping(value = "${endpoint.mold.create}")
    public ResponseEntity<MoldResponse> create(@Valid @RequestBody MoldCreateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Mold created = (Mold) bindingResultWithValidate(bindingResult, request, moldService::createMold);
        return ResponseEntity.status(HttpStatus.CREATED).body(MoldResponse.of(created));
    }

    @Operation(summary = "Sửa khuôn")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PutMapping(value = "${endpoint.mold.update}")
    public ResponseEntity<MoldResponse> update(@PathVariable("id") Long id,
                                               @Valid @RequestBody MoldUpdateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setMoldId(id);
        Mold updated = (Mold) bindingResultWithValidate(bindingResult, request, moldService::updateMold);
        return ResponseEntity.ok(MoldResponse.of(updated));
    }

    @Operation(summary = "Xóa mềm khuôn")
    @PreAuthorize("hasAuthority('mold.delete')")
    @DeleteMapping(value = "${endpoint.mold.delete}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        moldService.deleteMold(id);
        return ResponseEntity.noContent().build();
    }
}
```

- [ ] **Step 3: Build api**

Run: `mvn -q -pl application/api -am compile -DskipTests`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Commit**

```bash
git add application/api/src/main/java/vn/htmp/moldprofile/api/controller/mold/MoldController.java application/api/src/main/resources/endpoint.yml
git commit -m "feat(be): MoldController CRUD endpoints (/molds) + endpoint.yml + RBAC"
```

---

### Task 11: `MoldControllerIntegrationTest`

> **Issue:** `list_paginated_and_filtered`, `detail_ok_and_notfound` → **#27**. `create_then_conflict_then_validation`, `rbac_viewer_cannot_create`, `update_and_softdelete` → **#28**.

**Files:**
- Create: `application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/MoldControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `MockMvc`, `JwtTokenService` (mint token: `issue(empCode, username, superadmin)`), test seed (HP0001=ADMIN full mold.*, HP0002=USER chỉ mold.view; molds id 1,2).

- [ ] **Step 1: Viết integration test** (cover: list filter+paginate · detail 200/404 · create 201 · validate 400 · conflict 409 · RBAC 403 · update · delete soft)

```java
package vn.htmp.moldprofile.api.controller.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;

    private String admin()  { return tokenService.issue("HP0001", "Admin Test", false); }
    private String viewer() { return tokenService.issue("HP0002", "Normal Test", false); }

    @Test
    void list_paginated_and_filtered() throws Exception {
        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("pageNum", "1").param("pageSize", "10")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.page.total").value(2));

        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("stage", "develop")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].code").value("K_TEST-002"));

        mockMvc.perform(get("/molds").servletPath("/molds")
                        .param("keyword", "TEST-001")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void detail_ok_and_notfound() throws Exception {
        mockMvc.perform(get("/molds/1").servletPath("/molds/1")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("K_TEST-001"));

        mockMvc.perform(get("/molds/9999").servletPath("/molds/9999")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_then_conflict_then_validation() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_NEW-001", "name", "Khuôn mới", "customer", "Denso",
                "maintShotThreshold", 100000, "maxMaintDays", 240));

        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stage").value("develop"))
                .andExpect(jsonPath("$.data.code").value("K_NEW-001"));

        // trùng code -> 409
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isConflict());

        // thiếu code/name/customer -> 400
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rbac_viewer_cannot_create() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_RBAC-1", "name", "n", "customer", "c",
                "maintShotThreshold", 100000, "maxMaintDays", 240));
        mockMvc.perform(post("/molds").servletPath("/molds")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_and_softdelete() throws Exception {
        String body = om.writeValueAsString(Map.of(
                "code", "K_TEST-002", "name", "Đã sửa tên", "customer", "Stanley",
                "maintShotThreshold", 120000, "maxMaintDays", 200));
        mockMvc.perform(put("/molds/2").servletPath("/molds/2")
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Đã sửa tên"))
                .andExpect(jsonPath("$.data.stage").value("develop")); // stage không đổi khi update

        mockMvc.perform(delete("/molds/2").servletPath("/molds/2")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/molds/2").servletPath("/molds/2")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound()); // đã soft-delete
    }
}
```

- [ ] **Step 2: Chạy test → PASS**

Run (cwd `mold-profile-be`): `mvn -q -pl application/api test -Dtest=MoldControllerIntegrationTest`
Expected: PASS (5 tests). Nếu `ILIKE` lỗi trên H2 → sửa CustomMoldMapper.xml sang `LOWER(...) LIKE LOWER(...)` rồi chạy lại.

- [ ] **Step 3: Commit**

```bash
git add application/api/src/test/java/vn/htmp/moldprofile/api/controller/mold/MoldControllerIntegrationTest.java
git commit -m "test(be): MoldController integration (CRUD/list/filter/409/400/403/404)"
```

---
## EPIC P1 (#19) · Issue #27 + #28 — Mold core (FE): list/detail (#27) · form (#28)

> **Ánh xạ issue:** Task 12–14 (đồng bộ entity, danh sách, chi tiết Tổng quan) → **#27**; Task 15 (form Thêm/Sửa) → **#28**.

> Hết slice này: trang Danh sách (tìm/lọc/phân trang 10 + nút Thêm), Chi tiết (tab Tổng quan read-only + 5 tab placeholder + nút Sửa), Form Thêm/Sửa (Zod) chạy với BE thật (tắt `VITE_USE_MOCK`).

> **Quy ước FE:** `<script setup lang="ts">`, KHÔNG `any`, API qua `features/*/api` (KHÔNG axios trong component), server-state TanStack Query, `createLogger` thay `console`. Tái dùng base components: `DataTable`, `StatusBadge` (`kind="stage"`), `GaugeBar`, `ModalShell`, `PageTabs`. Response BE: list = `{ data: MoldListData[], page: PageMeta }`; single = `{ data: MoldData }`.

### Task 12: Đồng bộ entity `mold` + hằng số dropdown + Zod schema

**Files:**
- Modify: `src/entities/mold/model/mold.ts`
- Create: `src/entities/mold/model/moldStage.ts`
- Create: `src/shared/constants/moldOptions.ts`
- Create: `src/shared/validation/moldSchema.ts`

**Interfaces:**
- Produces: `interface MoldListItem` (khớp `MoldListData` BE), `interface MoldDetail` (khớp `MoldData` BE, mọi field optional trừ id/code/name/stage), `STAGE_OPTIONS`, hằng `MOLD_OPTIONS` (datalist), `moldFormSchema` (Zod) + `MoldFormValues` (z.infer).

- [ ] **Step 1: `moldStage.ts`** — vocab stage khớp BE + label + badge code

```ts
// src/entities/mold/model/moldStage.ts
export type MoldStage = 'develop' | 'handover' | 'production' | 'maintenance' | 'storage'

export const STAGE_LABEL: Record<MoldStage, string> = {
  develop: 'Đang phát triển',
  handover: 'Chờ bàn giao',
  production: 'Đang sản xuất',
  maintenance: 'Đang bảo trì',
  storage: 'Lưu kho',
}

export const STAGE_OPTIONS: { value: MoldStage; label: string }[] =
  (Object.keys(STAGE_LABEL) as MoldStage[]).map((value) => ({ value, label: STAGE_LABEL[value] }))
```

- [ ] **Step 2: `mold.ts`** — thay enum cũ `MoldStatus` bằng `stage`, thêm field detail

```ts
// src/entities/mold/model/mold.ts
import type { MoldStage } from './moldStage'

/** Hàng danh sách (khớp BE MoldListResponse.MoldListData). */
export interface MoldListItem {
  moldId: number
  code: string
  name: string
  customer: string | null
  model: string | null
  stage: MoldStage
  condition: string | null
  totalShots: number | null
  shotsAfterMaint: number | null
  maintShotThreshold: number | null
  lastMaintDate: string | null
  maxMaintDays: number | null
}

/** Chi tiết đầy đủ (khớp BE MoldResponse.MoldData). Field NMD/bảo trì optional. */
export interface MoldDetail {
  moldId: number
  code: string
  name: string
  stage: MoldStage
  customer?: string | null
  model?: string | null
  hiCode?: string | null
  dieNo?: string | null
  type?: string | null
  cavity?: number | null
  gateType?: string | null
  hotRunner?: number | null
  waterScrew?: string | null
  oilValve?: number | null
  weight?: number | null
  sprueDia?: string | null
  locatingRing?: number | null
  size?: string | null
  surface?: string | null
  insertSets?: number | null
  lifters?: number | null
  sliders?: number | null
  datePins?: number | null
  connectors?: number | null
  gasCoils?: number | null
  dateYear?: number | null
  dateMonth?: number | null
  dateDay?: number | null
  moldTemp?: string | null
  plasticColor?: string | null
  plasticProp?: string | null
  coreMaterial?: string | null
  specialNote?: string | null
  receiveDate?: string | null
  hskClass?: string | null
  hskPos?: string | null
  moldPos?: string | null
  condition?: string | null
  status?: string | null
  warrantyShots?: number | null
  totalShots?: number | null
  lastProdDate?: string | null
  lastMaintDate?: string | null
  shotsAtLastMaint?: number | null
  shotsAfterMaint?: number | null
  maintShotThreshold?: number | null
  maxMaintDays?: number | null
  maintNote?: string | null
  note?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}
```

> **Blast radius:** `MoldStatus`/`MOLD_STATUS_META` cũ được `mold-list` mock + `MoldListTable` import. Grep `MoldStatus`, `currentShot`, `MOLD_STATUS_META` và cập nhật mọi nơi (mock fixture, MoldListTable cột). Cập nhật `moldList.mock.ts` fixture sang shape `MoldListItem` (stage thay status).

- [ ] **Step 3: `moldOptions.ts`** — datalist hardcode tạm (CONTEXT §3.8; thay bằng Master Data ở P1a)

```ts
// src/shared/constants/moldOptions.ts
// TODO(P1a): thay bằng Master Data API. Tạm hardcode từ CONTEXT §3.8.
export const MOLD_OPTIONS = {
  customer: ['Denso', 'Panasonic', 'Stanley', 'Sumitomo'],
  moldType: ['Mochi (2 tấm)', '3 tấm', 'Hot runner', 'Stack mold'],
  gateType: ['Side gate', 'Submarine gate', 'Pin gate', 'Valve gate', 'Direct gate'],
  surface: ['Nhám (VDI 24)', 'Bóng gương (SPI A1)', 'Texture/vân', 'Mờ (Matte)'],
  plastic: ['ABS', 'PA66-GF30', 'PC+ABS', 'PMMA', 'POM', 'PC', 'PP-TD20'],
  coreMaterial: ['NAK80', 'SKD61', 'S136', 'STAVAX'],
  hskClass: ['0', '1', '2'],
  location: ['Kệ A', 'Kệ B', 'Kệ C', 'Kệ D', 'Kệ E'],
} as const
```

- [ ] **Step 4: `moldSchema.ts`** — Zod (khớp validate BE §15)

```ts
// src/shared/validation/moldSchema.ts
import { z } from 'zod'

export const moldFormSchema = z.object({
  code: z.string().min(1, 'Mã khuôn bắt buộc').max(100, 'Tối đa 100 ký tự'),
  name: z.string().min(1, 'Tên khuôn bắt buộc').max(255, 'Tối đa 255 ký tự'),
  customer: z.string().min(1, 'Khách hàng bắt buộc'),
  model: z.string().optional(),
  dieNo: z.string().optional(),
  type: z.string().optional(),
  cavity: z.coerce.number().int().nonnegative().optional(),
  gateType: z.string().optional(),
  surface: z.string().optional(),
  size: z.string().optional(),
  weight: z.coerce.number().nonnegative().optional(),
  moldTemp: z.string().optional(),
  plasticColor: z.string().optional(),
  plasticProp: z.string().optional(),
  coreMaterial: z.string().optional(),
  hskClass: z.string().optional(),
  moldPos: z.string().optional(),
  hskPos: z.string().optional(),
  specialNote: z.string().optional(),
  maintShotThreshold: z.coerce.number().int().positive('Phải > 0').default(100000),
  maxMaintDays: z.coerce.number().int().min(1).max(730).default(240),
})

export type MoldFormValues = z.infer<typeof moldFormSchema>
```

- [ ] **Step 5: Type-check FE**

Run (cwd `mold-profile-fe`): `npm run type-check` (hoặc `npx vue-tsc --noEmit`)
Expected: 0 lỗi (sau khi sửa hết blast radius ở Step 2).

- [ ] **Step 6: Commit**

```bash
git add src/entities/mold/ src/shared/constants/moldOptions.ts src/shared/validation/moldSchema.ts src/features/mold-list/
git commit -m "feat(fe): align mold entity to stage vocab + dropdown constants + Zod schema"
```

---

### Task 13: `moldApi` + enhance MoldListPage (search/filter/paginate 10 + Add)

**Files:**
- Modify: `src/features/mold-list/api/moldListApi.ts` (filter params + page size 10)
- Create: `src/features/mold-list/model/useMoldList.ts` (thêm keyword/stage) — hoặc sửa file hiện có
- Modify: `src/features/mold-list/ui/MoldListTable.vue` (cột theo §3.2)
- Modify: `src/pages/MoldListPage.vue`
- Modify: `src/shared/constants/pagination.ts` (KHÔNG đổi DEFAULT_PAGE_SIZE chung; truyền 10 cục bộ cho mold list)

**Interfaces:**
- Consumes: `httpClient`, `MoldListItem`, `PaginatedResponse`, `STAGE_OPTIONS`, `STAGE_LABEL`, `GaugeBar`, `StatusBadge`, `useAuthSession().hasPermission`.
- Produces: `fetchMoldList(params: { pageNum; pageSize; keyword?; stage? })`, `useMoldList(params)`.

- [ ] **Step 1: `moldListApi.ts`** — thêm filter param

```ts
import { httpClient } from '@/shared/api/httpClient'
import type { PaginatedResponse } from '@/shared/api/pagination'
import type { MoldListItem } from '@/entities/mold/model/mold'

export interface MoldListParams {
  pageNum: number
  pageSize: number
  keyword?: string
  stage?: string
}

export async function fetchMoldList(params: MoldListParams): Promise<PaginatedResponse<MoldListItem>> {
  const { data } = await httpClient.get<PaginatedResponse<MoldListItem>>('/molds', { params })
  return data
}
```

> Endpoint đổi từ `/admin/molds` → `/molds` (khớp BE). Bỏ nhánh mock hoặc cập nhật mock theo shape mới nếu vẫn muốn `VITE_USE_MOCK`.

- [ ] **Step 2: `useMoldList`** — nhận keyword/stage reactive, reset trang khi đổi filter

```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, keepPreviousData } from '@tanstack/vue-query'
import { fetchMoldList } from '../api/moldListApi'

const MOLD_PAGE_SIZE = 10

export function useMoldList(
  pageNum: MaybeRefOrGetter<number>,
  keyword: MaybeRefOrGetter<string>,
  stage: MaybeRefOrGetter<string>,
) {
  const params = computed(() => ({
    pageNum: toValue(pageNum),
    pageSize: MOLD_PAGE_SIZE,
    keyword: toValue(keyword) || undefined,
    stage: toValue(stage) || undefined,
  }))

  const query = useQuery({
    queryKey: ['molds', params],
    queryFn: () => fetchMoldList(params.value),
    placeholderData: keepPreviousData,
  })

  return {
    molds: computed(() => query.data.value?.data ?? []),
    page: computed(() => query.data.value?.page),
    pageSize: MOLD_PAGE_SIZE,
    isLoading: query.isLoading,
    isFetching: query.isFetching,
    isError: query.isError,
    refetch: query.refetch,
  }
}
```

- [ ] **Step 3: `MoldListTable.vue`** — cột §3.2 (Mã mono · Tên/Khách+model · Giai đoạn badge · Tình trạng · Tổng shot right · Bảo trì badge+%)

Dùng `DataTable` với `columns` + slot `cell-...`. Cột `stage` render `<StatusBadge kind="stage" :code="row.stage" :label="STAGE_LABEL[row.stage]" />`. Cột `maint` render `<GaugeBar :current="row.shotsAfterMaint ?? 0" :limit="row.maintShotThreshold ?? 1" title="" />` + % text. Click dòng → `router.push({ name: 'mold-detail', params: { id: row.moldId } })`.

```ts
// columns
const columns: DataTableColumn[] = [
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'name', label: 'Tên / Khách hàng' },
  { key: 'stage', label: 'Giai đoạn' },
  { key: 'condition', label: 'Tình trạng' },
  { key: 'totalShots', label: 'Tổng shot', align: 'right' },
  { key: 'maint', label: 'Bảo trì' },
]
```

- [ ] **Step 4: `MoldListPage.vue`** — toolbar (ô tìm + label "X khuôn" + nút "＋ Thêm khuôn") + table + pagination 10/trang; reset trang về 1 khi đổi keyword/stage

```vue
<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useMoldList } from '@/features/mold-list/model/useMoldList'
import MoldListTable from '@/features/mold-list/ui/MoldListTable.vue'
import { STAGE_OPTIONS } from '@/entities/mold/model/moldStage'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'

const router = useRouter()
const { hasPermission } = useAuthSession()

const pageNum = ref(1)
const keyword = ref('')
const stage = ref('')

watch([keyword, stage], () => { pageNum.value = 1 })   // tìm/lọc reset trang 1

const { molds, page, pageSize, isLoading, isFetching } = useMoldList(pageNum, keyword, stage)

function openCreate() {
  router.push({ name: 'mold-create' })   // hoặc mở ModalShell (Task 15)
}
</script>

<template>
  <div class="mx-auto flex min-h-screen max-w-6xl flex-col gap-4 p-6">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <div class="flex items-center gap-2">
        <UInput v-model="keyword" icon="i-lucide-search" placeholder="Tìm mã/tên/model/khách hàng" />
        <USelect v-model="stage" :items="[{ label: 'Tất cả giai đoạn', value: '' }, ...STAGE_OPTIONS]" />
        <span class="text-sm text-muted">{{ page?.total ?? 0 }} khuôn</span>
      </div>
      <UButton v-if="hasPermission('mold.create')" icon="i-lucide-plus" @click="openCreate">Thêm khuôn</UButton>
    </div>

    <MoldListTable :rows="molds" :loading="isLoading || isFetching" />

    <div v-if="page" class="flex items-center justify-end">
      <UPagination v-model:page="pageNum" :total="page.total" :items-per-page="pageSize" />
    </div>
  </div>
</template>
```

- [ ] **Step 5: Verify** type-check + chạy dev với BE thật

Run: `npm run type-check` → 0 lỗi. Sau đó `npm run dev` (BE chạy `localhost:9000`), mở `/molds`, kiểm tra tìm/lọc/phân trang + nút Thêm hiện theo quyền.

- [ ] **Step 6: Commit**

```bash
git add src/features/mold-list/ src/pages/MoldListPage.vue
git commit -m "feat(fe): mold list with search/stage-filter/10-per-page + add button (RBAC)"
```

---

### Task 14: MoldDetailPage — tab Tổng quan (read-only groups) + tab placeholders

**Files:**
- Create: `src/features/mold-detail/api/moldDetailApi.ts`
- Create: `src/features/mold-detail/model/useMoldDetail.ts`
- Create: `src/features/mold-detail/ui/OverviewTab.vue` (+ `FieldGroup.vue` helper)
- Modify: `src/pages/MoldDetailPage.vue`
- Modify: `src/app/router/index.ts` (route `mold-create`, `mold-edit` nếu dùng page-form)

**Interfaces:**
- Consumes: `httpClient`, `MoldDetail`, `STAGE_LABEL`, `StatusBadge`, `PageTabs`, `useAuthSession`.
- Produces: `fetchMoldDetail(id): Promise<MoldDetail>`, `useMoldDetail(id)`.

- [ ] **Step 1: `moldDetailApi.ts`**

```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldDetail } from '@/entities/mold/model/mold'

export async function fetchMoldDetail(id: number): Promise<MoldDetail> {
  const { data } = await httpClient.get<{ data: MoldDetail }>(`/molds/${id}`)
  return data.data
}
```

- [ ] **Step 2: `useMoldDetail.ts`**

```ts
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchMoldDetail } from '../api/moldDetailApi'

export function useMoldDetail(id: MaybeRefOrGetter<number>) {
  const query = useQuery({
    queryKey: ['mold', computed(() => toValue(id))],
    queryFn: () => fetchMoldDetail(toValue(id)),
  })
  return {
    mold: computed(() => query.data.value),
    isLoading: query.isLoading,
    isError: query.isError,
    refetch: query.refetch,
  }
}
```

- [ ] **Step 3: `OverviewTab.vue`** — 7 nhóm field read-only theo §3.3 (Định danh / Thông số / Cơ cấu & date code / Vật liệu & nhựa / Tiếp nhận & vị trí / SX & bảo dưỡng / Lưu ý & ghi chú). Mỗi nhóm = `FieldGroup` (tiêu đề + grid label:value). Section Sản phẩm + File CAD = placeholder ("sẽ build ở Slice 2/3").

```ts
// nhóm field (key khớp MoldDetail) — render label:value, ẩn nếu null
const IDENTITY = [
  ['customer', 'Khách hàng'], ['model', 'Model'], ['code', 'Mã khuôn'],
  ['hiCode', 'Mã HI'], ['name', 'Tên khuôn'], ['dieNo', 'Die no'],
] as const
// ... PARAMS, MECH, MATERIAL, RECEIVE, PRODUCTION, NOTES tương tự theo §3.3
```

- [ ] **Step 4: `MoldDetailPage.vue`** — header (‹ back, tên + StatusBadge stage, mã/khách/model/vị trí, nút Sửa) + `PageTabs` (Tổng quan active; 5 tab placeholder)

```vue
<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useMoldDetail } from '@/features/mold-detail/model/useMoldDetail'
import OverviewTab from '@/features/mold-detail/ui/OverviewTab.vue'
import { STAGE_LABEL } from '@/entities/mold/model/moldStage'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'

const props = defineProps<{ id: string }>()
const router = useRouter()
const { hasPermission } = useAuthSession()
const moldId = computed(() => Number(props.id))
const { mold, isLoading } = useMoldDetail(moldId)

const activeTab = ref('overview')
const tabs = [
  { key: 'overview', label: 'Tổng quan' },
  { key: 'trial', label: 'Thử khuôn' },
  { key: 'handover', label: 'Bàn giao' },
  { key: 'incidents', label: 'Khuôn sự cố' },
  { key: 'maintenance', label: 'Bảo trì' },
  { key: 'docs', label: 'Tài liệu' },
]
</script>

<template>
  <div class="mx-auto max-w-6xl p-6" v-if="mold">
    <UButton variant="ghost" icon="i-lucide-chevron-left" @click="router.push({ name: 'mold-list' })">
      Danh sách khuôn
    </UButton>
    <div class="mt-2 flex items-center justify-between">
      <div>
        <div class="flex items-center gap-2">
          <h1 class="text-xl font-bold">{{ mold.name }}</h1>
          <StatusBadge kind="stage" :code="mold.stage" :label="STAGE_LABEL[mold.stage]" />
        </div>
        <p class="text-sm text-muted">{{ mold.code }} · {{ mold.customer }} · {{ mold.model }} · {{ mold.moldPos }}</p>
      </div>
      <UButton v-if="hasPermission('mold.edit')" @click="router.push({ name: 'mold-edit', params: { id } })">Sửa</UButton>
    </div>

    <PageTabs v-model="activeTab" :tabs="tabs" class="mt-4" />
    <OverviewTab v-if="activeTab === 'overview'" :mold="mold" />
    <div v-else class="p-8 text-center text-muted">Tab này sẽ được build ở phase sau.</div>
  </div>
</template>
```

> `ref` cần import trong `<script setup>`. Dọn import.

- [ ] **Step 5: Verify** type-check + xem `/molds/1` hiển thị đủ nhóm field, badge stage, nút Sửa theo quyền.

- [ ] **Step 6: Commit**

```bash
git add src/features/mold-detail/ src/pages/MoldDetailPage.vue src/app/router/index.ts
git commit -m "feat(fe): mold detail overview tab (read-only field groups) + tab placeholders"
```

---

### Task 15: Form Thêm/Sửa khuôn (ModalShell + VeeValidate + Zod)

**Files:**
- Create: `src/features/mold-form/api/moldFormApi.ts` (create/update)
- Create: `src/features/mold-form/model/useMoldForm.ts`
- Create: `src/features/mold-form/ui/MoldFormModal.vue`
- Modify: `src/pages/MoldListPage.vue` + `src/pages/MoldDetailPage.vue` (mở modal) hoặc tạo page-form + route

**Interfaces:**
- Consumes: `httpClient`, `moldFormSchema`/`MoldFormValues`, `MOLD_OPTIONS`, `ModalShell`, `useQueryClient` (invalidate `['molds']`, `['mold', id]`), `toTypedSchema` (`@vee-validate/zod`), `useForm` (vee-validate).
- Produces: `createMold(values)`, `updateMold(id, values)`, `useMoldForm(mode, id?)`.

- [ ] **Step 1: `moldFormApi.ts`**

```ts
import { httpClient } from '@/shared/api/httpClient'
import type { MoldFormValues } from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold/model/mold'

export async function createMold(values: MoldFormValues): Promise<MoldDetail> {
  const { data } = await httpClient.post<{ data: MoldDetail }>('/molds', values)
  return data.data
}

export async function updateMold(id: number, values: MoldFormValues): Promise<MoldDetail> {
  const { data } = await httpClient.put<{ data: MoldDetail }>(`/molds/${id}`, values)
  return data.data
}
```

- [ ] **Step 2: `useMoldForm.ts`** — VeeValidate + Zod, useMutation + invalidate

```ts
import { useForm } from 'vee-validate'
import { toTypedSchema } from '@vee-validate/zod'
import { useMutation, useQueryClient } from '@tanstack/vue-query'
import { moldFormSchema, type MoldFormValues } from '@/shared/validation/moldSchema'
import { createMold, updateMold } from '../api/moldFormApi'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('mold-form')

export function useMoldForm(mode: 'create' | 'edit', id?: number, initial?: Partial<MoldFormValues>) {
  const qc = useQueryClient()
  const { handleSubmit, errors, values, setValues, isSubmitting } = useForm<MoldFormValues>({
    validationSchema: toTypedSchema(moldFormSchema),
    initialValues: initial,
  })

  const mutation = useMutation({
    mutationFn: (v: MoldFormValues) => (mode === 'edit' && id ? updateMold(id, v) : createMold(v)),
    onSuccess: (saved) => {
      log.info('saved', { mode, moldId: saved.moldId, code: saved.code })
      qc.invalidateQueries({ queryKey: ['molds'] })
      if (id) qc.invalidateQueries({ queryKey: ['mold', id] })
    },
  })

  const onSubmit = handleSubmit((v) => mutation.mutateAsync(v))
  return { errors, values, setValues, isSubmitting, onSubmit, isSaving: mutation.isPending, error: mutation.error }
}
```

- [ ] **Step 3: `MoldFormModal.vue`** — `ModalShell` chứa form theo section §4.1; dropdown = `<input>`+`<datalist>` từ `MOLD_OPTIONS`; hiển thị inline error + loading; Sửa = preload `MoldDetail`

Sections: "Thông tin khuôn (NMD)", "Thông số bảo trì". Field-binding qua `useField` hoặc `v-model` + `values`. Mỗi field dropdown:

```vue
<input list="opt-customer" v-bind="customerAttrs" />
<datalist id="opt-customer"><option v-for="o in MOLD_OPTIONS.customer" :key="o" :value="o" /></datalist>
```

- [ ] **Step 4: Wire mở form** từ nút "＋ Thêm khuôn" (list) và nút "Sửa" (detail). Sau tạo thành công → điều hướng tới chi tiết khuôn mới; sau sửa → đóng modal + detail tự refresh (đã invalidate).

- [ ] **Step 5: Verify** — type-check; tạo khuôn mới (kiểm tra 201 → vào detail, stage=develop); để trống `code` → thấy lỗi inline (chặn submit); sửa khuôn → field preload + lưu OK.

- [ ] **Step 6: Commit**

```bash
git add src/features/mold-form/ src/pages/MoldListPage.vue src/pages/MoldDetailPage.vue src/app/router/index.ts
git commit -m "feat(fe): mold add/edit form (ModalShell + VeeValidate + Zod + datalist)"
```

---
## EPIC P1 (#19) · Issue #29 — Sản phẩm khuôn + endpoint Overview — 14/07

> Hết slice này: thêm/xóa mã SP của khuôn + `GET /molds/{id}/overview` (mold + products) chạy thật; FE detail có section Sản phẩm (chip add/×) và form có section Sản phẩm.

### Task 16: Migration `mold_products` + generate entity

**Files:**
- Create: `mybatis-schema-migration/.../scripts/20260627100001_create_mold_products.sql`
- Modify: `application/api/src/test/resources/schema.sql`, `data.sql`
- Modify: `mybatis-generator/src/main/resources/generatorConfig.xml`
- Generated: `MoldProduct.java` + `MoldProductCriteria.java` + `MoldProductMapper.{java,xml}`

**Interfaces:** Produces bảng `mold_products(id, mold_id, code, audit, del_flag)` unique `(mold_id, code)` active; entity + mapper generated.

- [ ] **Step 1: Migration**

```sql
-- // create_mold_products

CREATE TABLE IF NOT EXISTS mold_products (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id    BIGINT NOT NULL REFERENCES molds(mold_id),
    code       VARCHAR(100) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS mold_products_uk ON mold_products (mold_id, code) WHERE del_flag = 0;

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/api/v1/molds/{id}/products',        'mold.view'),
    ('POST',   '/api/v1/molds/{id}/products',        'mold.edit'),
    ('DELETE', '/api/v1/molds/{id}/products/{code}', 'mold.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern LIKE '/api/v1/molds/{id}/products%';
DROP TABLE mold_products;
```

- [ ] **Step 2: Test mirror** trong `schema.sql` (index thường, không partial):

```sql
CREATE TABLE mold_products (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id BIGINT NOT NULL,
    code VARCHAR(100) NOT NULL,
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag SMALLINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX mold_products_uk ON mold_products (mold_id, code);
```

Seed `data.sql`: `INSERT INTO mold_products (mold_id, code, created_by, updated_by) VALUES (1, 'SP-001', 'system', 'system'), (1, 'SP-002', 'system', 'system');`

- [ ] **Step 3: generatorConfig** thêm `<table tableName="mold_products" domainObjectName="MoldProduct" mapperName="MoldProductMapper"><generatedKey column="id" sqlStatement="JDBC" identity="true"/></table>`; chạy `migrate.sh local up` → `cd mybatis-generator && mvn mybatis-generator:generate`.

- [ ] **Step 4: Build** `mvn -q -pl entity,persistence -am compile` → SUCCESS.

- [ ] **Step 5: Commit** `git commit -m "feat(be): mold_products table + generated entity + routes seed"`

---

### Task 17: Products service/controller + Overview endpoint

**Files:**
- Create DTO: `dto/mold/product/request/AddProductRequest.java`, `dto/mold/product/response/ProductListResponse.java`
- Create DTO: `dto/mold/response/MoldOverviewResponse.java`
- Create: `business/.../service/mold/MoldProductService.java` + impl `MoldProductServiceImpl.java`
- Modify: `MoldService` + impl (thêm `getOverview`)
- Create: `application/api/.../controller/mold/MoldProductController.java`
- Modify: `MoldController` (thêm handler overview) + `endpoint.yml`

**Interfaces:**
- Produces: `MoldProductService { List<String> listCodes(Long moldId); void addCode(Long moldId, String code); void removeCode(Long moldId, String code); }`; `MoldService.getOverview(Long) -> {Mold, List<String> products}` (qua `MoldOverviewResponse`). Add/remove ensure mold tồn tại (404); add trùng code active → 409.

- [ ] **Step 1: `AddProductRequest`** (`@NotBlank @Size(max=100) String code`, `toDxo()` đơn giản hoặc dùng trực tiếp — vì controller list/add/delete dùng path param + 1 field, có thể dùng REQUEST tối giản). Theo flow: controller `bindingResultWithValidate` cần `service::method` nhận DXO. Tạo `AddProductDxo { Long moldId; String code; }`.

- [ ] **Step 2: `MoldProductServiceImpl`** — inject `MoldProductMapper` + `MoldMapper` (kiểm tra mold tồn tại). `listCodes`: selectByExample criteria moldId+delFlag, map `getCode()`, order by `MoldProduct.Column.code.asc()`. `addCode`: ensure mold active (reuse logic 404 — có thể gọi `MoldService` hoặc tự query), check trùng (countByExample moldId+code+delFlag>0 → 409), insertSelective. `removeCode`: tìm active row → null thì 404, set delFlag DELETED updateByPrimaryKeySelective. Log INFO `MoldProductAdded/Removed moldId code`.

- [ ] **Step 3: `MoldService.getOverview`** (impl): `Mold m = findActiveOrThrow(id)`; `List<String> products = moldProductService.listCodes(id)`; trả về projection/holder. Tạo `MoldOverviewResponse.of(Mold, List<String>)` với `data = { ...MoldData fields..., products }`. (Gauge raw đã nằm trong MoldData: `shotsAfterMaint`, `maintShotThreshold`, `lastMaintDate`, `maxMaintDays` — FE tự tính %; theo open-item #2.)

```java
// MoldOverviewResponse: extends RESPONSE; field data = OverviewData (kế thừa field MoldData + List<String> products).
// of(Mold m, List<String> products): BeanUtils.copyProperties(m, data); data.setProducts(products).
```

- [ ] **Step 4: `MoldProductController`** + overview handler trong `MoldController`

```java
// endpoint.yml: endpoint.mold.products.list/add/delete + đã có overview
@PreAuthorize("hasAuthority('mold.view')")
@GetMapping("${endpoint.mold.products.list}")
public ResponseEntity<ProductListResponse> list(@PathVariable("id") Long id) {
    return ResponseEntity.ok(ProductListResponse.of(productService.listCodes(id)));
}

@PreAuthorize("hasAuthority('mold.edit')")
@PostMapping("${endpoint.mold.products.add}")
public ResponseEntity<Void> add(@PathVariable("id") Long id,
        @Valid @RequestBody AddProductRequest req, BindingResult br) throws ... {
    req.setMoldId(id);
    bindingResultWithValidate(br, req, productService::addCodeDxo);
    return ResponseEntity.status(HttpStatus.CREATED).build();
}

@PreAuthorize("hasAuthority('mold.edit')")
@DeleteMapping("${endpoint.mold.products.delete}")
public ResponseEntity<Void> remove(@PathVariable("id") Long id, @PathVariable("code") String code) {
    productService.removeCode(id, code);
    return ResponseEntity.noContent().build();
}
```

Overview handler trong `MoldController`:
```java
@PreAuthorize("hasAuthority('mold.view')")
@GetMapping("${endpoint.mold.overview}")
public ResponseEntity<MoldOverviewResponse> overview(@PathVariable("id") Long id) {
    return ResponseEntity.ok(moldService.getOverview(id));
}
```

`endpoint.yml` thêm:
```yaml
endpoint:
  mold:
    products:
      list:   /molds/{id}/products
      add:    /molds/{id}/products
      delete: /molds/{id}/products/{code}
```

- [ ] **Step 5: Build** `mvn -q -pl application/api -am compile -DskipTests` → SUCCESS.

- [ ] **Step 6: Commit** `git commit -m "feat(be): mold products CRUD + /molds/{id}/overview endpoint"`

---

### Task 18: Integration test products + overview

**Files:** Create `MoldProductControllerIntegrationTest.java`

- [ ] **Step 1: Test** (admin token): `GET /molds/1/products` → ["SP-001","SP-002"]; `POST /molds/1/products {code:"SP-003"}` → 201; trùng → 409; `DELETE /molds/1/products/SP-003` → 204 rồi list không còn; `GET /molds/1/overview` → `$.data.code=K_TEST-001`, `$.data.products` length ≥2; viewer `POST` → 403; `POST /molds/9999/products` → 404.

- [ ] **Step 2: Run** `mvn -q -pl application/api test -Dtest=MoldProductControllerIntegrationTest` → PASS.

- [ ] **Step 3: Commit** `git commit -m "test(be): mold products + overview integration"`

---

### Task 19: FE — section Sản phẩm (detail + form)

**Files:**
- Create: `src/features/mold-products/api/moldProductApi.ts` (`fetchProducts(id)`, `addProduct(id,code)`, `removeProduct(id,code)`)
- Create: `src/features/mold-products/model/useMoldProducts.ts` (useQuery `['mold-products', id]` + useMutation invalidate)
- Create: `src/features/mold-products/ui/ProductChips.vue` (chip list + input "＋ Thêm SP" + ×)
- Modify: `OverviewTab.vue` (gắn `ProductChips`), `MoldFormModal.vue` (section SP khi tạo: gom local rồi POST sau khi tạo khuôn — hoặc disable tới khi có moldId)

**Interfaces:** Consumes `httpClient`, `useAuthSession().hasPermission('mold.edit')` để ẩn/hiện nút thêm/×.

- [ ] **Step 1: `moldProductApi.ts`**
```ts
export async function fetchProducts(id: number): Promise<string[]> {
  const { data } = await httpClient.get<{ data: string[] }>(`/molds/${id}/products`)
  return data.data
}
export async function addProduct(id: number, code: string): Promise<void> {
  await httpClient.post(`/molds/${id}/products`, { code })
}
export async function removeProduct(id: number, code: string): Promise<void> {
  await httpClient.delete(`/molds/${id}/products/${encodeURIComponent(code)}`)
}
```

- [ ] **Step 2: `useMoldProducts`** — query + 2 mutation (add/remove) cùng `invalidateQueries(['mold-products', id])`; expose `products`, `add`, `remove`, `isMutating`.

- [ ] **Step 3: `ProductChips.vue`** — render chip có nút × (gọi `remove`), input + nút "＋ Thêm SP" (gọi `add`, clear input); ẩn nút khi không có `mold.edit`. Empty state "Chưa có sản phẩm".

- [ ] **Step 4: Gắn vào `OverviewTab`** (section "Danh sách sản phẩm"); trong `MoldFormModal` chế độ tạo: thu mã SP vào mảng local, sau khi `createMold` thành công lặp `addProduct(newId, code)` rồi điều hướng detail.

- [ ] **Step 5: Verify** type-check + thêm/xóa SP trên detail thấy cập nhật ngay (invalidate).

- [ ] **Step 6: Commit** `git commit -m "feat(fe): mold products chips (add/remove) in detail + form"`

---
## EPIC P1 (#19) · Issue #30 — CAD upload bất đồng bộ 2 pha — 15–17/07

> Hết slice này: upload file CAD (pha 1 lưu+STORED, trả ngay `fileId`), pha 2 `@Async` checksum→READY/FAILED; list/status/download/reprocess/delete; FE upload có thanh % + poll trạng thái 1s + nút Retry.

### Task 20: Migration `files` + `mold_cad_files` + generate entities

**Files:**
- Create: `mybatis-schema-migration/.../scripts/20260627100002_create_files_and_mold_cad.sql`
- Modify: test `schema.sql`, `data.sql`; `generatorConfig.xml`
- Generated: `FileEntity`, `MoldCadFile` + Criteria + Mapper

> **Đặt tên entity = `FileEntity`** (tránh đụng `java.io.File`); table vẫn là `files`. Khai generator: `domainObjectName="FileEntity"`.

**Interfaces:** Produces 2 bảng theo §4.3/§4.4 + entity/mapper generated; route_permissions cho `/cad-files*` + `/molds/{id}/cad-files`.

- [ ] **Step 1: Migration**

```sql
-- // create_files_and_mold_cad

CREATE TABLE IF NOT EXISTS files (
    id            BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    original_name VARCHAR(255) NOT NULL,
    storage_path  VARCHAR(512) NOT NULL UNIQUE,
    ext           VARCHAR(16),
    content_type  VARCHAR(100),
    size_bytes    BIGINT,
    status        VARCHAR(16) NOT NULL DEFAULT 'STORED',
    checksum      VARCHAR(64),
    error_message TEXT,
    created_by    VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by    VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag      SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mold_cad_files (
    id         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    mold_id    BIGINT NOT NULL REFERENCES molds(mold_id),
    file_id    BIGINT NOT NULL REFERENCES files(id),
    created_by VARCHAR(50), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50), updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    del_flag   SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS mold_cad_files_mold_idx ON mold_cad_files (mold_id) WHERE del_flag = 0;

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('POST',   '/api/v1/molds/{id}/cad-files',         'mold.edit'),
    ('GET',    '/api/v1/molds/{id}/cad-files',         'mold.view'),
    ('GET',    '/api/v1/cad-files/{fileId}',           'mold.view'),
    ('GET',    '/api/v1/cad-files/{fileId}/download',  'mold.view'),
    ('POST',   '/api/v1/cad-files/{fileId}/reprocess', 'mold.edit'),
    ('DELETE', '/api/v1/cad-files/{fileId}',           'mold.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern LIKE '/api/v1/cad-files%' OR path_pattern LIKE '/api/v1/molds/{id}/cad-files%';
DROP TABLE mold_cad_files;
DROP TABLE files;
```

- [ ] **Step 2: Test mirror** `schema.sql` (2 bảng, index thường); `data.sql` không cần seed file (test tự upload).

- [ ] **Step 3: generatorConfig** thêm 2 `<table>` (`files`→`FileEntity`, `mold_cad_files`→`MoldCadFile`); `migrate.sh local up` → generate.

- [ ] **Step 4: Build** entity,persistence → SUCCESS.

- [ ] **Step 5: Commit** `git commit -m "feat(be): files + mold_cad_files tables + generated entities + routes"`

---

### Task 21: CAD DTO + `CadFileService` + `CadUploadProcessor` + controller

**Files:**
- DTO: `dto/mold/cad/response/CadFileResponse.java` (single status), `CadFileListResponse.java`
- Service: `business/.../service/mold/CadFileService.java` + impl `CadFileServiceImpl.java`
- Async: `business/.../service/impl/mold/CadUploadProcessor.java` (bean tách biệt — tránh self-invocation)
- Custom mapper: `persistence/.../dao/custom/CustomCadFileMapper.{java,xml}` (join mold_cad_files↔files)
- Controller: `application/api/.../controller/mold/CadFileController.java`
- Modify: `endpoint.yml`

**Interfaces:**
- Produces:
  - `CadFileService { CadFileView upload(Long moldId, MultipartFile file); List<CadFileView> list(Long moldId); CadFileView status(Long fileId); Resource download(Long fileId); void reprocess(Long fileId); void delete(Long fileId); }`
  - `CadUploadProcessor.process(Long fileId)` — `@Async("cadUploadExecutor")`, set PROCESSING→checksum SHA-256→READY/FAILED.
  - `CadFileView` = projection/holder (fileId, originalName, ext, sizeBytes, status, checksum, errorMessage, createdAt).

- [ ] **Step 1: `CustomCadFileMapper`** — list file của khuôn

```java
public interface CustomCadFileMapper {
    List<FileEntity> findByMold(@Param("moldId") Long moldId);
}
```
XML: `SELECT f.* FROM files f JOIN mold_cad_files mcf ON mcf.file_id = f.id WHERE mcf.mold_id=#{moldId} AND mcf.del_flag=0 AND f.del_flag=0 ORDER BY f.created_at DESC` (resultMap = `...generator.FileEntityMapper.BaseResultMap`).

- [ ] **Step 2: `CadUploadProcessor`** (pha 2)

```java
package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.framework.enums.EFileStatus;
import vn.htmp.moldprofile.framework.storage.FileStorageService;
import vn.htmp.moldprofile.persistence.dao.generator.FileEntityMapper;

import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;

/**
 * Pha 2 (bất đồng bộ) của upload CAD: PROCESSING -> checksum SHA-256 -> READY | FAILED.
 * Bean TÁCH BIỆT để @Async qua proxy có hiệu lực (tránh self-invocation từ CadFileServiceImpl).
 * P1b chỉ checksum; thumbnail/3D-metadata cắm vào đây ở slice 3D sau.
 */
@Slf4j
@Component
@AllArgsConstructor
public class CadUploadProcessor {

    private final FileEntityMapper fileMapper;
    private final FileStorageService storage;

    @Async("cadUploadExecutor")
    public void process(Long fileId) {
        FileEntity f = fileMapper.selectByPrimaryKey(fileId);
        if (f == null) {
            log.warn("CadProcessSkipped fileId={} reason=not-found", fileId);
            return;
        }
        setStatus(fileId, EFileStatus.PROCESSING, null, null);
        try {
            String checksum = sha256(f.getStoragePath());
            setStatus(fileId, EFileStatus.READY, checksum, null);
            log.info("CadProcessReady fileId={} size={}", fileId, f.getSizeBytes());
        } catch (Exception e) {
            setStatus(fileId, EFileStatus.FAILED, null, e.getMessage());
            log.error("CadProcessFailed fileId={} error={}", fileId, e.getMessage());
        }
    }

    private String sha256(String relativePath) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(storage.resolve(relativePath))) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private void setStatus(Long fileId, EFileStatus status, String checksum, String error) {
        FileEntity patch = new FileEntity();
        patch.setId(fileId);
        patch.setStatus(status.getCode());
        if (checksum != null) patch.setChecksum(checksum);
        if (error != null) patch.setErrorMessage(error.length() > 1000 ? error.substring(0, 1000) : error);
        fileMapper.updateByPrimaryKeySelective(patch);
    }
}
```

- [ ] **Step 3: `CadFileServiceImpl`** (pha 1 + list/download/reprocess/delete)

```java
@Slf4j @Service @AllArgsConstructor
public class CadFileServiceImpl implements CadFileService {

    private final FileEntityMapper fileMapper;
    private final MoldCadFileMapper moldCadFileMapper;
    private final CustomCadFileMapper customCadFileMapper;
    private final MoldMapper moldMapper;
    private final FileStorageService storage;
    private final CadUploadProcessor processor;   // bean tách biệt → @Async hiệu lực

    @Override
    @Transactional
    public CadFileView upload(Long moldId, MultipartFile file) {
        ensureMoldExists(moldId);
        String original = StringUtils.defaultString(file.getOriginalFilename(), "unnamed");
        String extLower = FilenameUtils.getExtension(original).toLowerCase();
        if (!CadFile.ALLOWED_EXT.contains(extLower)) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Định dạng CAD không hỗ trợ: " + extLower);
        }
        if (file.getSize() > CadFile.MAX_SIZE_BYTES) {
            throw new ServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "File vượt 200MB");
        }
        String uuid = java.util.UUID.randomUUID().toString();
        String relativePath = "mold_cad/" + moldId + "/" + uuid + "." + extLower;
        long written;
        try (InputStream in = file.getInputStream()) {
            written = storage.store(relativePath, in);   // streaming
        } catch (IOException e) {
            throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Lưu file thất bại");
        }
        FileEntity f = new FileEntity();
        f.setOriginalName(original);
        f.setStoragePath(relativePath);
        f.setExt(extLower.toUpperCase());            // §4.3: ext lưu HOA (khóa renderer)
        f.setContentType(file.getContentType());
        f.setSizeBytes(written);
        f.setStatus(EFileStatus.STORED.getCode());
        f.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        fileMapper.insertSelective(f);

        MoldCadFile link = new MoldCadFile();
        link.setMoldId(moldId);
        link.setFileId(f.getId());
        link.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        moldCadFileMapper.insertSelective(link);

        log.info("CadUploaded moldId={} fileId={} size={}", moldId, f.getId(), written);
        processor.process(f.getId());                // pha 2 async
        return CadFileView.of(f);
    }

    @Override public List<CadFileView> list(Long moldId) {
        ensureMoldExists(moldId);
        return customCadFileMapper.findByMold(moldId).stream().map(CadFileView::of).toList();
    }

    @Override public CadFileView status(Long fileId) { return CadFileView.of(findActiveFileOrThrow(fileId)); }

    @Override public Resource download(Long fileId) {
        FileEntity f = findActiveFileOrThrow(fileId);
        return new org.springframework.core.io.PathResource(storage.resolve(f.getStoragePath()));
    }

    @Override public void reprocess(Long fileId) {
        findActiveFileOrThrow(fileId);
        processor.process(fileId);                    // chạy lại trên file đã lưu — KHÔNG re-upload
    }

    @Override @Transactional public void delete(Long fileId) {
        findActiveFileOrThrow(fileId);
        // open-item #3: soft-delete bản ghi; dọn đĩa bằng job sau (P6).
        FileEntity fp = new FileEntity(); fp.setId(fileId); fp.setDelFlag(EDeleteFlag.DELETED.getCode());
        fileMapper.updateByPrimaryKeySelective(fp);
        MoldCadFileCriteria c = new MoldCadFileCriteria();
        c.createCriteria().andFileIdEqualTo(fileId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MoldCadFile linkPatch = new MoldCadFile(); linkPatch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldCadFileMapper.updateByExampleSelective(linkPatch, c);
        log.info("CadDeleted fileId={}", fileId);
    }

    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0)
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
    }

    private FileEntity findActiveFileOrThrow(Long fileId) {
        FileEntityCriteria c = new FileEntityCriteria();
        c.createCriteria().andIdEqualTo(fileId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        FileEntity f = fileMapper.selectOneByExample(c);
        if (f == null) throw new ServiceException(HttpStatus.NOT_FOUND, "File not found: " + fileId);
        return f;
    }
}
```

> Imports: `MultipartFile`, `Resource`, `StringUtils`/`FilenameUtils` (commons-lang3/commons-io — kiểm tra commons-io có sẵn; nếu không, tự tách ext bằng `original.substring(original.lastIndexOf('.')+1)`). `CadFileView` là holder ở dto hoặc entity/projection; `of(FileEntity)` map field.

- [ ] **Step 4: `CadFileController`** (multipart)

```java
@Tag(name = "CadFileController", description = "Upload/quản lý file CAD của khuôn")
@RestController @AllArgsConstructor
public class CadFileController extends AbstractBaseController {
    private final CadFileService service;

    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.cad.upload}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CadFileResponse> upload(@PathVariable("id") Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(CadFileResponse.of(service.upload(id, file)));
    }

    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping("${endpoint.mold.cad.list}")
    public ResponseEntity<CadFileListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(CadFileListResponse.of(service.list(id)));
    }

    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping("${endpoint.cad_file.status}")
    public ResponseEntity<CadFileResponse> status(@PathVariable("fileId") Long fileId) {
        return ResponseEntity.ok(CadFileResponse.of(service.status(fileId)));
    }

    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping("${endpoint.cad_file.download}")
    public ResponseEntity<Resource> download(@PathVariable("fileId") Long fileId) {
        CadFileView v = service.status(fileId);
        Resource r = service.download(fileId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + v.getOriginalName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(r);
    }

    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping("${endpoint.cad_file.reprocess}")
    public ResponseEntity<Void> reprocess(@PathVariable("fileId") Long fileId) {
        service.reprocess(fileId); return ResponseEntity.accepted().build();
    }

    @PreAuthorize("hasAuthority('mold.edit')")
    @DeleteMapping("${endpoint.cad_file.delete}")
    public ResponseEntity<Void> delete(@PathVariable("fileId") Long fileId) {
        service.delete(fileId); return ResponseEntity.noContent().build();
    }
}
```

`endpoint.yml`:
```yaml
endpoint:
  mold:
    cad:
      upload: /molds/{id}/cad-files
      list:   /molds/{id}/cad-files
  cad_file:
    status:    /cad-files/{fileId}
    download:  /cad-files/{fileId}/download
    reprocess: /cad-files/{fileId}/reprocess
    delete:    /cad-files/{fileId}
```

- [ ] **Step 5: Build** api → SUCCESS.

- [ ] **Step 6: Commit** `git commit -m "feat(be): CAD async upload (2-phase) + list/status/download/reprocess/delete"`

---

### Task 22: Integration test CAD

**Files:** Create `CadFileControllerIntegrationTest.java`

> **Async trong test:** `@Async("cadUploadExecutor")` chạy trên thread khác → test cần chờ READY. Cách ổn định: poll `GET /cad-files/{id}` tới khi status != STORED/PROCESSING (timeout ~5s) bằng `org.awaitility.Awaitility.await()` (đã có trong test scope? nếu không, vòng lặp `Thread.sleep(100)` tối đa 50 lần). KHÔNG mock processor.

- [ ] **Step 1: Test** (admin): upload file `.stp` nhỏ (`MockMultipartFile("file","a.stp","application/octet-stream", bytes)`) → 202 + `$.data.status=STORED` + có `fileId`; poll `/cad-files/{id}` → READY + checksum != null; `GET /molds/1/cad-files` → length 1; `GET /cad-files/{id}/download` → 200 + body bytes khớp; upload ext lạ `.txt` → 400; viewer upload → 403; `DELETE /cad-files/{id}` → 204 rồi list rỗng; `POST /cad-files/{id}/reprocess` sau delete → 404.

```java
// poll helper
private String waitReady(long fileId, String token) throws Exception {
    for (int i = 0; i < 50; i++) {
        String body = mockMvc.perform(get("/cad-files/" + fileId).servletPath("/cad-files/" + fileId)
                .header("Authorization", "Bearer " + token)).andReturn().getResponse().getContentAsString();
        String st = om.readTree(body).at("/data/status").asText();
        if ("READY".equals(st) || "FAILED".equals(st)) return st;
        Thread.sleep(100);
    }
    throw new AssertionError("timeout waiting READY");
}
```

- [ ] **Step 2: Run** `mvn -q -pl application/api test -Dtest=CadFileControllerIntegrationTest` → PASS. (test path `app.files.path` = tmp đã set ở Task 2.)

- [ ] **Step 3: Commit** `git commit -m "test(be): CAD upload async (STORED->READY) + download/reprocess/delete/403/400"`

---

### Task 23: FE — upload UX (progress + poll + retry)

**Files:**
- Create: `src/features/mold-cad/api/cadFileApi.ts` (upload với `onUploadProgress`, list, status, download, reprocess, delete)
- Create: `src/features/mold-cad/model/useCadUpload.ts` (state machine: uploading%→processing(poll 1s)→ready/failed)
- Create: `src/features/mold-cad/ui/CadFileSection.vue` (list + nút upload + tải + xóa + Retry)
- Modify: `OverviewTab.vue` (gắn `CadFileSection`), `MoldFormModal.vue` (upload sau khi có moldId)

**Interfaces:** Consumes `httpClient` (axios `onUploadProgress`), `useAuthSession().hasPermission('mold.edit')`.

- [ ] **Step 1: `cadFileApi.ts`**
```ts
import { httpClient } from '@/shared/api/httpClient'

export interface CadFile {
  fileId: number; originalName: string; ext: string; sizeBytes: number
  status: 'STORED' | 'PROCESSING' | 'READY' | 'FAILED'; checksum?: string | null; errorMessage?: string | null
}

export async function uploadCad(moldId: number, file: File, onProgress: (pct: number) => void): Promise<CadFile> {
  const form = new FormData(); form.append('file', file)
  const { data } = await httpClient.post<{ data: CadFile }>(`/molds/${moldId}/cad-files`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e) => { if (e.total) onProgress(Math.round((e.loaded / e.total) * 100)) },
  })
  return data.data
}
export async function listCad(moldId: number): Promise<CadFile[]> {
  const { data } = await httpClient.get<{ data: CadFile[] }>(`/molds/${moldId}/cad-files`); return data.data
}
export async function cadStatus(fileId: number): Promise<CadFile> {
  const { data } = await httpClient.get<{ data: CadFile }>(`/cad-files/${fileId}`); return data.data
}
export async function reprocessCad(fileId: number): Promise<void> { await httpClient.post(`/cad-files/${fileId}/reprocess`) }
export async function deleteCad(fileId: number): Promise<void> { await httpClient.delete(`/cad-files/${fileId}`) }
export function cadDownloadUrl(fileId: number): string { return `/cad-files/${fileId}/download` }
```

- [ ] **Step 2: `useCadUpload.ts`** — state machine + poll 1s tới READY/FAILED, invalidate list

```ts
import { ref } from 'vue'
import { useQueryClient } from '@tanstack/vue-query'
import { uploadCad, cadStatus, reprocessCad } from '../api/cadFileApi'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('mold-cad')

export function useCadUpload(moldId: number) {
  const progress = ref(0)
  const phase = ref<'idle' | 'uploading' | 'processing' | 'ready' | 'failed'>('idle')
  const qc = useQueryClient()
  let timer: ReturnType<typeof setInterval> | null = null

  function poll(fileId: number) {
    phase.value = 'processing'
    timer = setInterval(async () => {
      const s = await cadStatus(fileId)
      if (s.status === 'READY' || s.status === 'FAILED') {
        if (timer) clearInterval(timer)
        phase.value = s.status === 'READY' ? 'ready' : 'failed'
        qc.invalidateQueries({ queryKey: ['cad-files', moldId] })
      }
    }, 1000)
  }

  async function start(file: File) {
    phase.value = 'uploading'; progress.value = 0
    const f = await uploadCad(moldId, file, (p) => (progress.value = p))
    log.info('uploaded', { moldId, fileId: f.fileId })
    qc.invalidateQueries({ queryKey: ['cad-files', moldId] })
    poll(f.fileId)
  }

  async function retry(fileId: number) { await reprocessCad(fileId); poll(fileId) }

  return { progress, phase, start, retry }
}
```

- [ ] **Step 3: `CadFileSection.vue`** — list file (badge ext màu, tên, size, status badge), `<input type=file accept=".elt,.dwg,.gltf,.glb,.ifc,.stp">`, thanh `UProgress` khi uploading, badge PROCESSING→READY/FAILED, nút Retry khi FAILED, nút tải (`<a :href>` qua httpClient/baseURL hoặc mở download endpoint kèm token), nút × xóa. Dùng `useQuery(['cad-files', moldId], () => listCad(moldId))`. Ẩn upload/xóa khi không `mold.edit`. **KHÔNG 3D viewer** (P6).

> **Tải file kèm Bearer:** download endpoint cần token → không dùng `<a href>` trực tiếp. Tải bằng `httpClient.get(url, { responseType: 'blob' })` rồi tạo `URL.createObjectURL` + click ảo, hoặc thêm helper trong api.

- [ ] **Step 4: Gắn** `CadFileSection` vào `OverviewTab` (section "File khuôn 3D / CAD") + `MoldFormModal` (upload sau khi tạo khuôn có moldId).

- [ ] **Step 5: Verify** type-check; upload file `.stp` → thấy % → badge PROCESSING → READY; thử file `.txt` → lỗi 400 hiển thị; tải file về khớp; xóa file biến mất.

- [ ] **Step 6: Commit** `git commit -m "feat(fe): CAD upload UX (progress + 1s poll + retry) in detail + form"`

---

## Verify toàn cục (sau Issue #30 — hoàn tất EPIC P1b)

- [ ] BE full build + test: `mvn clean install -pl -mybatis-generator,-mybatis-schema-migration` → BUILD SUCCESS, mọi integration test xanh.
- [ ] FE: `npm run type-check && npm run build` → 0 lỗi.
- [ ] Smoke E2E (dev): start Postgres + api (compose) + FE dev; chạy thử: tạo khuôn → thêm SP → upload CAD → thấy READY → sửa khuôn → xóa khuôn.

## Self-review (đối chiếu spec)

**Spec coverage:**
- §2/§3/§4 entity+CRUD+list+detail+products+CAD → Slice 1 (Task 5–15), Slice 2 (16–19), Slice 3 (20–23). ✓
- §3 (lệch CONTEXT): PK BIGINT+code, audit empCode, lưu phân cấp `mold_cad/{moldId}/{uuid}`, path `/molds` → Task 5/Task 21/endpoint.yml. ✓
- §5 (API 10 mục): controller/service/dto/endpoint.yml/SpEL/@PreAuthorize/PageHelper → Task 8–10, 17, 21. ✓
- §6 (async 2 pha): Task 4 (executor) + Task 21 (processor tách bean). ✓
- §7/§8 (FE FSD/TanStack/Zod/base components): Task 12–15, 19, 23. ✓
- §9 (validation 2 lớp): Zod (Task 12) + jakarta DXO (Task 8) + 409 (Task 9). ✓
- §10 (error/log): ServiceException + envelope (Task 9), business log INFO (Task 9/21). ✓
- §11 (test): integration H2 (Task 11/18/22) + FE unit (xem "Open item" bên dưới). ✓ (FE unit Vitest cho Zod + upload state machine: bổ sung khi thực thi Task 12/23 — thêm `*.spec.ts`.)
- §13 open items: (1) dropdown hardcode → `moldOptions.ts` (Task 12); (2) gauge: BE trả số thô, FE tính % qua `GaugeBar` (Task 13/14, overview Task 17); (3) xóa CAD soft-delete, dọn đĩa job sau → Task 21. ✓

**Placeholder scan:** Không "TBD"/"fix later". Một số FE component (ProductChips/CadFileSection/MoldFormModal/OverviewTab) mô tả props/section + code các phần non-trivial (api/composable/state-machine/Zod) đầy đủ; phần trình bày thuần dùng base components (`DataTable`/`ModalShell`/`StatusBadge`/`GaugeBar`/`PageTabs`) theo contract đã liệt kê — KHÔNG để trống logic.

**Type consistency:** BE response shape thống nhất `{data}` / `{data,page}` (khớp FE `PaginatedResponse`); `stage` vocab khớp BE/FE/DB (`EMoldStage` ↔ `MoldStage`); `EFileStatus` ↔ FE `status` union; field name camelCase nhất quán (mapUnderscoreToCamelCase). `MoldData`/`MoldDetail`, `MoldListData`/`MoldListItem` field khớp 1-1.

**Blast radius đã lường:** FE `MoldStatus`/`currentShot`/`MOLD_STATUS_META` cũ phải refactor (Task 12 Step 2) — grep trước khi sửa. `AsyncConfig` hiện có → chỉ thêm bean. Permissions `mold.*` đã seed sẵn (migration 20260626000000) → chỉ seed route_permissions + test perms.

## Lưu ý thực thi (gotchas)

- **mybatis-generator cần DB sống có sẵn bảng** → thứ tự bắt buộc mỗi slice: viết migration → `migrate.sh local up` → `mvn mybatis-generator:generate` → build. KHÔNG generate trước khi migrate.
- **Xóa `*Mapper.xml` generated trước khi re-generate** nếu generator merge/append gây trùng `BaseResultMap` (bài học Google-sub trong CLAUDE.md). Với bảng mới lần đầu thì không sao.
- **H2 `ILIKE`/partial index:** H2 PostgreSQL-mode KHÔNG hỗ trợ partial index (`WHERE del_flag=0`) → schema.sql dùng index thường. `ILIKE` thường OK; fallback `LOWER() LIKE LOWER()`.
- **@Async self-invocation:** processor PHẢI là bean riêng (`CadUploadProcessor`), inject vào `CadFileServiceImpl` — gọi `this.process()` trong cùng class sẽ KHÔNG async.
- **Method-security exception mapping:** `@PreAuthorize` ném trong controller → `AccessDeniedException`→403 đã map ở `ExceptionControllerAdvice` (đừng để catch-all nuốt thành 500). Verify test 403 thật trả 403.
- **route_permissions path prefix:** prod migration seed kèm `/api/v1` (khớp pattern hiện có 20260618000001). Test dùng `@PreAuthorize` enforce (test profile `fail-fast-on-missing=false`). Nếu prod 403 sai → kiểm tra path filter thấy có/không context-path và chỉnh pattern cho khớp `requiredPermission()` lookup.

---

## Execution Handoff

Plan hoàn tất và lưu tại `mold-profile-be/docs/superpowers/plans/2026-06-27-mold-backbone.md`. Hai lựa chọn thực thi:

**1. Subagent-Driven (khuyến nghị)** — dispatch 1 subagent mới cho mỗi task, review giữa các task, lặp nhanh. (REQUIRED SUB-SKILL: `superpowers:subagent-driven-development`.)

**2. Inline Execution** — chạy các task trong session này theo `superpowers:executing-plans`, batch + checkpoint để review.

> Gợi ý: sau plan này, dùng skill `to-issues` để chẻ 23 task thành issue **vertical-slice** trên GitHub (Slice 1/2/3 là 3 nhóm demoable; quiz độ mịn trước khi publish theo CLAUDE.md).

Chọn cách nào?

