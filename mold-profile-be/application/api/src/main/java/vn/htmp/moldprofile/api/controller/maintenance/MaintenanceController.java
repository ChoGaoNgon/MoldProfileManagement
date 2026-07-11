package vn.htmp.moldprofile.api.controller.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.maintenance.MaintenanceService;
import vn.htmp.moldprofile.dto.maintenance.request.CompleteMaintenanceRequest;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceRecordResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;

/** Bảo dưỡng khuôn (#59) — danh sách khuôn đến hạn + tài liệu tham khảo + luồng 2 bước bắt đầu/hoàn tất. */
@Tag(name = "MaintenanceController", description = "Bảo dưỡng khuôn — đến hạn + tài liệu tham khảo + bắt đầu/hoàn tất")
@RestController
@AllArgsConstructor
public class MaintenanceController extends AbstractBaseController {

    private final MaintenanceService maintenanceService;

    @Operation(summary = "Danh sách khuôn production đến hạn bảo dưỡng (quá shot hoặc quá ngày)")
    @PreAuthorize("hasAuthority('maintenance.view')")
    @GetMapping(value = "${endpoint.maintenance.due}")
    public ResponseEntity<MaintenanceDueResponse> due() {
        return ResponseEntity.ok(maintenanceService.getDue());
    }

    @Operation(summary = "Tài liệu tham khảo bảo dưỡng, nhóm theo loại (hướng dẫn/lưu ý/check sheet)")
    @PreAuthorize("hasAuthority('maintenance.view')")
    @GetMapping(value = "${endpoint.maintenance.references}")
    public ResponseEntity<MaintenanceReferencesResponse> references() {
        return ResponseEntity.ok(maintenanceService.getReferences());
    }

    @Operation(summary = "Bắt đầu bảo dưỡng khuôn — tạo record in_progress + chuyển khuôn sang status=maintenance (409 nếu đang bảo dưỡng)")
    @PreAuthorize("hasAuthority('maintenance.record')")
    @PostMapping(value = "${endpoint.maintenance.start}")
    public ResponseEntity<MaintenanceRecordResponse> start(@PathVariable("id") Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(maintenanceService.start(id));
    }

    @Operation(summary = "Hoàn tất bảo dưỡng — lưu check sheet + overall_result auto + reset shot/status khuôn về active")
    @PreAuthorize("hasAuthority('maintenance.record')")
    @PostMapping(value = "${endpoint.maintenance.complete}")
    public ResponseEntity<MaintenanceRecordResponse> complete(@PathVariable("recordId") Long recordId,
            @Valid @RequestBody CompleteMaintenanceRequest req, BindingResult br) throws Exception {
        req.setRecordId(recordId);
        return ResponseEntity.ok((MaintenanceRecordResponse) bindingResultWithValidate(br, req, maintenanceService::complete));
    }

    @Operation(summary = "Bản ghi bảo dưỡng gần nhất của khuôn (data=null nếu chưa từng bảo dưỡng)")
    @PreAuthorize("hasAuthority('maintenance.view')")
    @GetMapping(value = "${endpoint.maintenance.get}")
    public ResponseEntity<MaintenanceRecordResponse> get(@PathVariable("id") Long id) {
        return ResponseEntity.ok(maintenanceService.getMoldMaintenance(id));
    }
}
