package vn.htmp.moldprofile.api.controller.mold;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldProductService;
import vn.htmp.moldprofile.dto.mold.product.request.AddProductRequest;
import vn.htmp.moldprofile.dto.mold.product.response.ProductListResponse;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "MoldProductController", description = "Quản lý sản phẩm liên kết với khuôn")
@RestController
@AllArgsConstructor
public class MoldProductController extends AbstractBaseController {

    private final MoldProductService moldProductService;

    @Operation(summary = "Danh sách mã sản phẩm của khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.products.list}")
    public ResponseEntity<ProductListResponse> list(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ProductListResponse.of(moldProductService.listCodes(id)));
    }

    @Operation(summary = "Thêm mã sản phẩm vào khuôn")
    @PreAuthorize("hasAuthority('mold.edit')")
    @PostMapping(value = "${endpoint.mold.products.add}")
    public ResponseEntity<Void> add(@PathVariable("id") Long id,
            @Valid @RequestBody AddProductRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setMoldId(id);
        bindingResultWithValidate(bindingResult, request, moldProductService::addCode);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(summary = "Xóa mã sản phẩm khỏi khuôn (soft delete)")
    @PreAuthorize("hasAuthority('mold.edit')")
    @DeleteMapping(value = "${endpoint.mold.products.delete}")
    public ResponseEntity<Void> remove(@PathVariable("id") Long id, @PathVariable("code") String code) {
        moldProductService.removeCode(id, code);
        return ResponseEntity.noContent().build();
    }
}
