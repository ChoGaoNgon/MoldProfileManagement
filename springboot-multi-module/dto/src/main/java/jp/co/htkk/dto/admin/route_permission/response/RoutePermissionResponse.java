package jp.co.htkk.dto.admin.route_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jp.co.htkk.dto.common.RESPONSE;
import jp.co.htkk.entity.projection.RoutePermissionWithCode;
import lombok.Data;

import java.util.Date;

@Data
public class RoutePermissionResponse extends RESPONSE {

    @JsonProperty("data")
    private RoutePermissionData data;

    public static RoutePermissionResponse of(RoutePermissionWithCode row) {
        RoutePermissionResponse r = new RoutePermissionResponse();
        r.setData(RoutePermissionData.of(row));
        return r;
    }

    @Schema(name = "RoutePermissionResponse.Data")
    @Data
    public static class RoutePermissionData {
        private Long routeId;
        private String httpMethod;
        private String pathPattern;
        private String permissionCode;
        private Date createdAt;
        private Date updatedAt;

        public static RoutePermissionData of(RoutePermissionWithCode row) {
            RoutePermissionData d = new RoutePermissionData();
            d.setRouteId(row.getRouteId());
            d.setHttpMethod(row.getHttpMethod());
            d.setPathPattern(row.getPathPattern());
            d.setPermissionCode(row.getPermissionCode());
            d.setCreatedAt(row.getCreatedAt());
            d.setUpdatedAt(row.getUpdatedAt());
            return d;
        }
    }
}
