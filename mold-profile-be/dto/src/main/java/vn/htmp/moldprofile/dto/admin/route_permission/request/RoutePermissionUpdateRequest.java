package vn.htmp.moldprofile.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.htmp.moldprofile.dto.admin.route_permission.dxo.RoutePermissionUpdateDxo;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.framework.validation.ValidationPatterns;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class RoutePermissionUpdateRequest extends REQUEST {

    /** Set by controller from @PathVariable, not from JSON body. */
    private Long routeId;

    @Schema(example = "GET")
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.HTTP_METHOD)
    private String httpMethod;

    @Schema(example = "/admin/users/**")
    @RequiredNotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.ABSOLUTE_PATH)
    private String pathPattern;

    @Schema(example = "USER_READ")
    @RequiredNotBlank
    private String permissionCode;

    @Override
    public RoutePermissionUpdateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionUpdateDxo dxo = new RoutePermissionUpdateDxo();
        dxo.setRouteId(this.routeId);
        dxo.setHttpMethod(this.httpMethod);
        dxo.setPathPattern(this.pathPattern);
        dxo.setPermissionCode(this.permissionCode);
        return dxo;
    }
}
