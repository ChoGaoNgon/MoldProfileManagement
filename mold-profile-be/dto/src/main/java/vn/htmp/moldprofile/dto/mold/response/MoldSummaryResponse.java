package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.Map;

/** Response GET /molds/summary — số đếm khuôn theo stage/status (Dashboard). */
@Data
@EqualsAndHashCode(callSuper = false)
public class MoldSummaryResponse extends RESPONSE {

    @JsonProperty("data")
    private SummaryData data;

    public static MoldSummaryResponse of(long total, Map<String, Long> byStage, Map<String, Long> byStatus) {
        MoldSummaryResponse r = new MoldSummaryResponse();
        SummaryData d = new SummaryData();
        d.setTotal(total);
        d.setByStage(byStage);
        d.setByStatus(byStatus);
        r.setData(d);
        return r;
    }

    @Data
    public static class SummaryData {
        private long total;
        private Map<String, Long> byStage;
        private Map<String, Long> byStatus;
    }
}
