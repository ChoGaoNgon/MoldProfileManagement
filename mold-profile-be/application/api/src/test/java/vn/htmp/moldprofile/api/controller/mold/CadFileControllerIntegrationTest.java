package vn.htmp.moldprofile.api.controller.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test cho CAD upload 2 pha.
 *
 * <p>KHÔNG @Transactional ở class — cần transaction pha 1 commit thật để afterCommit
 * kích hoạt pha 2 (@Async fileUploadExecutor). Processor chạy thật, KHÔNG mock.</p>
 *
 * <p>Cleanup: @AfterEach hard-delete rows HPM01 khỏi files + mold_cad_files.
 * File vật lý ghi ra ${java.io.tmpdir}/mold-profile-test-files (không dọn — OS tự xử lý).</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CadFileControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /**
     * Hard-delete test CAD rows sau mỗi ca để không đụng UNIQUE storage_path khi chạy lại.
     * Thứ tự: link trước, file sau (tránh FK nếu có).
     */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM mold_cad_files WHERE created_by = 'HPM01'");
        jdbc.update("DELETE FROM files WHERE created_by = 'HPM01'");
    }

    /** HPM01 = MOLD_ADMIN — full mold.* (view + create + edit + delete). */
    private String admin() {
        return tokenService.issue("HPM01", "Mold Admin", false);
    }

    /** HPM02 = MOLD_VIEWER — chỉ mold.view. */
    private String viewer() {
        return tokenService.issue("HPM02", "Mold Viewer", false);
    }

    /**
     * Poll GET /cad-files/{fileId} tới khi status = READY hoặc FAILED.
     * Timeout ~5s (50 × 100ms). Pha 2 (FileChecksumProcessor) chạy thật — KHÔNG mock.
     *
     * @throws AssertionError nếu hết timeout mà status vẫn STORED/PROCESSING
     *         → kiểm tra race condition hoặc cấu hình fileUploadExecutor.
     */
    private String waitReady(long fileId, String token) throws Exception {
        for (int i = 0; i < 50; i++) {
            String body = mockMvc.perform(
                            get("/cad-files/" + fileId)
                                    .servletPath("/cad-files/" + fileId)
                                    .header("Authorization", "Bearer " + token))
                    .andReturn().getResponse().getContentAsString();
            String st = om.readTree(body).at("/data/status").asText();
            if ("READY".equals(st) || "FAILED".equals(st)) return st;
            Thread.sleep(100);
        }
        throw new AssertionError("timeout waiting READY/FAILED for fileId=" + fileId
                + " — kiểm tra fileUploadExecutor hoặc race condition afterCommit.");
    }

    // ---------- Upload pha 1 + poll pha 2 + download ----------

    @Test
    void adminUpload_stpFile_returns202_thenBecomesReady_downloadMatchesBytes() throws Exception {
        byte[] bytes = "dummy-cad-content-for-checksum-test".getBytes();
        MockMultipartFile part = new MockMultipartFile(
                "file", "a.stp", "application/octet-stream", bytes);

        // Pha 1: upload → 202 Accepted + STORED + fileId
        String uploadBody = mockMvc.perform(
                        multipart("/molds/1/cad-files")
                                .file(part)
                                .servletPath("/molds/1/cad-files")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("STORED"))
                .andExpect(jsonPath("$.data.fileId").isNumber())
                .andReturn().getResponse().getContentAsString();

        long fileId = om.readTree(uploadBody).at("/data/fileId").asLong();

        // Pha 2: poll GET /cad-files/{fileId} → READY (processor chạy thật, KHÔNG mock)
        String finalStatus = waitReady(fileId, admin());
        assertThat(finalStatus).describedAs("Pha 2 phải chuyển READY (không FAILED)").isEqualTo("READY");

        // Status endpoint sau READY: checksum được điền
        mockMvc.perform(get("/cad-files/" + fileId).servletPath("/cad-files/" + fileId)
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY"))
                .andExpect(jsonPath("$.data.checksum").isNotEmpty());

        // List khuôn: GET /molds/1/cad-files → chứa ≥ 1 file
        mockMvc.perform(get("/molds/1/cad-files").servletPath("/molds/1/cad-files")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(1)));

        // Download: GET /cad-files/{fileId}/download → bytes khớp payload gốc
        byte[] downloaded = mockMvc.perform(
                        get("/cad-files/" + fileId + "/download")
                                .servletPath("/cad-files/" + fileId + "/download")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(bytes);
    }

    // ---------- Validation 400 ----------

    @Test
    void upload_unsupportedExt_returns400() throws Exception {
        // .txt không nằm trong CadFile.ALLOWED_EXT → ServiceException 400
        MockMultipartFile part = new MockMultipartFile(
                "file", "design.txt", "text/plain", "not-a-cad-file".getBytes());

        mockMvc.perform(
                        multipart("/molds/1/cad-files")
                                .file(part)
                                .servletPath("/molds/1/cad-files")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    // ---------- 404 khuôn không tồn tại ----------

    @Test
    void upload_to_nonexistentMold_returns404() throws Exception {
        MockMultipartFile part = new MockMultipartFile(
                "file", "a.stp", "application/octet-stream", "x".getBytes());

        // mold_id=9999 không có trong DB → ensureMoldExists → 404
        mockMvc.perform(
                        multipart("/molds/9999/cad-files")
                                .file(part)
                                .servletPath("/molds/9999/cad-files")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    // ---------- RBAC 403 ----------

    @Test
    void viewerUpload_returns403() throws Exception {
        MockMultipartFile part = new MockMultipartFile(
                "file", "a.stp", "application/octet-stream", "x".getBytes());

        // HPM02 chỉ có mold.view → POST /molds/{id}/cad-files cần mold.edit → 403
        mockMvc.perform(
                        multipart("/molds/1/cad-files")
                                .file(part)
                                .servletPath("/molds/1/cad-files")
                                .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());
    }

    // ---------- Content-Disposition UTF-8 (tên file tiếng Việt) ----------

    /**
     * Upload file có tên tiếng Việt → download → kiểm tra header Content-Disposition
     * sinh đúng RFC 5987 ({@code filename*=UTF-8''...}).
     */
    @Test
    void download_vietnameseFilename_hasUtf8ContentDisposition() throws Exception {
        MockMultipartFile part = new MockMultipartFile(
                "file", "khuôn võ.stp", "application/octet-stream",
                "dummy-cad-viet-name".getBytes());

        String uploadBody = mockMvc.perform(
                        multipart("/molds/1/cad-files")
                                .file(part)
                                .servletPath("/molds/1/cad-files")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long fileId = om.readTree(uploadBody).at("/data/fileId").asLong();
        waitReady(fileId, admin());

        // Download → Content-Disposition phải chứa filename*=UTF-8'' (RFC 5987)
        mockMvc.perform(
                        get("/cad-files/" + fileId + "/download")
                                .servletPath("/cad-files/" + fileId + "/download")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''")));
    }

    // ---------- Delete → list rỗng → reprocess 404 ----------

    @Test
    void delete_returns204_listBecomesEmpty_reprocessReturns404() throws Exception {
        // Upload file test
        MockMultipartFile part = new MockMultipartFile(
                "file", "b.stp", "application/octet-stream", "cad-for-delete-test".getBytes());

        String uploadBody = mockMvc.perform(
                        multipart("/molds/1/cad-files")
                                .file(part)
                                .servletPath("/molds/1/cad-files")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long fileId = om.readTree(uploadBody).at("/data/fileId").asLong();

        // Chờ pha 2 hoàn tất trước khi xóa (tránh race với async processor)
        waitReady(fileId, admin());

        // DELETE → 204 No Content
        mockMvc.perform(
                        delete("/cad-files/" + fileId)
                                .servletPath("/cad-files/" + fileId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // List mold 1: không còn file vừa xóa (không có seed CAD nào → list rỗng)
        mockMvc.perform(get("/molds/1/cad-files").servletPath("/molds/1/cad-files")
                        .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Reprocess file đã xóa mềm → findActiveFileOrThrow → 404
        mockMvc.perform(
                        post("/cad-files/" + fileId + "/reprocess")
                                .servletPath("/cad-files/" + fileId + "/reprocess")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }
}
