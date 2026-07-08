package vn.htmp.moldprofile.api.controller.mold;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldMilestoneService;
import vn.htmp.moldprofile.dto.mold.milestone.request.SaveMilestonesRequest;
import vn.htmp.moldprofile.dto.mold.milestone.response.MilestoneListResponse;

@Tag(name = "MoldMilestoneController", description = "Kế hoạch mốc thử khuôn")
@RestController
@AllArgsConstructor
public class MoldMilestoneController extends AbstractBaseController {

    private final MoldMilestoneService moldMilestoneService;

    @Operation(summary = "Danh sách mốc kế hoạch của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.milestones.list}")
    public ResponseEntity<MilestoneListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldMilestoneService.list(id));
    }

    @Operation(summary = "Lưu (bulk upsert theo code) danh sách mốc kế hoạch")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PutMapping(value = "${endpoint.mold.milestones.save}")
    public ResponseEntity<MilestoneListResponse> save(@PathVariable("id") Long id,
            @Valid @RequestBody SaveMilestonesRequest req, BindingResult br) throws Exception {
        req.setMoldId(id);
        return ResponseEntity.ok((MilestoneListResponse) bindingResultWithValidate(br, req, moldMilestoneService::save));
    }
}
