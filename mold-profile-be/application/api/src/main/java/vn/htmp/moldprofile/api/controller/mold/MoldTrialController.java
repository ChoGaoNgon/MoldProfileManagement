package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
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
}
