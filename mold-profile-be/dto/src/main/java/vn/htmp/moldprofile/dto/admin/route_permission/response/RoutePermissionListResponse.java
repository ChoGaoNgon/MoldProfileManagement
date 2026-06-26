package vn.htmp.moldprofile.dto.admin.route_permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.common.PageMeta;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.RoutePermissionWithCode;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
public class RoutePermissionListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<RoutePermissionResponse.RoutePermissionData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static RoutePermissionListResponse of(Page<RoutePermissionWithCode> page) {
        RoutePermissionListResponse r = new RoutePermissionListResponse();
        r.setData(page.getResult().stream()
                .map(RoutePermissionResponse.RoutePermissionData::of)
                .collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }
}
