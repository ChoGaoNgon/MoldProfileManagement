package vn.htmp.moldprofile.dto.maintenance.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.MaintenanceRecord;

import java.util.Date;
import java.util.List;

/**
 * Bản ghi bảo dưỡng (start/complete/get 1 khuôn) kèm danh sách kết quả check sheet.
 * Shape JSON: {@code { "data": {...} | null } } — {@code data=null} khi khuôn chưa từng bảo dưỡng
 * (xem {@code GET /molds/{id}/maintenance}).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MaintenanceRecordResponse extends RESPONSE {

    @JsonProperty("data")
    private RecordData data;

    public static MaintenanceRecordResponse of(RecordData data) {
        MaintenanceRecordResponse r = new MaintenanceRecordResponse();
        r.setData(data);
        return r;
    }

    @Data
    public static class RecordData {
        private Long id;
        private Long moldId;
        private String status;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date startedAt;
        private String startedBy;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date completedAt;
        private String note;
        private String overallResult;
        private List<CheckResultData> checkResults;

        public static RecordData of(MaintenanceRecord r, List<CheckResultData> checkResults) {
            RecordData d = new RecordData();
            d.setId(r.getId());
            d.setMoldId(r.getMoldId());
            d.setStatus(r.getStatus());
            d.setStartedAt(r.getStartedAt());
            d.setStartedBy(r.getStartedBy());
            d.setCompletedAt(r.getCompletedAt());
            d.setNote(r.getNote());
            d.setOverallResult(r.getOverallResult());
            d.setCheckResults(checkResults);
            return d;
        }
    }

    @Data
    @AllArgsConstructor
    public static class CheckResultData {
        private Long id;
        private String category;
        private String content;
        private String result;
    }
}
