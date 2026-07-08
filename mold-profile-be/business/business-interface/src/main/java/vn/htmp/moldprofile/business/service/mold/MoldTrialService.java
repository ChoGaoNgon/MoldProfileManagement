package vn.htmp.moldprofile.business.service.mold;

import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;

public interface MoldTrialService {

    /**
     * Ghi nhận 1 bước thử khuôn: tính seq (max+1) + trial_no (chỉ khi type=trial, count+1),
     * publish {@code MoldActivityEvent.forTrial}. Ném 404 nếu khuôn không tồn tại,
     * 400 nếu type không hợp lệ hoặc thiếu result khi type=trial.
     */
    MoldTrialListResponse.TrialData record(RecordTrialDxo dxo);

    /** Danh sách ghi nhận thử khuôn của khuôn, order seq ASC (cũ → mới). Ném 404 nếu khuôn không tồn tại. */
    MoldTrialListResponse list(Long moldId);

    /** Metadata file đính kèm thử khuôn; 404 nếu không tồn tại hoặc không thuộc {@code mold_trial_files} active. */
    FileEntity trialFile(Long fileId);

    /** Resource file vật lý để serve inline (đã verify qua {@link #trialFile(Long)}). */
    org.springframework.core.io.Resource download(Long fileId);

    /** Metadata ảnh "hiện trạng"; 404 nếu không tồn tại hoặc không thuộc {@code mold_trial_condition_files} active. */
    FileEntity conditionFile(Long fileId);

    /** Resource file vật lý để serve inline (đã verify qua {@link #conditionFile(Long)}). */
    org.springframework.core.io.Resource downloadCondition(Long fileId);
}
