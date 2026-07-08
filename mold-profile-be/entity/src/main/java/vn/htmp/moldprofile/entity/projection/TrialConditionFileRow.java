package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection join {@code mold_trial_condition_files} + {@code files} cho batch list theo tập conditionId. */
@Data
public class TrialConditionFileRow {
    private Long conditionId;
    private Long fileId;
    private String originalName;
    private String contentType;
    private String ext;
}
