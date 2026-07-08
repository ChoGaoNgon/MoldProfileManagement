package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.NgTrialRow;

import java.util.List;

/** Response GET /molds/new-mold-kpi — KPI khuôn mới (đúng kế hoạch/bị chậm) + top thử NG (Dashboard). */
@Data
@EqualsAndHashCode(callSuper = false)
public class NewMoldKpiResponse extends RESPONSE {

    @JsonProperty("data")
    private KpiData data;

    public static NewMoldKpiResponse of(long total, long onTime, long delayed, List<NgTrialRow> top) {
        NewMoldKpiResponse r = new NewMoldKpiResponse();
        KpiData d = new KpiData();
        d.setTotal(total);
        d.setOnTime(onTime);
        d.setDelayed(delayed);
        d.setTopNgTrials(top);
        r.setData(d);
        return r;
    }

    @Data
    public static class KpiData {
        private long total;
        private long onTime;
        private long delayed;
        private List<NgTrialRow> topNgTrials;
    }
}
