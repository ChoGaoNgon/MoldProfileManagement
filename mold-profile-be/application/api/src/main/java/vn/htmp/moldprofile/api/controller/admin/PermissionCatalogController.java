package vn.htmp.moldprofile.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.PermissionCatalogService;
import vn.htmp.moldprofile.dto.admin.permission.response.PermissionCatalogResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "PermissionCatalogController", description = "Catalog quyền group theo category (§3.7)")
@RestController
@AllArgsConstructor
public class PermissionCatalogController extends AbstractBaseController {

    private final PermissionCatalogService service;

    @Operation(summary = "Danh sách quyền active group theo category")
    @PreAuthorize("hasAuthority('permission.manage')")
    @GetMapping(value = "${endpoint.admin.permission.catalog}")
    public ResponseEntity<PermissionCatalogResponse> catalog() {
        // dto không phụ thuộc business-interface -> map CategoryGroup sang DTO thô ở đây.
        var data = service.catalog().stream().map(PermissionCatalogController::toCategoryData).toList();
        return ResponseEntity.ok(PermissionCatalogResponse.of(data));
    }

    private static PermissionCatalogResponse.CategoryData toCategoryData(PermissionCatalogService.CategoryGroup group) {
        PermissionCatalogResponse.CategoryData data = new PermissionCatalogResponse.CategoryData();
        data.setCategory(group.category);
        data.setPermissions(group.permissions.stream().map(PermissionCatalogController::toPermissionData).toList());
        return data;
    }

    private static PermissionCatalogResponse.PermissionData toPermissionData(PermissionCatalogService.Item item) {
        PermissionCatalogResponse.PermissionData data = new PermissionCatalogResponse.PermissionData();
        data.setCode(item.code);
        data.setName(item.name);
        return data;
    }
}
