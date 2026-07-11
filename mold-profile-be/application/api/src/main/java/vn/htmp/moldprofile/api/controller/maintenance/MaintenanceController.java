package vn.htmp.moldprofile.api.controller.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.maintenance.MaintenanceService;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;

/** Bảo dưỡng khuôn (#59) — danh sách khuôn đến hạn + tài liệu tham khảo (hướng dẫn/lưu ý/check sheet). */
@Tag(name = "MaintenanceController", description = "Bảo dưỡng khuôn — đến hạn + tài liệu tham khảo")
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
}
