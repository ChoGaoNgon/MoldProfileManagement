package vn.htmp.moldprofile.api.controller.masterdata;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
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
import vn.htmp.moldprofile.business.service.masterdata.MasterDataService;
import vn.htmp.moldprofile.dto.masterdata.dxo.CreateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.dxo.UpdateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.request.CreateMasterDataRequest;
import vn.htmp.moldprofile.dto.masterdata.request.UpdateMasterDataRequest;
import vn.htmp.moldprofile.dto.masterdata.response.MasterDataItem;
import vn.htmp.moldprofile.dto.masterdata.response.MasterDataListResponse;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "MasterDataController", description = "Quản lý danh mục master data (gated master.manage)")
@RestController
@AllArgsConstructor
public class MasterDataController extends AbstractBaseController {

    private final MasterDataService masterDataService;

    @Operation(summary = "Danh sách giá trị của 1 danh mục (active, sort_order ASC)")
    @PreAuthorize("hasAuthority('master.manage')")
    @GetMapping(value = "${endpoint.master_data.list}")
    public ResponseEntity<MasterDataListResponse> list(@PathVariable("categoryCode") String categoryCode) {
        return ResponseEntity.ok(MasterDataListResponse.of(masterDataService.list(categoryCode)));
    }

    @Operation(summary = "Tạo mới giá trị trong danh mục (409 nếu trùng value)")
    @PreAuthorize("hasAuthority('master.manage')")
    @PostMapping(value = "${endpoint.master_data.create}")
    public ResponseEntity<MasterDataItem> create(
            @PathVariable("categoryCode") String categoryCode,
            @Valid @RequestBody CreateMasterDataRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        MasterDataItem created = (MasterDataItem) bindingResultWithValidate(
                bindingResult, request,
                (CreateMasterDataDxo dxo) -> masterDataService.create(categoryCode, dxo));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Cập nhật patch giá trị master data (204 no-content)")
    @PreAuthorize("hasAuthority('master.manage')")
    @PutMapping(value = "${endpoint.master_data.update}")
    public ResponseEntity<Void> update(
            @PathVariable("categoryCode") String categoryCode,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateMasterDataRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        bindingResultWithValidate(bindingResult, request, (UpdateMasterDataDxo dxo) -> {
            masterDataService.update(categoryCode, id, dxo);
            return null;
        });
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Xóa mềm giá trị master data (204 no-content)")
    @PreAuthorize("hasAuthority('master.manage')")
    @DeleteMapping(value = "${endpoint.master_data.delete}")
    public ResponseEntity<Void> delete(
            @PathVariable("categoryCode") String categoryCode,
            @PathVariable("id") Long id) {
        masterDataService.delete(categoryCode, id);
        return ResponseEntity.noContent().build();
    }
}
