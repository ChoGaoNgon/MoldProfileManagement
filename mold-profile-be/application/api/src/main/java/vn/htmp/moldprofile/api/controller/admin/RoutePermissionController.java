package vn.htmp.moldprofile.api.controller.admin;

import com.github.pagehelper.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.RoutePermissionService;
import vn.htmp.moldprofile.dto.admin.route_permission.request.RoutePermissionCreateRequest;
import vn.htmp.moldprofile.dto.admin.route_permission.request.RoutePermissionListRequest;
import vn.htmp.moldprofile.dto.admin.route_permission.request.RoutePermissionUpdateRequest;
import vn.htmp.moldprofile.dto.admin.route_permission.response.RoutePermissionListResponse;
import vn.htmp.moldprofile.dto.admin.route_permission.response.RoutePermissionResponse;
import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "RoutePermissionController", description = "Admin RBAC: route → permission CRUD")
@RestController
@AllArgsConstructor
public class RoutePermissionController extends AbstractBaseController {

    private final RoutePermissionService service;

    @Operation(summary = "List route permissions")
    @GetMapping(value = "${endpoint.admin.route_permission.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<RoutePermissionListResponse> list(
            @Valid RoutePermissionListRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<RoutePermissionWithCode> page =
                (Page<RoutePermissionWithCode>) bindingResultWithValidate(bindingResult, request, service::listRoutePermissions);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionListResponse.of(page));
    }

    @Operation(summary = "Get a route permission by id")
    @GetMapping(value = "${endpoint.admin.route_permission.getById}")
    public ResponseEntity<RoutePermissionResponse> getById(@PathVariable("routeId") Long routeId) {
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(service.getRoutePermission(routeId)));
    }

    @Operation(summary = "Create a route permission")
    @PostMapping(value = "${endpoint.admin.route_permission.create}")
    public ResponseEntity<RoutePermissionResponse> create(
            @Valid @RequestBody RoutePermissionCreateRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        RoutePermissionWithCode created =
                (RoutePermissionWithCode) bindingResultWithValidate(bindingResult, request, service::createRoutePermission);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(created));
    }

    @Operation(summary = "Update a route permission")
    @PutMapping(value = "${endpoint.admin.route_permission.update}")
    public ResponseEntity<RoutePermissionResponse> update(
            @PathVariable("routeId") Long routeId,
            @Valid @RequestBody RoutePermissionUpdateRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        request.setRouteId(routeId);
        RoutePermissionWithCode updated =
                (RoutePermissionWithCode) bindingResultWithValidate(bindingResult, request, service::updateRoutePermission);
        return ResponseEntity.status(HttpStatus.OK).body(RoutePermissionResponse.of(updated));
    }

    @Operation(summary = "Soft-delete a route permission")
    @DeleteMapping(value = "${endpoint.admin.route_permission.delete}")
    public ResponseEntity<Void> delete(@PathVariable("routeId") Long routeId) {
        service.deleteRoutePermission(routeId);
        return ResponseEntity.noContent().build();
    }
}
