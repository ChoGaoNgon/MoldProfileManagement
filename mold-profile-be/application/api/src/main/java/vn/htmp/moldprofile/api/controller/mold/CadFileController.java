package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.CadFileService;
import vn.htmp.moldprofile.dto.mold.cad.response.CadFileListResponse;
import vn.htmp.moldprofile.dto.mold.cad.response.CadFileResponse;
import vn.htmp.moldprofile.dto.mold.cad.response.CadFileView;

@Tag(name = "CadFileController", description = "Upload và quản lý file CAD 2 pha của khuôn")
@RestController
@AllArgsConstructor
public class CadFileController extends AbstractBaseController {

    private final CadFileService cadFileService;

    /**
     * Upload file CAD (pha 1 sync): lưu file + tạo row STORED → trả 202 Accepted ngay.
     * Pha 2 (checksum SHA-256 → READY/FAILED) chạy nền trên fileUploadExecutor.
     * Client poll GET /cad-files/{fileId} để theo dõi trạng thái.
     */
    @Operation(summary = "Upload file CAD cho khuôn (202 = đã nhận, đang xử lý nền)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.cad.upload}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CadFileResponse> upload(
            @PathVariable("id") Long id,
            @RequestParam("file") MultipartFile file) {
        CadFileView view = cadFileService.upload(id, file);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(CadFileResponse.of(view));
    }

    @Operation(summary = "Danh sách file CAD của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.cad.list}")
    public ResponseEntity<CadFileListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(CadFileListResponse.of(cadFileService.list(id)));
    }

    @Operation(summary = "Trạng thái xử lý file CAD (poll sau upload)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.cad_file.status}")
    public ResponseEntity<CadFileResponse> status(@PathVariable("fileId") Long fileId) {
        return ResponseEntity.ok(CadFileResponse.of(cadFileService.status(fileId)));
    }

    @Operation(summary = "Tải xuống file CAD (streaming, cần Bearer token)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.cad_file.download}")
    public ResponseEntity<Resource> download(@PathVariable("fileId") Long fileId) {
        CadFileView meta = cadFileService.status(fileId);
        Resource resource = cadFileService.download(fileId);
        // RFC 5987 — tên file tiếng Việt / ký tự đặc biệt cần encode UTF-8.
        ContentDisposition cd = ContentDisposition.attachment()
                .filename(meta.getOriginalName(), java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @Operation(summary = "Kích hoạt lại xử lý checksum (dùng khi file FAILED)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.cad_file.reprocess}")
    public ResponseEntity<Void> reprocess(@PathVariable("fileId") Long fileId) {
        cadFileService.reprocess(fileId);
        return ResponseEntity.accepted().build();
    }

    @Operation(summary = "Xóa mềm file CAD (file vật lý dọn bằng job P6)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @DeleteMapping(value = "${endpoint.cad_file.delete}")
    public ResponseEntity<Void> delete(@PathVariable("fileId") Long fileId) {
        cadFileService.delete(fileId);
        return ResponseEntity.noContent().build();
    }
}
