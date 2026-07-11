package vn.htmp.moldprofile.dto.repair.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

/** Response envelope {data:[...]} cho danh mục lỗi (master_data category defectType) — GET /defect-types. */
@Data
@EqualsAndHashCode(callSuper = false)
public class DefectTypeResponse extends RESPONSE {

    @JsonProperty("data")
    private List<Item> data;

    public static DefectTypeResponse of(List<Item> items) {
        DefectTypeResponse r = new DefectTypeResponse();
        r.setData(items);
        return r;
    }

    @Data
    public static class Item {
        private Long id;
        private String label;
    }
}
