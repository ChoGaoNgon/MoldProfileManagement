package vn.htmp.moldprofile.business.service.mold;

import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;

public interface MoldTrialService {

    /**
     * Ghi nhận 1 bước thử khuôn: tính seq (max+1) + trial_no (chỉ khi type=trial, count+1),
     * publish {@code MoldActivityEvent.forTrial}. Ném 404 nếu khuôn không tồn tại,
     * 400 nếu type không hợp lệ hoặc thiếu result khi type=trial.
     */
    MoldTrialListResponse.TrialData record(RecordTrialDxo dxo);

    /** Danh sách ghi nhận thử khuôn của khuôn, order seq ASC (cũ → mới). Ném 404 nếu khuôn không tồn tại. */
    MoldTrialListResponse list(Long moldId);
}
