package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.projection.MoldCountByKey;
import vn.htmp.moldprofile.entity.projection.MoldNewCount;
import vn.htmp.moldprofile.entity.projection.NgTrialRow;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.util.List;

/** Query khuôn đa điều kiện không biểu diễn được bằng generated Criteria (keyword OR + stage). */
public interface CustomMoldMapper extends MoldMapper {

    /**
     * Danh sách khuôn active, lọc theo stage (null = bỏ qua) + keyword ILIKE trên
     * code/name/model/customer (null/blank = bỏ qua) + delayed (true = chỉ khuôn có
     * ≥1 mốc đỏ ở mold_milestones — actual quá plan, hoặc chưa actual mà plan đã quá hạn),
     * sắp xếp updated_at giảm dần. Dùng với PageHelper.startPage(...).doSelectPage(...).
     */
    List<Mold> findList(@Param("keyword") String keyword, @Param("stage") String stage, @Param("delayed") Boolean delayed);

    /** Đếm khuôn active GROUP BY stage → [{key=stage, count}]. */
    List<MoldCountByKey> countByStage();

    /** Đếm khuôn active (status NOT NULL) GROUP BY status → [{key=status, count}]. */
    List<MoldCountByKey> countByStatus();

    /**
     * Đếm khuôn mới (stage develop/handover): total + delayed (có ≥1 mốc đỏ ở
     * mold_milestones — actual quá plan, hoặc chưa actual mà plan đã quá hạn) — Dashboard KPI.
     */
    MoldNewCount countNewMold();

    /** Top 10 khuôn mới có nhiều lượt thử NG nhất (mold_trials.result='NG'), sắp xếp giảm dần — Dashboard KPI. */
    List<NgTrialRow> topNgTrials();
}
