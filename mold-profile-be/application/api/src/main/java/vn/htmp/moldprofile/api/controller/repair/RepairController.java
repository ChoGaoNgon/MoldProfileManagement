package vn.htmp.moldprofile.api.controller.repair;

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
import vn.htmp.moldprofile.business.service.repair.RepairService;
import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;
import vn.htmp.moldprofile.dto.repair.request.CreateRepairRequest;
import vn.htmp.moldprofile.dto.repair.response.DefectTypeResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairMutationResponse;

/** Sửa chữa khuôn (#58) — tạo phiếu sửa chữa (ghi nhận lỗi NG) + danh mục lỗi. */
@Tag(name = "RepairController", description = "Sửa chữa khuôn (repairs) — tạo phiếu + danh mục lỗi")
@RestController
@AllArgsConstructor
public class RepairController extends AbstractBaseController {

    private final RepairService repairService;

    @Operation(summary = "Ghi nhận phiếu sửa chữa khuôn (multipart, kèm ảnh lỗi) — chuyển molds.status sang repair")
    @PreAuthorize("hasAuthority('incident.create')")
    @PostMapping(value = "${endpoint.repair.create}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RepairMutationResponse> create(@PathVariable("id") Long id,
            @Valid @ModelAttribute CreateRepairRequest request, BindingResult bindingResult) throws Exception {
        request.setMoldId(id);
        RepairMutationResponse response = (RepairMutationResponse)
                bindingResultWithValidate(bindingResult, request, (CreateRepairDxo dxo) -> repairService.create(dxo));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Danh mục lỗi (master_data category defectType) cho form ghi nhận sửa chữa")
    @PreAuthorize("hasAuthority('incident.view')")
    @GetMapping(value = "${endpoint.repair.defect_types}")
    public ResponseEntity<DefectTypeResponse> defectTypes() {
        return ResponseEntity.ok(DefectTypeResponse.of(repairService.listDefectTypes()));
    }
}
