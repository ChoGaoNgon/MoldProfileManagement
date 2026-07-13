package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Top danh mục lỗi (repairs×master_data) — TOÀN BỘ lịch sử phiếu (kể cả done) — Dashboard NG KPI. */
@Data
public class NgDefectRow {
    private String label;
    private Long count;
}
