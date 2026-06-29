package vn.htmp.moldprofile.api.controller.document;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.document.DocumentService;
import vn.htmp.moldprofile.business.service.masterdata.MasterDataService;
import vn.htmp.moldprofile.dto.document.dxo.AddVersionDxo;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.dto.document.request.AddVersionRequest;
import vn.htmp.moldprofile.dto.document.request.CreateDocumentRequest;
import vn.htmp.moldprofile.dto.document.request.UpdateDocumentRequest;
import vn.htmp.moldprofile.dto.document.response.DocumentDetailResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentListResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentView;
import vn.htmp.moldprofile.dto.document.response.VersionView;
import vn.htmp.moldprofile.dto.masterdata.response.MasterDataListResponse;
import vn.htmp.moldprofile.framework.constants.MasterDataCategory;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;

@Tag(name = "DocumentController", description = "Thư viện tài liệu chung — versioning + upload 2 pha")
@RestController
@AllArgsConstructor
public class DocumentController extends AbstractBaseController {

    private final DocumentService service;
    /**
     * Dùng cho endpoint GET /document-categories (combobox FE).
     * Không gated master.manage — bất kỳ user có document.view đều đọc được danh sách.
     */
    private final MasterDataService masterDataService;

    @Operation(summary = "Danh sách tài liệu kèm version hiện hành")
    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.list}")
    public ResponseEntity<DocumentListResponse> list() {
        return ResponseEntity.ok(DocumentListResponse.of(service.list()));
    }

    /**
     * Tạo tài liệu mới + version 1 (multipart).
     * 202 Accepted: file đã lưu STORED, checksum đang xử lý nền.
     */
    @Operation(summary = "Tạo tài liệu mới + upload file (202 = đã nhận, đang xử lý nền)")
    @PreAuthorize("hasAuthority('document.create')")
    @PostMapping(value = "${endpoint.document.create}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentView> create(
            @Valid @ModelAttribute CreateDocumentRequest req,
            BindingResult br)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(
                (DocumentView) bindingResultWithValidate(br, req,
                        (CreateDocumentDxo dxo) -> service.create(dxo)));
    }

    @Operation(summary = "Chi tiết tài liệu kèm toàn bộ version active")
    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.detail}")
    public ResponseEntity<DocumentDetailResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(service.get(id));
    }

    @Operation(summary = "Cập nhật tên + category tài liệu")
    @PreAuthorize("hasAuthority('document.create')")
    @PutMapping("${endpoint.document.update}")
    public ResponseEntity<Void> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateDocumentRequest req,
            BindingResult br)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        req.setDocumentId(id);
        // updateMetaDxo là adapter default trong DocumentService: gọi updateMeta rồi trả null.
        bindingResultWithValidate(br, req, service::updateMetaDxo);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Xóa mềm tài liệu và toàn bộ version")
    @PreAuthorize("hasAuthority('document.delete')")
    @DeleteMapping("${endpoint.document.delete}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Thêm version mới cho tài liệu (multipart).
     * 202 Accepted: file đã lưu STORED, checksum đang xử lý nền.
     */
    @Operation(summary = "Thêm version mới cho tài liệu (202 = đã nhận, đang xử lý nền)")
    @PreAuthorize("hasAuthority('document.upload')")
    @PostMapping(value = "${endpoint.document.version_add}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VersionView> addVersion(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute AddVersionRequest req,
            BindingResult br)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        req.setDocumentId(id);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(
                (VersionView) bindingResultWithValidate(br, req,
                        (AddVersionDxo dxo) -> service.addVersion(dxo)));
    }

    @Operation(summary = "Tải file của version về (Bearer token yêu cầu)")
    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.version_download}")
    public ResponseEntity<Resource> download(
            @PathVariable("id") Long id,
            @PathVariable("vId") Long vId) {
        String originalName = service.downloadName(id, vId);
        Resource resource = service.download(id, vId);
        // RFC 5987 — tên file tiếng Việt / ký tự đặc biệt cần encode UTF-8.
        ContentDisposition cd = ContentDisposition.attachment()
                .filename(originalName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @Operation(summary = "Kích hoạt lại checksum pha 2 (dùng khi version FAILED)")
    @PreAuthorize("hasAuthority('document.upload')")
    @PostMapping("${endpoint.document.version_reprocess}")
    public ResponseEntity<Void> reprocess(
            @PathVariable("id") Long id,
            @PathVariable("vId") Long vId) {
        service.reprocess(id, vId);
        return ResponseEntity.accepted().build();
    }

    @Operation(summary = "Xóa mềm 1 version")
    @PreAuthorize("hasAuthority('document.delete')")
    @DeleteMapping("${endpoint.document.version_delete}")
    public ResponseEntity<Void> deleteVersion(
            @PathVariable("id") Long id,
            @PathVariable("vId") Long vId) {
        service.deleteVersion(id, vId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Danh sách danh mục tài liệu active (documentCategory) — phục vụ combobox FE.
     * Gated {@code document.view}: người soạn tài liệu (không có master.manage) vẫn đọc được.
     * CRUD quản lý danh mục → {@code /master-data/documentCategory} (gated master.manage).
     */
    @Operation(summary = "Danh sách danh mục tài liệu (combobox — quyền document.view)")
    @PreAuthorize("hasAuthority('document.view')")
    @GetMapping("${endpoint.document.categories}")
    public ResponseEntity<MasterDataListResponse> categories() {
        return ResponseEntity.ok(MasterDataListResponse.of(
                masterDataService.list(MasterDataCategory.DOCUMENT_CATEGORY)));
    }
}
