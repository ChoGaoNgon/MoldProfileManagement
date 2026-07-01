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
 * Integration test cho Thư viện Tài liệu (DocumentController).
 *
 * <p>KHÔNG @Transactional ở class — cần transaction pha 1 commit thật để afterCommit
 * kích hoạt FileChecksumProcessor @Async (pha 2). Processor chạy thật, KHÔNG mock.</p>
 *
 * <p>Cleanup: @AfterEach hard-delete rows HPD01 khỏi document_versions/documents/files
 * (FK order). File vật lý ghi ra ${java.io.tmpdir} (không dọn — OS tự xử lý).</p>
 *
 * <p>Users (đã seed ở data.sql Task 2):
 * HPD01 = DOC_ADMIN (full document.*),
 * HPD02 = DOC_EDITOR (view/upload/create, KHÔNG delete),
 * HPD03 = DOC_VIEWER (chỉ view).</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService tokenService;
    @Autowired private ObjectMapper om;
    @Autowired private JdbcTemplate jdbc;

    /**
     * Hard-delete test rows sau mỗi ca để không đụng unique storage_path khi chạy lại.
     * FK order: document_versions → documents → files.
     * master_data id >= 100 là các entry test-created (seed 1-3 không bị xóa).
     */
    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM document_versions WHERE created_by IN ('HPD01', 'HPD02')");
        jdbc.update("DELETE FROM documents WHERE created_by IN ('HPD01', 'HPD02')");
        jdbc.update("DELETE FROM files WHERE created_by IN ('HPD01', 'HPD02')");
        jdbc.update("DELETE FROM master_data WHERE id >= 100");
    }

    /** HPD01 = DOC_ADMIN — full document.* (view + upload + create + delete). */
    private String admin() {
        return tokenService.issue("HPD01", "Doc Admin", false);
    }

    /** HPD02 = DOC_EDITOR — view/upload/create, KHÔNG document.delete. */
    private String editor() {
        return tokenService.issue("HPD02", "Doc Editor", false);
    }

    /** HPD03 = DOC_VIEWER — chỉ document.view. */
    private String viewer() {
        return tokenService.issue("HPD03", "Doc Viewer", false);
    }

    /**
     * Poll GET /documents/{docId} tới khi version hiện hành (versions[0], sắp version_no DESC)
     * đạt status READY hoặc FAILED. Timeout ~5s (50 × 100ms).
     * FileChecksumProcessor chạy thật — KHÔNG mock.
     *
     * @throws AssertionError nếu hết timeout mà chưa READY/FAILED.
     *         → kiểm tra fileUploadExecutor hoặc race condition afterCommit.
     */
    private String waitReady(long docId, String token) throws Exception {
        for (int i = 0; i < 50; i++) {
            String body = mockMvc.perform(
                            get("/documents/" + docId)
                                    .servletPath("/documents/" + docId)
                                    .header("Authorization", "Bearer " + token))
                    .andReturn().getResponse().getContentAsString();
            JsonNode versions = om.readTree(body).at("/data/versions");
            if (versions.size() > 0) {
                String st = versions.get(0).get("status").asText();
                if ("READY".equals(st) || "FAILED".equals(st)) return st;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Timeout waiting READY/FAILED cho docId=" + docId
                + " — kiểm tra fileUploadExecutor hoặc race condition afterCommit.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 1: tạo tài liệu → 202 + STORED → poll READY → list check
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void adminCreate_returns202_versionNo1_STORED_thenPollsREADY_listHasDoc() throws Exception {
        byte[] bytes = "pdf-content-create-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Pha 1: tạo tài liệu → 202 + documentId + versionNo=1 STORED
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu A")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        JsonNode createNode = om.readTree(createBody);
        long docId = createNode.get("documentId").asLong();
        assertThat(docId).describedAs("documentId phải dương").isPositive();
        assertThat(createNode.get("currentVersionNo").asInt())
                .describedAs("version hiện hành phải là 1").isEqualTo(1);
        assertThat(createNode.get("status").asText())
                .describedAs("status ngay sau tạo phải STORED").isEqualTo("STORED");

        // Pha 2: poll → READY; FileChecksumProcessor chạy thật
        String finalStatus = waitReady(docId, admin());
        assertThat(finalStatus).describedAs("Pha 2 phải READY, không FAILED").isEqualTo("READY");

        // Checksum được điền sau khi READY
        String detailBody = mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode checksum = om.readTree(detailBody).at("/data/versions/0/checksum");
        assertThat(checksum.isMissingNode() || checksum.isNull())
                .describedAs("checksum phải được điền sau READY").isFalse();
        assertThat(checksum.asText()).isNotBlank();

        // GET /documents → có tài liệu, versionCount=1, currentVersionNo=1
        mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].versionCount").value(1))
                .andExpect(jsonPath("$.data[0].currentVersionNo").value(1));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 2: upload version 2 → 202 → poll READY → detail versions.length=2, hiện hành v2
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void uploadVersion2_returns202_thenREADY_currentBecomesV2() throws Exception {
        byte[] bytes = "pdf-version-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu ban đầu
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu V2")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(docId, admin());

        // Upload version 2 → 202
        MockMultipartFile v2file = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);
        mockMvc.perform(
                        multipart("/documents/" + docId + "/versions")
                                .file(v2file)
                                .param("note", "sửa")
                                .servletPath("/documents/" + docId + "/versions")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted());

        // Poll → READY version mới nhất
        waitReady(docId, admin());

        // GET /documents/{id} → versions length 2, hiện hành (versions[0]) versionNo=2
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.versions.length()").value(2))
                .andExpect(jsonPath("$.data.versions[0].versionNo").value(2));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 3: download version 1 → 200 + bytes khớp + Content-Disposition UTF-8
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void downloadVersion_returns200_bytesMatch_contentDispositionHasUtf8() throws Exception {
        byte[] bytes = "pdf-download-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu DL")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(docId, admin());

        // Lấy versionId của version 1 (versions[0] vì chỉ có 1 version)
        String detailBody = mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long v1Id = om.readTree(detailBody).at("/data/versions/0/versionId").asLong();

        // Download → 200, bytes khớp, Content-Disposition chứa filename*=UTF-8''
        byte[] downloaded = mockMvc.perform(
                        get("/documents/" + docId + "/versions/" + v1Id + "/download")
                                .servletPath("/documents/" + docId + "/versions/" + v1Id + "/download")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(downloaded).describedAs("bytes tải về phải khớp bytes gốc").isEqualTo(bytes);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 4: reprocess → 202 → poll READY lại
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void reprocess_returns202_thenPollsReady() throws Exception {
        byte[] bytes = "pdf-reprocess-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu RP")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(docId, admin());

        // Lấy versionId
        String detailBody = mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andReturn().getResponse().getContentAsString();
        long v1Id = om.readTree(detailBody).at("/data/versions/0/versionId").asLong();

        // Reprocess → 202 Accepted
        mockMvc.perform(
                        post("/documents/" + docId + "/versions/" + v1Id + "/reprocess")
                                .servletPath("/documents/" + docId + "/versions/" + v1Id + "/reprocess")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted());

        // Poll READY lại (processor chạy thật, không mock)
        String st = waitReady(docId, admin());
        assertThat(st).describedAs("Sau reprocess phải READY").isEqualTo("READY");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 5: xóa version 2 → 204 → hiện hành lùi về v1
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void deleteVersion2_returns204_currentRollsBackToV1() throws Exception {
        byte[] bytes = "pdf-version-delete-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Tạo tài liệu + version 1
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu VD")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();
        waitReady(docId, admin());

        // Upload version 2
        MockMultipartFile v2 = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);
        mockMvc.perform(
                        multipart("/documents/" + docId + "/versions")
                                .file(v2)
                                .param("note", "sửa")
                                .servletPath("/documents/" + docId + "/versions")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted());
        waitReady(docId, admin());

        // Xác nhận versions[0] hiện hành = v2
        String beforeDetail = mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andReturn().getResponse().getContentAsString();
        long v2Id = om.readTree(beforeDetail).at("/data/versions/0/versionId").asLong();
        assertThat(om.readTree(beforeDetail).at("/data/versions/0/versionNo").asInt())
                .describedAs("Trước khi xóa, hiện hành phải là v2").isEqualTo(2);

        // DELETE version 2 → 204
        mockMvc.perform(
                        delete("/documents/" + docId + "/versions/" + v2Id)
                                .servletPath("/documents/" + docId + "/versions/" + v2Id)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // GET /documents/{id} → versions length 1, hiện hành lùi về versionNo=1
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.versions.length()").value(1))
                .andExpect(jsonPath("$.data.versions[0].versionNo").value(1));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 6: PUT metadata → 204 → list thấy tên/category mới
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void updateMeta_returns204_listReflectsNewNameAndCategory() throws Exception {
        byte[] bytes = "pdf-update-meta-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu A")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT → 204; đổi danh mục từ id=1 (MOLD) sang id=2 (QC)
        String updateJson = "{\"name\":\"Tài liệu A2\",\"categoryId\":2}";
        mockMvc.perform(
                        put("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // GET /documents → list thấy tên mới + category(label)=QC + categoryId=2
        mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Tài liệu A2"))
                .andExpect(jsonPath("$.data[0].categoryId").value(2))
                .andExpect(jsonPath("$.data[0].category").value("QC"));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 7 (RBAC): DELETE document — HPD02 (DOC_EDITOR, KHÔNG document.delete) → 403;
    //                              HPD01 (DOC_ADMIN) → 204; list rỗng
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void rbacDelete_editorForbidden_adminSucceeds_listEmpty() throws Exception {
        byte[] bytes = "pdf-rbac-delete-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu bằng HPD01
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu RBAC")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // HPD02 (DOC_EDITOR — không có document.delete) → 403
        mockMvc.perform(
                        delete("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + editor()))
                .andExpect(status().isForbidden());

        // Tài liệu vẫn còn (HPD02 không xóa được) — xác nhận qua GET
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk());

        // HPD01 (DOC_ADMIN — có document.delete) → 204
        mockMvc.perform(
                        delete("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // GET /documents → list rỗng (tài liệu vừa bị soft-delete)
        mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 8: ext không hỗ trợ (.txt) → 400
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_unsupportedExt_returns400() throws Exception {
        MockMultipartFile txt = new MockMultipartFile(
                "file", "a.txt", "text/plain", "not-a-doc".getBytes());

        // .txt không trong DocFile.ALLOWED_EXT → ServiceException 400
        mockMvc.perform(
                        multipart("/documents")
                                .file(txt)
                                .param("name", "Tài liệu TXT")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 9: HPD03 (DOC_VIEWER) POST /documents → 403
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void viewerCreate_returns403() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "a.pdf", "application/pdf", "x".getBytes());

        // HPD03 chỉ có document.view → POST /documents cần document.create → 403
        mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu Viewer")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + viewer()))
                .andExpect(status().isForbidden());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 10: GET /documents/9999 → 404
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void getDocument_notFound_returns404() throws Exception {
        mockMvc.perform(
                        get("/documents/9999")
                                .servletPath("/documents/9999")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNotFound());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 11: categoryId hợp lệ (seed QC id=2) → list/detail trả category(label)=QC + categoryId=2
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_validCategoryId_listAndDetailReturnLabelAndId() throws Exception {
        byte[] bytes = "pdf-valid-category-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu ValidCat")
                                .param("categoryId", "2")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long docId = om.readTree(createBody).get("documentId").asLong();
        assertThat(docId).isPositive();

        // list → category = "QC" (label) + categoryId = 2 cho tài liệu vừa tạo
        String listBody = mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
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
        assertThat(found).describedAs("list phải chứa tài liệu vừa tạo").isNotNull();
        assertThat(found.get("category").asText()).describedAs("list category = label QC").isEqualTo("QC");
        assertThat(found.get("categoryId").asLong()).describedAs("list categoryId = 2").isEqualTo(2);

        // detail → category = "QC", categoryId = 2
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("QC"))
                .andExpect(jsonPath("$.data.categoryId").value(2));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 12: categoryId rác (không tồn tại) → 400 (chặn FK rác, danh mục chỉ-chọn)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_invalidCategoryId_returns400() throws Exception {
        byte[] bytes = "pdf-invalid-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu BadCat")
                                .param("categoryId", "999999")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 13: categoryId rỗng (không gửi) → category + categoryId = null trong list
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void create_emptyCategory_categoryNullInList() throws Exception {
        byte[] bytes = "pdf-empty-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu NoCat")
                                // Không gửi param categoryId
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // list → category + categoryId của tài liệu này phải null
        String listBody = mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode listData = om.readTree(listBody).get("data");
        for (JsonNode item : listData) {
            if (item.get("documentId").asLong() == docId) {
                assertThat(item.get("category").isNull())
                        .describedAs("categoryId rỗng khi tạo → category phải null trong list").isTrue();
                assertThat(item.get("categoryId").isNull())
                        .describedAs("categoryId rỗng khi tạo → categoryId phải null trong list").isTrue();
                break;
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 14: GET /document-categories → 200 + list có ít nhất 3 seed items
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void getDocumentCategories_returns200_withSeedItems() throws Exception {
        mockMvc.perform(
                        get("/document-categories")
                                .servletPath("/document-categories")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 15: PUT metadata với categoryId rác (không tồn tại) → 400
    //         UPDATE cũng phải chặn FK rác như CREATE, danh mục chỉ-chọn
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void update_invalidCategoryId_returns400() throws Exception {
        byte[] bytes = "pdf-update-invalid-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu với categoryId hợp lệ
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu UpdateBadCat")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT với categoryId rác → 400 (danh mục chỉ-chọn từ master_data, chặn FK rác)
        String updateJson = "{\"name\":\"Tài liệu UpdateBadCat\",\"categoryId\":999999}";
        mockMvc.perform(
                        put("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isBadRequest());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ca 16: PUT metadata KHÔNG gửi categoryId → category cũ GIỮ NGUYÊN
    //         semantics "null = không đổi" nhờ updateByPrimaryKeySelective skip null
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void update_nullCategoryId_preservesExistingCategory() throws Exception {
        byte[] bytes = "pdf-update-null-cat-test".getBytes();
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", bytes);

        // Setup: tạo tài liệu với categoryId=1 (MOLD)
        String createBody = mockMvc.perform(
                        multipart("/documents")
                                .file(pdf)
                                .param("name", "Tài liệu CatPreserve")
                                .param("categoryId", "1")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long docId = om.readTree(createBody).get("documentId").asLong();

        // PUT không gửi categoryId (null = không đổi) → 204
        String updateJson = "{\"name\":\"Tài liệu CatPreserved\"}";
        mockMvc.perform(
                        put("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateJson)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isNoContent());

        // GET list → tìm doc, assert categoryId và category(label) vẫn = 1/MOLD
        String listBody = mockMvc.perform(
                        get("/documents")
                                .servletPath("/documents")
                                .header("Authorization", "Bearer " + admin()))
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
        assertThat(found).describedAs("list phải chứa tài liệu vừa cập nhật").isNotNull();
        assertThat(found.get("categoryId").asLong())
                .describedAs("categoryId phải giữ nguyên = 1 (MOLD) khi PUT không gửi categoryId").isEqualTo(1L);
        assertThat(found.get("category").asText())
                .describedAs("category label phải giữ nguyên = MOLD khi PUT không gửi categoryId").isEqualTo("MOLD");

        // GET detail → xác nhận thêm ở detail endpoint
        mockMvc.perform(
                        get("/documents/" + docId)
                                .servletPath("/documents/" + docId)
                                .header("Authorization", "Bearer " + admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryId").value(1))
                .andExpect(jsonPath("$.data.category").value("MOLD"));
    }
}
