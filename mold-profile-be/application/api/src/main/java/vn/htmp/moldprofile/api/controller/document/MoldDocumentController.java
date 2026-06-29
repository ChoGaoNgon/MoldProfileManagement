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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.document.DocumentService;
import vn.htmp.moldprofile.dto.document.dxo.AddVersionDxo;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.dto.document.dxo.UpdateDocumentDxo;
import vn.htmp.moldprofile.dto.document.request.UpdateDocumentRequest;
import vn.htmp.moldprofile.dto.document.response.DocumentDetailResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentListResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentView;
import vn.htmp.moldprofile.dto.document.response.VersionView;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;

/**
 * Tài liệu theo khuôn — endpoint song song với DocumentController nhưng scope theo moldId.
 * Mọi thao tác theo docId đều verify tài liệu thuộc đúng khuôn (findActiveOrThrowScoped) trước khi xử lý.
 */
@Tag(name = "MoldDocumentController", description = "Tài liệu theo khuôn — versioning + upload 2 pha (scope /molds/{moldId}/documents)")
@RestController
@AllArgsConstructor
public class MoldDocumentController extends AbstractBaseController {

    private final DocumentService service;

    @Operation(summary = "Danh sách tài liệu của khuôn kèm version hiện hành")
    @PreAuthorize("hasAuthority('mold.document.view')")
    @GetMapping("${endpoint.mold_document.list}")
    public ResponseEntity<DocumentListResponse> list(@PathVariable("moldId") Long moldId) {
        return ResponseEntity.ok(DocumentListResponse.of(service.listByMold(moldId)));
    }

    /**
     * Tạo tài liệu mới gắn với khuôn + version 1 (multipart).
     * 202 Accepted: file đã lưu STORED, checksum đang xử lý nền.
     */
    @Operation(summary = "Tạo tài liệu mới cho khuôn + upload file (202 = đã nhận, đang xử lý nền)")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @PostMapping(value = "${endpoint.mold_document.create}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentView> create(
            @PathVariable("moldId") Long moldId,
            @RequestParam("name") String name,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam("file") MultipartFile file) {
        if (name == null || name.isBlank()) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Tên tài liệu bắt buộc");
        }
        if (name.trim().length() > 255) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Tên tài liệu tối đa 255 ký tự");
        }
        if (category != null && category.length() > 100) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Category tối đa 100 ký tự");
        }
        CreateDocumentDxo dxo = new CreateDocumentDxo();
        dxo.setName(name.trim());
        dxo.setCategory(category);
        dxo.setFile(file);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.createForMold(moldId, dxo));
    }

    @Operation(summary = "Chi tiết tài liệu khuôn kèm toàn bộ version active")
    @PreAuthorize("hasAuthority('mold.document.view')")
    @GetMapping("${endpoint.mold_document.detail}")
    public ResponseEntity<DocumentDetailResponse> detail(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId) {
        return ResponseEntity.ok(service.getScoped(moldId, docId));
    }

    @Operation(summary = "Cập nhật tên + category tài liệu khuôn")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @PutMapping("${endpoint.mold_document.update}")
    public ResponseEntity<Void> update(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId,
            @Valid @RequestBody UpdateDocumentRequest req,
            BindingResult br)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        req.setDocumentId(docId);
        bindingResultWithValidate(br, req, (UpdateDocumentDxo dxo) -> {
            service.updateMetaScoped(moldId, dxo);
            return null;
        });
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Xóa mềm tài liệu khuôn và toàn bộ version")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @DeleteMapping("${endpoint.mold_document.delete}")
    public ResponseEntity<Void> delete(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId) {
        service.deleteScoped(moldId, docId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Thêm version mới cho tài liệu khuôn (multipart).
     * 202 Accepted: file đã lưu STORED, checksum đang xử lý nền.
     */
    @Operation(summary = "Thêm version mới cho tài liệu khuôn (202 = đã nhận, đang xử lý nền)")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @PostMapping(value = "${endpoint.mold_document.version_add}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VersionView> addVersion(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "note", required = false) String note) {
        AddVersionDxo dxo = new AddVersionDxo();
        dxo.setDocumentId(docId);
        dxo.setFile(file);
        dxo.setNote(note);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(service.addVersionScoped(moldId, dxo));
    }

    @Operation(summary = "Tải file của version khuôn về (Bearer token yêu cầu)")
    @PreAuthorize("hasAuthority('mold.document.view')")
    @GetMapping("${endpoint.mold_document.version_download}")
    public ResponseEntity<Resource> download(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId,
            @PathVariable("vId") Long vId) {
        String originalName = service.downloadNameScoped(moldId, docId, vId);
        Resource resource = service.downloadScoped(moldId, docId, vId);
        // RFC 5987 — tên file tiếng Việt / ký tự đặc biệt cần encode UTF-8.
        ContentDisposition cd = ContentDisposition.attachment()
                .filename(originalName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @Operation(summary = "Kích hoạt lại checksum pha 2 cho version khuôn (dùng khi FAILED)")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @PostMapping("${endpoint.mold_document.version_reprocess}")
    public ResponseEntity<Void> reprocess(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId,
            @PathVariable("vId") Long vId) {
        service.reprocessScoped(moldId, docId, vId);
        return ResponseEntity.accepted().build();
    }

    @Operation(summary = "Xóa mềm 1 version tài liệu khuôn")
    @PreAuthorize("hasAuthority('mold.document.edit')")
    @DeleteMapping("${endpoint.mold_document.version_delete}")
    public ResponseEntity<Void> deleteVersion(
            @PathVariable("moldId") Long moldId,
            @PathVariable("docId") Long docId,
            @PathVariable("vId") Long vId) {
        service.deleteVersionScoped(moldId, docId, vId);
        return ResponseEntity.noContent().build();
    }
}
