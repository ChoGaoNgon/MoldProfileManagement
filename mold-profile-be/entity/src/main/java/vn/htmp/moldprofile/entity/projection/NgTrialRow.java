package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection join {@code mold_trials}×{@code molds} — top khuôn mới có nhiều lượt thử NG nhất (Dashboard KPI). */
@Data
public class NgTrialRow {
    private Long moldId;
    private String code;
    private String name;
    private Long ngCount;
}
