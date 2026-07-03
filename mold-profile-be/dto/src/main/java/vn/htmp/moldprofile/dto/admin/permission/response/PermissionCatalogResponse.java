package vn.htmp.moldprofile.dto.admin.permission.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * dto KHÔNG phụ thuộc business-interface (xem dto/pom.xml) nên factory {@code of(...)}
 * nhận thẳng {@code List<CategoryData>} thay vì {@code PermissionCatalogService.CategoryGroup}
 * — mapping từ CategoryGroup sang CategoryData do controller đảm nhiệm (cùng pattern
 * {@code UserPermissionViewResponse.of(...)} nhận field rời thay vì domain object).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class PermissionCatalogResponse extends RESPONSE {

    @JsonProperty("data")
    private List<CategoryData> data;

    public static PermissionCatalogResponse of(List<CategoryData> data) {
        PermissionCatalogResponse res = new PermissionCatalogResponse();
        res.setData(data);
        return res;
    }

    @Schema(name = "PermissionCatalogResponse.CategoryData")
    @Data
    public static class CategoryData {
        private String category;
        private List<PermissionData> permissions;
    }

    @Schema(name = "PermissionCatalogResponse.PermissionData")
    @Data
    public static class PermissionData {
        private String code;
        private String name;
    }
}
