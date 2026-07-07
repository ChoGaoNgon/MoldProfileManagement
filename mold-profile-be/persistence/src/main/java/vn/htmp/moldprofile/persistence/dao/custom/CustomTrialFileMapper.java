package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.MoldTrialFileRow;

import java.util.Collection;
import java.util.List;

public interface CustomTrialFileMapper {

    /** Batch lấy files (join {@code files}) theo tập trialId — tránh N+1 khi list. */
    List<MoldTrialFileRow> findByTrialIds(@Param("trialIds") Collection<Long> trialIds);

    /** Tìm file theo fileId, chỉ khi thuộc {@code mold_trial_files} active (verify quyền xem trước khi serve). */
    FileEntity findTrialFile(@Param("fileId") Long fileId);
}
