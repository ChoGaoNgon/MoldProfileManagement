package jp.co.htkk.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jp.co.htkk.api.controller.AbstractBaseController;
import jp.co.htkk.business.service.admin.UserPermissionService;
import jp.co.htkk.business.service.admin.UserPermissionService.UserPermissionView;
import jp.co.htkk.dto.admin.user_permission.request.UserPermissionAddRequest;
import jp.co.htkk.dto.admin.user_permission.response.UserPermissionEntryResponse;
import jp.co.htkk.dto.admin.user_permission.response.UserPermissionViewResponse;
import jp.co.htkk.entity.generator.UserPermission;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "UserPermissionController", description = "Admin RBAC: user direct GRANT/DENY override CRUD")
@RestController
@AllArgsConstructor
public class UserPermissionController extends AbstractBaseController {

    private final UserPermissionService service;

    @Operation(summary = "View user's permission breakdown (roles, inherited, direct grants/denies, effective)")
    @GetMapping(value = "${endpoint.admin.user_permission.view}")
    public ResponseEntity<UserPermissionViewResponse> view(@PathVariable("userId") Long userId) {
        UserPermissionView v = service.viewUserPermissions(userId);
        List<UserPermissionEntryResponse.UserPermissionEntryData> grants = v.directGrants.stream()
                .map(UserPermissionEntryResponse.UserPermissionEntryData::of)
                .collect(Collectors.toList());
        List<UserPermissionEntryResponse.UserPermissionEntryData> denies = v.directDenies.stream()
                .map(UserPermissionEntryResponse.UserPermissionEntryData::of)
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.OK).body(
                UserPermissionViewResponse.of(
                        v.userId, v.username, v.roles, v.inheritedPermissions,
                        grants, denies, v.effectivePermissions));
    }

    @Operation(summary = "Add a direct GRANT or DENY for a user")
    @PostMapping(value = "${endpoint.admin.user_permission.add}")
    public ResponseEntity<UserPermissionEntryResponse> add(
            @PathVariable("userId") Long userId,
            @Valid @RequestBody UserPermissionAddRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setUserId(userId);
        UserPermission created =
                (UserPermission) bindingResultWithValidate(bindingResult, request, service::addUserPermission);
        return ResponseEntity.status(HttpStatus.OK).body(
                UserPermissionEntryResponse.of(created, request.getPermissionCode()));
    }

    @Operation(summary = "Soft-delete a direct user permission row")
    @DeleteMapping(value = "${endpoint.admin.user_permission.delete}")
    public ResponseEntity<Void> delete(
            @PathVariable("userId") Long userId,
            @PathVariable("userPermissionId") Long userPermissionId) {
        service.deleteUserPermission(userId, userPermissionId);
        return ResponseEntity.noContent().build();
    }
}
