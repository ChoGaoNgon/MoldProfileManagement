package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/**
 * Dữ liệu thô của 1 khuôn đang sản xuất (stage=production) để tính "đến hạn bảo dưỡng" ở tầng Java
 * (xem {@code MaintenanceServiceImpl.getDue}) — tránh date-diff SQL cross-dialect (H2 test vs Postgres prod).
 */
@Data
public class DueMoldRow {
    private Long moldId;
    private String code;
    private String name;
    private Long totalShots;
    private Long shotsAfterMaint;
    private Long maintShotThreshold;
    private Integer maxMaintDays;
    private Date lastMaintDate;
    private Date createdAt;
    /** {@code "in_progress"} nếu khuôn đang có bản ghi bảo dưỡng chưa hoàn tất, ngược lại {@code null}. */
    private String maintStatus;
}
