package vn.htmp.moldprofile.api.controller.document;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.htmp.moldprofile.security.jwt.JwtTokenService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test cho tài liệu theo khuôn (MoldDocumentController).
 *
 * <p>KHÔNG @Transactional — cần transaction pha 1 commit thật để afterCommit
 * kích hoạt FileChecksumProcessor @Async (pha 2). Processor chạy thật, KHÔNG mock.</p>
 *
 * <p>Cleanup: @AfterEach hard-delete rows HPMD01 khỏi document_versions/documents/files
 * theo thứ tự FK (versions → documents → files). File vật lý ghi ra ${java.io.tmpdir}
 * — OS tự xử lý.</p>
 *
 * <p>Users (seed ở data.sql Task 1):
 * HPMD01 = MDOC_EDITOR (mold.document.view + mold.document.edit),
 * HPMD02 = MDOC_VIEWER (chỉ mold.document.view).
 * HPD01  = DOC_ADMIN (document.view) — dùng kiểm global separation.</p>
 *
 * <p>Khuôn: mold_id=1 (K_TEST-001) seed sẵn trong data.sql.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoldDocumentControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /**
     * Hard-delete test rows sau mỗi ca — giữ nguyên data seed.
     * FK order: document_versions → documents → files.
     * master_data id >= 100 là test-created (seed 1-3 không bị xóa).
     */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM document_versions WHERE created_by = 'HPMD01'");
        jdbc.update("DELETE FROM documents WHERE created_by = 'HPMD01'");
        jdbc.update("DELETE FROM files WHERE created_by = 'HPMD01'");
        jdbc.update("DELETE FROM master_data WHERE id >= 100");
    }

    /** HPMD01 = MDOC_EDITOR — mold.document.view + mold.document.edit. */
    private String editor() {
        return tokenService.issue("HPMD01", "MDoc Editor", false);
    }

    /** HPMD02 = MDOC_VIEWER — chỉ mold.document.view, KHÔNG mold.document.edit. */
    private String viewer() {
        return tokenService.issue("HPMD02", "MDoc Viewer", false);
    }

    /**
     * HPD01 = DOC_ADMIN — có document.view (cho GET /documents thư viện chung).
     * Dùng trong ca kiểm global tách biệt.
     */
    private String globalDocViewer() {
        return tokenService.issue("HPD01", "Doc Admin", false);
    }

    /**
     * Poll GET /molds/{moldId}/documents/{docId} cho đến khi versions[0].status
     * đạt READY hoặc FAILED. Timeout ~5 giây (50 × 100 ms).
     * FileChecksumProcessor chạy thật — KHÔNG mock.
     *
     * @throws AssertionError nếu hết timeout mà chưa READY/FAILED.
     */
    private String waitReady(long moldId, long docId, String token) throws Exception {
        for (int i = 0; i < 50; i++) {
            String body = mockMvc.perform(
                            get("/molds/" + moldId + "/documents/" + docId)
                                    .servletPath("/molds/" + moldId + "/documents/" + docId)
                                    .header("Authorization", "Bearer " + token))
                    .andReturn().getResponse().getContentAsString();
            JsonNode versions = om.readTree(body).at("/data/versions");
            if (versions.size() > 0) {
                String st = versions.get(0).get("status").asText();
                if ("READY".equals(st) || "FAILED".equals(st)) return st;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Timeout waiting READY/FAILED — moldId=" + moldId
                + " docId=" + docId + " — kiểm tra fileUploadExecutor / afterCommit.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 1: tạo tài liệu khuôn → 202 + STORED → poll READY + checksum → list
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void editorCreate_returns202_STORED_thenREADY_checksum_listHasDoc() throws Exception {
        byte[] bytes = "mold-doc-create-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Pha 1: tạo tài liệu khuôn 1 → 202 Accepted + DocumentView
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn A")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        JsonNode create = om.readTree(createBody);
        long docId = create.get("documentId").asLong();
        assertThat(docId).describedAs("documentId phải dương").isPositive();
        assertThat(create.get("currentVersionNo").asInt())
                .describedAs("version hiện hành phải là 1").isEqualTo(1);
        assertThat(create.get("status").asText())
                .describedAs("status ngay sau tạo phải STORED").isEqualTo("STORED");

        // Pha 2: poll → READY (FileChecksumProcessor chạy thật)
        String finalStatus = waitReady(1, docId, editor());
        assertThat(finalStatus).describedAs("Pha 2 phải READY, không FAILED").isEqualTo("READY");

        // Checksum được điền sau khi READY
        String detailBody = mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode checksum = om.readTree(detailBody).at("/data/versions/0/checksum");
        assertThat(checksum.isMissingNode() || checksum.isNull())
                .describedAs("checksum phải được điền sau READY").isFalse();
        assertThat(checksum.asText()).isNotBlank();

        // GET /molds/1/documents → list có tài liệu, versionCount=1, currentVersionNo=1
        mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].versionCount").value(1))
                .andExpect(jsonPath("$.data[0].currentVersionNo").value(1));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 2: upload version 2 → 202 → poll READY → hiện hành v2
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void uploadVersion2_returns202_thenREADY_currentBecomesV2() throws Exception {
        byte[] bytes = "mold-doc-v2-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu v1
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu V2")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(1, docId, editor());

        // Upload version 2 → 202
        mockMvc.perform(
                        multipart("/molds/1/documents/" + docId + "/versions")
                                .file(new MockMultipartFile("file", "a.pdf", "application/pdf", bytes))
                                .param("note", "cập nhật lần 2")
                                .servletPath("/molds/1/documents/" + docId + "/versions")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted());

        // Poll → READY version mới nhất
        waitReady(1, docId, editor());

        // GET /molds/1/documents/{id} → versions.length=2, hiện hành (versions[0]) versionNo=2
        mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.versions.length()").value(2))
                .andExpect(jsonPath("$.data.versions[0].versionNo").value(2));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 3: download version 1 → 200 + bytes khớp + Content-Disposition UTF-8
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void downloadVersion1_bytesMatch_contentDispositionHasUTF8() throws Exception {
        byte[] bytes = "mold-doc-download-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu DL")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(1, docId, editor());

        // Lấy versionId của version 1 (duy nhất, là versions[0])
        String detailBody = mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long v1Id = om.readTree(detailBody).at("/data/versions/0/versionId").asLong();

        // Download v1 → 200, bytes khớp, Content-Disposition chứa filename*=UTF-8''
        byte[] downloaded = mockMvc.perform(
                        get("/molds/1/documents/" + docId + "/versions/" + v1Id + "/download")
                                .servletPath("/molds/1/documents/" + docId + "/versions/" + v1Id + "/download")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(downloaded).describedAs("bytes tải về phải khớp bytes gốc").isEqualTo(bytes);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 4: reprocess version 2 → 202 → poll READY lại
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void reprocess_returns202_thenPollsREADY() throws Exception {
        byte[] bytes = "mold-doc-reprocess-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu + upload version 2
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu RP")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(1, docId, editor());

        mockMvc.perform(
                        multipart("/molds/1/documents/" + docId + "/versions")
                                .file(new MockMultipartFile("file", "a.pdf", "application/pdf", bytes))
                                .servletPath("/molds/1/documents/" + docId + "/versions")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted());
        waitReady(1, docId, editor());

        // Lấy versionId của version 2 (versions[0] sau khi poll READY)
        String detailBody = mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andReturn().getResponse().getContentAsString();
        long v2Id = om.readTree(detailBody).at("/data/versions/0/versionId").asLong();

        // Reprocess v2 → 202 Accepted
        mockMvc.perform(
                        post("/molds/1/documents/" + docId + "/versions/" + v2Id + "/reprocess")
                                .servletPath("/molds/1/documents/" + docId + "/versions/" + v2Id + "/reprocess")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted());

        // Poll READY lại (processor chạy thật, không mock)
        String st = waitReady(1, docId, editor());
        assertThat(st).describedAs("Sau reprocess v2 phải READY").isEqualTo("READY");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 5: xóa version 2 → 204 → hiện hành lùi về v1
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void deleteVersion2_returns204_currentRollsBackToV1() throws Exception {
        byte[] bytes = "mold-doc-delver-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Tạo v1
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu DelVer")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(1, docId, editor());

        // Upload v2
        mockMvc.perform(
                        multipart("/molds/1/documents/" + docId + "/versions")
                                .file(new MockMultipartFile("file", "a.pdf", "application/pdf", bytes))
                                .param("note", "v2")
                                .servletPath("/molds/1/documents/" + docId + "/versions")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted());
        waitReady(1, docId, editor());

        // Xác nhận hiện hành = v2
        String beforeDetail = mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andReturn().getResponse().getContentAsString();
        long v2Id = om.readTree(beforeDetail).at("/data/versions/0/versionId").asLong();
        assertThat(om.readTree(beforeDetail).at("/data/versions/0/versionNo").asInt())
                .describedAs("Trước khi xóa, hiện hành phải là v2").isEqualTo(2);

        // DELETE v2 → 204
        mockMvc.perform(
                        delete("/molds/1/documents/" + docId + "/versions/" + v2Id)
                                .servletPath("/molds/1/documents/" + docId + "/versions/" + v2Id)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isNoContent());

        // GET → versions.length=1, hiện hành lùi về versionNo=1
        mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.versions.length()").value(1))
                .andExpect(jsonPath("$.data.versions[0].versionNo").value(1));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 6: PUT metadata → 204 → list phản ánh name/category mới
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void updateMeta_returns204_listReflectsNewNameAndCategory() throws Exception {
        byte[] bytes = "mold-doc-meta-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Meta A")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT metadata → 204; đổi danh mục từ id=1 (MOLD) sang id=2 (QC)
        String updateJson = "{\"name\":\"Tài liệu Meta B\",\"categoryId\":2}";
        mockMvc.perform(
                        put("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isNoContent());

        // GET /molds/1/documents → list thấy tên mới + category(label)=QC + categoryId=2
        mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Tài liệu Meta B"))
                .andExpect(jsonPath("$.data[0].categoryId").value(2))
                .andExpect(jsonPath("$.data[0].category").value("QC"));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 7: xóa tài liệu → 204 → list rỗng
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void delete_returns204_listEmpty() throws Exception {
        byte[] bytes = "mold-doc-delete-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Xóa")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // DELETE tài liệu → 204
        mockMvc.perform(
                        delete("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isNoContent());

        // GET /molds/1/documents → list rỗng
        mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 8: ext .txt không hỗ trợ → 400
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_unsupportedExt_returns400() throws Exception {
        MockMultipartFile txt = new MockMultipartFile(
                "file", "a.txt", "text/plain", "not-a-doc".getBytes());

        // .txt không trong DocFile.ALLOWED_EXT → ServiceException 400
        mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(txt)
                                .param("name", "Tài liệu TXT")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 9 (RBAC): HPMD02 chỉ có view — POST → 403; DELETE → 403; GET → 200
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void rbac_viewer_post_returns403_delete_returns403_get_returns200() throws Exception {
        byte[] bytes = "mold-doc-rbac-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: HPMD01 tạo tài liệu để test DELETE 403
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu RBAC")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // HPMD02 POST /molds/1/documents → 403 (cần mold.document.edit)
        mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(new MockMultipartFile("file", "a.pdf", "application/pdf", bytes))
                                .param("name", "Viewer POST test")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());

        // HPMD02 DELETE /molds/1/documents/{docId} → 403 (cần mold.document.edit)
        mockMvc.perform(
                        delete("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());

        // Tài liệu vẫn còn (HPMD02 không xóa được)
        mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk());

        // HPMD02 GET /molds/1/documents → 200 (chỉ cần mold.document.view)
        mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isOk());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 10 (Scope isolation): doc thuộc mold 1, GET qua moldId 9999 → 404
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void scopeIsolation_docOfMold1_inaccessibleViaMold9999() throws Exception {
        byte[] bytes = "mold-doc-scope-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Tạo doc thuộc mold 1
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Scope")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // GET /molds/9999/documents/{docId} → 404
        // Mold 9999 không tồn tại; findActiveOrThrowScoped sẽ không tìm được doc với mold_id=9999
        mockMvc.perform(
                        get("/molds/9999/documents/" + docId)
                                .servletPath("/molds/9999/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isNotFound());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 11 (Global tách biệt): doc khuôn KHÔNG lọt vào thư viện chung GET /documents
    // ──────────────────────────────────────────────────────────────────────────

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 12 (Bảo mật route global): doc khuôn KHÔNG truy cập được qua /documents/{id}
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Tài liệu khuôn (mold_id != null) KHÔNG được truy cập qua route thư viện chung /documents/{id}.
     * HPD01 có document.view + document.delete (DOC_ADMIN) nhưng KHÔNG có mold.document.*.
     * Mọi thao tác global trên docId thuộc khuôn phải trả 404 — tránh dò id xuyên scope.
     */
    @Test
    void moldDocument_notAccessibleViaGlobalRoute() throws Exception {
        byte[] bytes = "mold-doc-global-block-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // HPMD01 tạo tài liệu cho mold 1 → lấy docId
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn GlobalBlock")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        assertThat(docId).describedAs("documentId phải dương").isPositive();

        // HPD01 (DOC_ADMIN, có document.view + document.delete, KHÔNG có mold.document.*)
        // GET /documents/{docId} → 404 (tài liệu khuôn không lộ qua route global)
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + globalDocViewer()))
                .andExpect(status().isNotFound());

        // DELETE /documents/{docId} → 404 (tài liệu khuôn không xóa được qua route global)
        mockMvc.perform(
                        delete("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + globalDocViewer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void globalSeparation_moldDoc_notInGlobalLibrary() throws Exception {
        byte[] bytes = "mold-doc-global-sep-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Tạo doc gắn khuôn 1 (mold_id=1)
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Global Sep")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // Assert DB: row documents có mold_id != null (gắn khuôn, không phải global library)
        Integer withMoldId = jdbc.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE id=? AND mold_id IS NOT NULL",
                Integer.class, docId);
        assertThat(withMoldId).describedAs("Doc khuôn phải có mold_id != null").isEqualTo(1);

        // Assert API: GET /documents (thư viện chung) qua HPD01 (document.view)
        // KHÔNG được trả về doc khuôn (findListWithCurrentVersion có AND d.mold_id IS NULL)
        String listBody = mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + globalDocViewer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode data = om.readTree(listBody).at("/data");
        boolean foundInGlobal = false;
        for (JsonNode item : data) {
            if (item.get("documentId").asLong() == docId) {
                foundInGlobal = true;
                break;
            }
        }
        assertThat(foundInGlobal)
                .describedAs("Doc gắn khuôn (mold_id != null) KHÔNG được xuất hiện trong GET /documents")
                .isFalse();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 13: tài liệu khuôn với categoryId hợp lệ (seed STANDARD id=3) → list/detail trả label+id
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void createForMold_validCategoryId_listAndDetailReturnLabelAndId() throws Exception {
        byte[] bytes = "mold-doc-valid-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn ValidCat")
                                .param("categoryId", "3")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long docId = om.readTree(createBody).get("documentId").asLong();
        assertThat(docId).isPositive();

        // list → category = "STANDARD" (label) + categoryId = 3
        String listBody = mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode listData = om.readTree(listBody).get("data");
        JsonNode found = null;
        for (JsonNode item : listData) {
            if (item.get("documentId").asLong() == docId) {
                found = item;
                break;
            }
        }
        assertThat(found).describedAs("list tài liệu khuôn phải chứa doc vừa tạo").isNotNull();
        assertThat(found.get("category").asText()).describedAs("list category = label STANDARD").isEqualTo("STANDARD");
        assertThat(found.get("categoryId").asLong()).describedAs("list categoryId = 3").isEqualTo(3);

        // detail → category = "STANDARD", categoryId = 3
        mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("STANDARD"))
                .andExpect(jsonPath("$.data.categoryId").value(3));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 13b: tài liệu khuôn với categoryId rác → 400 (danh mục chỉ-chọn, chặn FK rác)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void createForMold_invalidCategoryId_returns400() throws Exception {
        byte[] bytes = "mold-doc-invalid-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn BadCat")
                                .param("categoryId", "999999")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 14: GET /document-categories → 200 + list (qua globalDocViewer có document.view)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void getDocumentCategories_returns200_viaDocumentViewPermission() throws Exception {
        // HPD01 = DOC_ADMIN có document.view → truy cập /document-categories
        mockMvc.perform(
                        get("/document-categories")
                                .servletPath("/document-categories")
                                .header("Authorization", "Bearer " + globalDocViewer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 15: PUT metadata tài liệu khuôn với categoryId rác → 400
    //         UPDATE cũng phải chặn FK rác như CREATE, danh mục chỉ-chọn
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void updateForMold_invalidCategoryId_returns400() throws Exception {
        byte[] bytes = "mold-doc-update-invalid-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu khuôn với categoryId hợp lệ
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn UpdateBadCat")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT với categoryId rác → 400 (danh mục chỉ-chọn từ master_data, chặn FK rác)
        String updateJson = "{\"name\":\"Tài liệu Khuôn UpdateBadCat\",\"categoryId\":999999}";
        mockMvc.perform(
                        put("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 16: PUT metadata tài liệu khuôn KHÔNG gửi categoryId → category cũ GIỮ NGUYÊN
    //         semantics "null = không đổi" nhờ updateByPrimaryKeySelective skip null
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void updateForMold_nullCategoryId_preservesExistingCategory() throws Exception {
        byte[] bytes = "mold-doc-update-null-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu khuôn với categoryId=1 (MOLD)
        String createBody = mockMvc.perform(
                        multipart("/molds/1/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Khuôn CatPreserve")
                                .param("categoryId", "1")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT không gửi categoryId (null = không đổi) → 204
        String updateJson = "{\"name\":\"Tài liệu Khuôn CatPreserved\"}";
        mockMvc.perform(
                        put("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isNoContent());

        // GET list → tìm doc, assert categoryId và category(label) vẫn = 1/MOLD
        String listBody = mockMvc.perform(
                        get("/molds/1/documents")
                                .servletPath("/molds/1/documents")
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode listData = om.readTree(listBody).get("data");
        JsonNode found = null;
        for (JsonNode item : listData) {
            if (item.get("documentId").asLong() == docId) {
                found = item;
                break;
            }
        }
        assertThat(found).describedAs("list tài liệu khuôn phải chứa tài liệu vừa cập nhật").isNotNull();
        assertThat(found.get("categoryId").asLong())
                .describedAs("categoryId phải giữ nguyên = 1 (MOLD) khi PUT không gửi categoryId").isEqualTo(1L);
        assertThat(found.get("category").asText())
                .describedAs("category label phải giữ nguyên = MOLD khi PUT không gửi categoryId").isEqualTo("MOLD");

        // GET detail → xác nhận thêm ở detail endpoint
        mockMvc.perform(
                        get("/molds/1/documents/" + docId)
                                .servletPath("/molds/1/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryId").value(1))
                .andExpect(jsonPath("$.data.category").value("MOLD"));
    }
}
