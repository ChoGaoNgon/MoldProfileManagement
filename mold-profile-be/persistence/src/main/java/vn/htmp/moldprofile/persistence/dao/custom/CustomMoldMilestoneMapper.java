package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.MoldMilestoneView;

import java.util.List;

public interface CustomMoldMilestoneMapper {

    /** Danh sách mốc kế hoạch active của 1 khuôn, order seq ASC, kèm cờ late suy runtime. */
    List<MoldMilestoneView> findByMold(@Param("moldId") Long moldId);
}
