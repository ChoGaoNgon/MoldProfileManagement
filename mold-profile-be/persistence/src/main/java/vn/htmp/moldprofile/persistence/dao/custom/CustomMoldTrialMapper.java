package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.MoldTrial;

import java.util.List;

public interface CustomMoldTrialMapper {

    /** Danh sách ghi nhận thử khuôn của 1 khuôn, order seq ASC (cũ → mới). */
    List<MoldTrial> findByMold(@Param("moldId") Long moldId);

    /** Reset link mốc cho mọi trial trỏ tới milestoneId (khi mốc bị xóa). Selective không set null được. */
    int clearMilestoneLink(@Param("milestoneId") Long milestoneId);
}
