package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection {total, delayed} cho query đếm khuôn mới (stage develop/handover) — Dashboard KPI. */
@Data
public class MoldNewCount {
    private Long total;
    private Long delayed;
}
