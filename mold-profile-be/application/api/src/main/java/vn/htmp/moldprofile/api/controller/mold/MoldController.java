package vn.htmp.moldprofile.api.controller.mold;

import com.github.pagehelper.Page;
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
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.business.service.repair.RepairService;
import vn.htmp.moldprofile.dto.mold.activity.response.MoldActivityListResponse;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.request.MoldCreateRequest;
import vn.htmp.moldprofile.dto.mold.request.MoldListRequest;
import vn.htmp.moldprofile.dto.mold.request.MoldUpdateRequest;
import vn.htmp.moldprofile.dto.mold.response.MoldListResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldOverviewResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse;
import vn.htmp.moldprofile.dto.mold.response.NewMoldKpiResponse;
import vn.htmp.moldprofile.dto.mold.shot.request.RecordShotRequest;
import vn.htmp.moldprofile.dto.mold.shot.response.ShotRecordResponse;
import vn.htmp.moldprofile.dto.repair.response.NgKpiResponse;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "MoldController", description = "Quản lý khuôn (xem danh sách + chi tiết)")
@RestController
@AllArgsConstructor
public class MoldController extends AbstractBaseController {

    private final MoldService moldService;
    // Dashboard NG (#60, Task 1): số liệu build từ repairs (RepairService), nhưng route /molds/ng-kpi
    // đặt ở đây theo đúng convention các endpoint dashboard /molds/summary + /molds/new-mold-kpi.
    private final RepairService repairService;

    @Operation(summary = "Danh sách khuôn (paginate + filter)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<MoldListResponse> list(@Valid MoldListRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<Mold> page = (Page<Mold>) bindingResultWithValidate(bindingResult, request, moldService::listMolds);
        List<Long> ids = page.getResult().stream().map(Mold::getMoldId).collect(Collectors.toList());
        return ResponseEntity.ok(MoldListResponse.of(page, moldService.productCodesByMoldIds(ids)));
    }

    @Operation(summary = "Chi tiết khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.detail}")
    public ResponseEntity<MoldResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(MoldResponse.of(moldService.getMold(id)));
    }

    @Operation(summary = "Tạo khuôn (stage=develop)")
    @PreAuthorize("hasAuthority('mold.create')")
    @PostMapping(value = "${endpoint.mold.create}")
    public ResponseEntity<MoldResponse> create(@Valid @RequestBody MoldCreateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Mold created = (Mold) bindingResultWithValidate(bindingResult, request, moldService::createMold);
        return ResponseEntity.status(HttpStatus.CREATED).body(MoldResponse.of(created));
    }

    @Operation(summary = "Sửa khuôn")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PutMapping(value = "${endpoint.mold.update}")
    public ResponseEntity<MoldResponse> update(@PathVariable("id") Long id,
            @Valid @RequestBody MoldUpdateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setMoldId(id);
        Mold updated = (Mold) bindingResultWithValidate(bindingResult, request, moldService::updateMold);
        return ResponseEntity.ok(MoldResponse.of(updated));
    }

    @Operation(summary = "Xóa mềm khuôn")
    @PreAuthorize("hasAuthority('mold.delete')")
    @DeleteMapping(value = "${endpoint.mold.delete}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        moldService.deleteMold(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Tổng quan khuôn: toàn bộ field + danh sách sản phẩm")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.overview}")
    public ResponseEntity<MoldOverviewResponse> overview(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldService.getOverview(id));
    }

    @Operation(summary = "Nhật ký hoạt động của khuôn (CREATE/UPDATE/DELETE, sắp xếp cũ → mới)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.activities}")
    public ResponseEntity<MoldActivityListResponse> activities(@PathVariable("id") Long id) {
        return ResponseEntity.ok(moldService.listActivities(id));
    }

    @Operation(summary = "Xuất Excel danh sách khuôn (theo filter hiện tại)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.export}")
    public ResponseEntity<byte[]> export(MoldListRequest request) throws Exception {
        MoldListDxo dxo = request.toDxo();
        byte[] body = moldService.exportMolds(dxo);
        ContentDisposition cd = ContentDisposition.attachment()
                .filename("danh-sach-khuon.xlsx", java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }

    @Operation(summary = "Thống kê tổng hợp khuôn (đếm theo stage/status) — Dashboard")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.summary}")
    public ResponseEntity<MoldSummaryResponse> summary() {
        return ResponseEntity.ok(moldService.getSummary());
    }

    @Operation(summary = "KPI Khuôn mới — đúng kế hoạch/bị chậm + top thử NG (Dashboard)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.new_mold_kpi}")
    public ResponseEntity<NewMoldKpiResponse> newMoldKpi() {
        return ResponseEntity.ok(moldService.getNewMoldKpi());
    }

    @Operation(summary = "KPI NG khuôn MP (hiện trạng) + top 10 danh mục lỗi/khuôn (toàn bộ lịch sử phiếu) — Dashboard NG")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.ng_kpi}")
    public ResponseEntity<NgKpiResponse> ngKpi() {
        return ResponseEntity.ok(repairService.getNgKpi());
    }

    @Operation(summary = "Ghi nhận shot khuôn (cộng dồn total_shots/shots_after_maint, cho phép âm để điều chỉnh)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.shots}")
    public ResponseEntity<ShotRecordResponse> recordShot(@PathVariable("id") Long id,
            @Valid @RequestBody RecordShotRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setMoldId(id);
        ShotRecordResponse response = (ShotRecordResponse) bindingResultWithValidate(bindingResult, request, moldService::recordShot);
        return ResponseEntity.ok(response);
    }
}
