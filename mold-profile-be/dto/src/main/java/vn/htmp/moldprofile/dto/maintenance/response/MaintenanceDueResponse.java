package vn.htmp.moldprofile.dto.maintenance.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.Date;
import java.util.List;

/**
 * Danh sách khuôn "đến hạn bảo dưỡng" (quá số shot hoặc quá số ngày kể từ lần bảo dưỡng gần nhất) —
 * xem {@code MaintenanceServiceImpl.getDue} cho công thức tính (Java, KHÔNG date-diff SQL).
 * Shape JSON: {@code { "data": [ {...}, ... ], "count": N }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MaintenanceDueResponse extends RESPONSE {

    @JsonProperty("data")
    private List<DueMoldData> data;

    private long count;

    public static MaintenanceDueResponse of(List<DueMoldData> data) {
        MaintenanceDueResponse r = new MaintenanceDueResponse();
        r.setData(data);
        r.setCount(data.size());
        return r;
    }

    @Data
    @AllArgsConstructor
    public static class DueMoldData {
        private Long moldId;
        private String code;
        private String name;
        private Long totalShots;
        private Long shotsAfterMaint;
        private Long maintShotThreshold;
        private Integer maxMaintDays;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date lastMaintDate;
        /** Số ngày quá hạn (dương = đã quá hạn theo ngày; có thể âm nếu chỉ đến hạn do quá shot). */
        private long overdueDays;
        private boolean dueByShot;
        private boolean dueByDays;
        /** Đang có bản ghi bảo dưỡng {@code in_progress} cho khuôn này. */
        private boolean inProgress;
    }
}
