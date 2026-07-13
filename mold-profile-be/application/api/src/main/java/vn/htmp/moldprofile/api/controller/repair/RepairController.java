package vn.htmp.moldprofile.api.controller.repair;

import com.github.pagehelper.Page;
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
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.repair.RepairService;
import vn.htmp.moldprofile.dto.repair.dxo.CompleteRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.StartRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.UpdateRepairDxo;
import vn.htmp.moldprofile.dto.repair.request.CompleteRepairRequest;
import vn.htmp.moldprofile.dto.repair.request.CreateRepairRequest;
import vn.htmp.moldprofile.dto.repair.request.RepairListRequest;
import vn.htmp.moldprofile.dto.repair.request.StartRepairRequest;
import vn.htmp.moldprofile.dto.repair.request.UpdateRepairRequest;
import vn.htmp.moldprofile.dto.repair.response.DefectTypeResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairDetailResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairListResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairMutationResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.RepairRow;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;

/**
 * Sửa chữa khuôn (#58) — tạo phiếu sửa chữa (ghi nhận lỗi NG) + danh mục lỗi + đọc danh sách/chi
 * tiết/ảnh + sửa/bắt đầu/hoàn tất phiếu (hoàn tất đồng bộ {@code molds.status} về {@code active}).
 */
@Tag(name = "RepairController", description = "Sửa chữa khuôn (repairs) — tạo/sửa/bắt đầu/hoàn tất phiếu + danh mục lỗi + đọc danh sách/chi tiết")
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

    @Operation(summary = "Danh sách phiếu sửa chữa (paginate + filter status/keyword theo mã/tên khuôn)")
    @PreAuthorize("hasAuthority('incident.view')")
    @GetMapping(value = "${endpoint.repair.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<RepairListResponse> list(@Valid RepairListRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<RepairRow> page = (Page<RepairRow>) bindingResultWithValidate(bindingResult, request, repairService::list);
        return ResponseEntity.ok(RepairListResponse.of(page));
    }

    @Operation(summary = "Chi tiết phiếu sửa chữa kèm file đính kèm")
    @PreAuthorize("hasAuthority('incident.view')")
    @GetMapping(value = "${endpoint.repair.detail}")
    public ResponseEntity<RepairDetailResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(repairService.detail(id));
    }

    @Operation(summary = "Xem/tải ảnh lỗi đính kèm phiếu sửa chữa (inline)")
    @PreAuthorize("hasAuthority('incident.view')")
    @GetMapping(value = "${endpoint.repair.file}")
    public ResponseEntity<Resource> file(@PathVariable("id") Long id, @PathVariable("fileId") Long fileId) {
        FileEntity meta = repairService.repairFile(id, fileId);
        Resource res = repairService.download(id, fileId);
        ContentDisposition cd = ContentDisposition.inline()
                .filename(meta.getOriginalName(), StandardCharsets.UTF_8).build();
        MediaType ct = resolveContentType(meta.getContentType());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).contentType(ct).body(res);
    }

    @Operation(summary = "Sửa phiếu sửa chữa (issue/cause/solution/plan/defectCategoryId/canRun) — KHÔNG đổi file đính kèm")
    @PreAuthorize("hasAuthority('incident.create')")
    @PutMapping(value = "${endpoint.repair.update}")
    public ResponseEntity<RepairMutationResponse> update(@PathVariable("id") Long id,
            @Valid @RequestBody UpdateRepairRequest request, BindingResult bindingResult) throws Exception {
        request.setRepairId(id);
        RepairMutationResponse response = (RepairMutationResponse)
                bindingResultWithValidate(bindingResult, request, (UpdateRepairDxo dxo) -> repairService.update(dxo));
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Bắt đầu sửa chữa khuôn — chuyển phiếu sang in_progress (409 nếu phiếu không ở trạng thái Mở)")
    @PreAuthorize("hasAuthority('incident.fix')")
    @PostMapping(value = "${endpoint.repair.start}")
    public ResponseEntity<RepairMutationResponse> start(@PathVariable("id") Long id,
            @Valid @RequestBody StartRepairRequest request, BindingResult bindingResult) throws Exception {
        request.setRepairId(id);
        RepairMutationResponse response = (RepairMutationResponse)
                bindingResultWithValidate(bindingResult, request, (StartRepairDxo dxo) -> repairService.start(dxo));
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Hoàn tất sửa chữa khuôn — chuyển phiếu sang done + đồng bộ molds.status về active (cho phép hoàn tất thẳng từ Mở)")
    @PreAuthorize("hasAuthority('incident.fix')")
    @PostMapping(value = "${endpoint.repair.complete}")
    public ResponseEntity<RepairMutationResponse> complete(@PathVariable("id") Long id,
            @Valid @RequestBody CompleteRepairRequest request, BindingResult bindingResult) throws Exception {
        request.setRepairId(id);
        RepairMutationResponse response = (RepairMutationResponse)
                bindingResultWithValidate(bindingResult, request, (CompleteRepairDxo dxo) -> repairService.complete(dxo));
        return ResponseEntity.ok(response);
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
