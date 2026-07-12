package vn.htmp.moldprofile.dto.repair.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.NgDefectRow;
import vn.htmp.moldprofile.entity.projection.NgMoldRow;

import java.util.List;

/**
 * Response GET /molds/ng-kpi — KPI NG khuôn MP (Dashboard NG #60, Task 1). {@code total}/{@code ngMolds}/
 * {@code ngRate}/{@code canRun}/{@code cannotRun} là KPI HIỆN TRẠNG (phiếu {@code status<>'done'});
 * {@code topDefects}/{@code topMolds} tính trên TOÀN BỘ lịch sử phiếu (kể cả {@code done}) — 2 phạm vi
 * KHÁC NHAU (xem {@code RepairService.getNgKpi()}).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class NgKpiResponse extends RESPONSE {

    @JsonProperty("data")
    private KpiData data;

    public static NgKpiResponse of(long total, long ngMolds, double ngRate, long canRun, long cannotRun,
            List<NgDefectRow> topDefects, List<NgMoldRow> topMolds) {
        NgKpiResponse r = new NgKpiResponse();
        KpiData d = new KpiData();
        d.setTotal(total);
        d.setNgMolds(ngMolds);
        d.setNgRate(ngRate);
        d.setCanRun(canRun);
        d.setCannotRun(cannotRun);
        d.setTopDefects(topDefects);
        d.setTopMolds(topMolds);
        r.setData(d);
        return r;
    }

    @Data
    public static class KpiData {
        private long total;
        private long ngMolds;
        private double ngRate;
        private long canRun;
        private long cannotRun;
        private List<NgDefectRow> topDefects;
        private List<NgMoldRow> topMolds;
    }
}
