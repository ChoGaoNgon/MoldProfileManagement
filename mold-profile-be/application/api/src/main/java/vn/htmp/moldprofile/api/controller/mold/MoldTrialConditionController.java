package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldTrialService;
import vn.htmp.moldprofile.dto.mold.trial.dxo.ResolveConditionDxo;
import vn.htmp.moldprofile.dto.mold.trial.request.ResolveConditionRequest;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Serve ảnh "hiện trạng" (mold_trial_conditions) đính kèm ghi nhận thử khuôn. */
@Tag(name = "MoldTrialConditionController", description = "Hiện trạng thử khuôn (mold_trial_conditions)")
@RestController
@AllArgsConstructor
public class MoldTrialConditionController extends AbstractBaseController {

    private final MoldTrialService moldTrialService;

    @Operation(summary = "Xem/tải ảnh hiện trạng thử khuôn (inline)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold_trial_cond_file.download}")
    public ResponseEntity<org.springframework.core.io.Resource> file(@PathVariable("fileId") Long fileId) {
        FileEntity meta = moldTrialService.conditionFile(fileId);
        org.springframework.core.io.Resource res = moldTrialService.downloadCondition(fileId);
        ContentDisposition cd = ContentDisposition.inline()
                .filename(meta.getOriginalName(), StandardCharsets.UTF_8).build();
        MediaType ct = resolveContentType(meta.getContentType());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).contentType(ct).body(res);
    }

    @Operation(summary = "Cập nhật tình hình giải quyết 1 dòng hiện trạng")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PatchMapping(value = "${endpoint.mold_trial_condition.update}")
    public ResponseEntity<?> resolve(@PathVariable("conditionId") Long conditionId,
            @Valid @RequestBody ResolveConditionRequest req, BindingResult br) throws Exception {
        req.setConditionId(conditionId);
        // Bọc thủ công {data: ConditionData} — ConditionData không extends RESPONSE (mirror MoldTrialController#record).
        Object data = bindingResultWithValidate(br, req, (ResolveConditionDxo dxo) -> moldTrialService.resolveCondition(dxo));
        return ResponseEntity.ok(Map.of("data", data));
    }

    /**
     * content_type lưu ở DB có thể null hoặc không hợp lệ (dữ liệu cũ/legacy, upload từ nguồn
     * ngoài chuẩn) — không để {@link InvalidMediaTypeException} làm vỡ response thành 500,
     * fallback về octet-stream (trình duyệt tự xử lý như file tải xuống). (Mirror
     * {@link MoldTrialController#resolveContentType(String)}.)
     */
    private static MediaType resolveContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) return MediaType.APPLICATION_OCTET_STREAM;
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
