package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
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
import vn.htmp.moldprofile.business.service.mold.MoldHandoverService;
import vn.htmp.moldprofile.dto.mold.handover.dxo.HandoverDxo;
import vn.htmp.moldprofile.dto.mold.handover.request.HandoverRequest;
import vn.htmp.moldprofile.dto.mold.handover.response.HandoverResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.nio.charset.StandardCharsets;

/** Bàn giao khuôn mới (NMD) → MP: ghi hồ sơ bàn giao + chuyển stage sang sản xuất. */
@Tag(name = "MoldHandoverController", description = "Bàn giao khuôn mới sang sản xuất (mold_handovers)")
@RestController
@AllArgsConstructor
public class MoldHandoverController extends AbstractBaseController {

    private final MoldHandoverService moldHandoverService;

    @Operation(summary = "Ghi nhận bàn giao khuôn (multipart, kèm hồ sơ) — chuyển stage sang production")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.handover.record}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<HandoverResponse> record(@PathVariable("id") Long id,
            @Valid @ModelAttribute HandoverRequest req, BindingResult br) throws Exception {
        req.setMoldId(id);
        HandoverResponse.HandoverData data = (HandoverResponse.HandoverData)
                bindingResultWithValidate(br, req, (HandoverDxo dxo) -> moldHandoverService.handover(dxo));
        return ResponseEntity.status(HttpStatus.CREATED).body(HandoverResponse.of(data));
    }

    @Operation(summary = "Xem hồ sơ bàn giao của khuôn (data=null nếu chưa bàn giao)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.handover.get}")
    public ResponseEntity<HandoverResponse> get(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldHandoverService.getHandover(id));
    }

    @Operation(summary = "Xem/tải hồ sơ đính kèm bàn giao (inline)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold_handover_file.download}")
    public ResponseEntity<Resource> file(@PathVariable("fileId") Long fileId) {
        FileEntity meta = moldHandoverService.handoverFile(fileId);
        Resource res = moldHandoverService.download(fileId);
        ContentDisposition cd = ContentDisposition.inline()
                .filename(meta.getOriginalName(), StandardCharsets.UTF_8).build();
        MediaType ct = resolveContentType(meta.getContentType());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).contentType(ct).body(res);
    }

    private static MediaType resolveContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) return MediaType.APPLICATION_OCTET_STREAM;
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
