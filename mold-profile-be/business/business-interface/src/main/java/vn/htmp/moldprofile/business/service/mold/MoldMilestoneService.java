package vn.htmp.moldprofile.business.service.mold;

import vn.htmp.moldprofile.dto.mold.milestone.dxo.SaveMilestonesDxo;
import vn.htmp.moldprofile.dto.mold.milestone.response.MilestoneListResponse;

public interface MoldMilestoneService {

    /** Danh sách mốc kế hoạch của khuôn (order seq ASC), cờ late suy runtime. Ném 404 nếu khuôn không tồn tại. */
    MilestoneListResponse list(Long moldId);

    /**
     * Bulk upsert danh sách mốc theo {@code code}: update giữ nguyên actual_date/trial_id,
     * insert code mới, soft-delete code vắng mặt trong payload. Trả danh sách mới nhất (list()).
     */
    Object save(SaveMilestonesDxo dxo);
}
