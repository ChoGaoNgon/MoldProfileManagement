package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.TrialConditionFileRow;
import vn.htmp.moldprofile.entity.projection.TrialConditionRow;

import java.util.Collection;
import java.util.List;

public interface CustomTrialConditionMapper {

    /** Batch lấy "hiện trạng" (order seq) theo tập trialId — tránh N+1 khi list. */
    List<TrialConditionRow> findByTrialIds(@Param("trialIds") Collection<Long> trialIds);

    /** Batch lấy files (join {@code files}) theo tập conditionId — tránh N+1 khi list. */
    List<TrialConditionFileRow> findFilesByConditionIds(@Param("conditionIds") Collection<Long> conditionIds);

    /** Tìm file theo fileId, chỉ khi thuộc {@code mold_trial_condition_files} active (verify quyền xem trước khi serve). */
    FileEntity findCondFile(@Param("fileId") Long fileId);
}
