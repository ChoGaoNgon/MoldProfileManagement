package vn.htmp.moldprofile.api.controller.mold;

import com.github.pagehelper.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.dto.mold.request.MoldListRequest;
import vn.htmp.moldprofile.dto.mold.response.MoldListResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldResponse;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "MoldController", description = "Quản lý khuôn (xem danh sách + chi tiết)")
@RestController
@AllArgsConstructor
public class MoldController extends AbstractBaseController {

    private final MoldService moldService;

    @Operation(summary = "Danh sách khuôn (paginate + filter)")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<MoldListResponse> list(@Valid MoldListRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<Mold> page = (Page<Mold>) bindingResultWithValidate(bindingResult, request, moldService::listMolds);
        return ResponseEntity.ok(MoldListResponse.of(page));
    }

    @Operation(summary = "Chi tiết khuôn")
    @PreAuthorize("hasAuthority('mold.view')")
    @GetMapping(value = "${endpoint.mold.detail}")
    public ResponseEntity<MoldResponse> detail(@PathVariable("id") Long id) {
        return ResponseEntity.ok(MoldResponse.of(moldService.getMold(id)));
    }
}
