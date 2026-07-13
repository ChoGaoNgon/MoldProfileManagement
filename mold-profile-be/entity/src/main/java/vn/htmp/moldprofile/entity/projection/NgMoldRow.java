package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Top khuôn hay lỗi nhất (repairs×molds) — TOÀN BỘ lịch sử phiếu (kể cả done) — Dashboard NG KPI. */
@Data
public class NgMoldRow {
    private Long moldId;
    private String code;
    private String name;
    private Long count;
}
