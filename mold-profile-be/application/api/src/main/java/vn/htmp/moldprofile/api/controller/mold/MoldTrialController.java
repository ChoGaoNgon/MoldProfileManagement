package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldTrialService;
import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.request.RecordTrialRequest;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.util.Map;

@Tag(name = "MoldTrialController", description = "Ghi nhận thử khuôn (NMD)")
@RestController
@AllArgsConstructor
public class MoldTrialController extends AbstractBaseController {

    private final MoldTrialService moldTrialService;

    @Operation(summary = "Danh sách ghi nhận thử khuôn của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.trial.list}")
    public ResponseEntity<MoldTrialListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldTrialService.list(id));
    }

    @Operation(summary = "Ghi nhận 1 bước thử khuôn (multipart, kèm file)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.trial.record}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> record(@PathVariable("id") Long id,
            @Valid @ModelAttribute RecordTrialRequest req, BindingResult br) throws Exception {
        req.setMoldId(id);
        // Bọc thủ công {data: TrialData} cho khớp FE unwrap .data.data (khác các response khác tự extends RESPONSE).
        Object data = bindingResultWithValidate(br, req, (RecordTrialDxo dxo) -> moldTrialService.record(dxo));
        Map<String, Object> body = Map.of("data", data);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @Operation(summary = "Xem/tải file đính kèm thử khuôn (ảnh inline)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold_trial_file.download}")
    public ResponseEntity<org.springframework.core.io.Resource> file(@PathVariable("fileId") Long fileId) {
        FileEntity meta = moldTrialService.trialFile(fileId);
        org.springframework.core.io.Resource res = moldTrialService.download(fileId);
        ContentDisposition cd = ContentDisposition.inline()
                .filename(meta.getOriginalName(), java.nio.charset.StandardCharsets.UTF_8).build();
        MediaType ct = resolveContentType(meta.getContentType());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).contentType(ct).body(res);
    }

    /**
     * content_type lưu ở DB có thể null hoặc không hợp lệ (dữ liệu cũ/legacy, upload từ nguồn
     * ngoài chuẩn) — không để {@link org.springframework.http.InvalidMediaTypeException} làm vỡ
     * response thành 500, fallback về octet-stream (trình duyệt tự xử lý như file tải xuống).
     */
    private static MediaType resolveContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) return MediaType.APPLICATION_OCTET_STREAM;
        try {
            return MediaType.parseMediaType(contentType);
        } catch (org.springframework.http.InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
