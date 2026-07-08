package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/** Projection {@code mold_trial_conditions} cho batch list "hiện trạng" theo tập trialId (order seq). */
@Data
public class TrialConditionRow {
    private Long id;
    private Long trialId;
    private Integer seq;
    private String category;
    private String description;
    private String errorCode;
    private String cause;
    private Integer resolved;
    private Date resolvedAt;
}
