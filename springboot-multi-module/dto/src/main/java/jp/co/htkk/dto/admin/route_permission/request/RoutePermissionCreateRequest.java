package jp.co.htkk.dto.admin.route_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jp.co.htkk.dto.admin.route_permission.dxo.RoutePermissionCreateDxo;
import jp.co.htkk.dto.common.REQUEST;
import jp.co.htkk.framework.validation.ValidationPatterns;
import jp.co.htkk.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class RoutePermissionCreateRequest extends REQUEST {

    @Schema(description = "HTTP method or wildcard", example = "GET")
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.HTTP_METHOD)
    private String httpMethod;

    @Schema(description = "Ant path pattern", example = "/admin/users/**")
    @RequiredNotBlank
    @Size(max = 255)
    @Pattern(regexp = ValidationPatterns.ABSOLUTE_PATH)
    private String pathPattern;

    @Schema(description = "Permission code", example = "USER_READ")
    @RequiredNotBlank
    private String permissionCode;

    @Override
    public RoutePermissionCreateDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RoutePermissionCreateDxo dxo = new RoutePermissionCreateDxo();
        dxo.setHttpMethod(this.httpMethod);
        dxo.setPathPattern(this.pathPattern);
        dxo.setPermissionCode(this.permissionCode);
        return dxo;
    }
}
