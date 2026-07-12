package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/**
 * Projection {canRun, count} — đếm phiếu sửa chữa CHƯA hoàn thành ({@code status<>'done'}) GROUP BY
 * {@code can_run}, chỉ khuôn MP còn sống — KPI hiện trạng Dashboard NG.
 */
@Data
public class RepairCanRunCount {
    private Short canRun;
    private Long count;
}
