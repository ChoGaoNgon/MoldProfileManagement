package vn.htmp.moldprofile.dto.maintenance.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

/**
 * Tài liệu tham khảo bảo dưỡng (seed read-only, xem migration {@code 20260711100000}), nhóm theo
 * {@code maintenance_references.type}. Shape JSON: {@code { "data": { "guides":[...], "notes":[...], "checkItems":[...] } } }.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MaintenanceReferencesResponse extends RESPONSE {

    @JsonProperty("data")
    private ReferencesData data;

    public static MaintenanceReferencesResponse of(ReferencesData data) {
        MaintenanceReferencesResponse r = new MaintenanceReferencesResponse();
        r.setData(data);
        return r;
    }

    @Data
    @AllArgsConstructor
    public static class ReferencesData {
        private List<ReferenceItem> guides;
        private List<ReferenceItem> notes;
        private List<ReferenceItem> checkItems;
    }

    @Data
    @AllArgsConstructor
    public static class ReferenceItem {
        private Long id;
        private String category;
        private String title;
        private String content;
        private Integer sortOrder;
    }
}
