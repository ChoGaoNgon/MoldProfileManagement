package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection join {@code mold_trial_files} + {@code files} cho batch list files theo tập trialId. */
@Data
public class MoldTrialFileRow {
    private Long trialId;
    private Long fileId;
    private String originalName;
    private String contentType;
    private String ext;
}
