package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.HandoverFileRow;

import java.util.List;

public interface CustomMoldHandoverMapper {

    /** Lấy hồ sơ đính kèm (join {@code files}) của 1 bản ghi bàn giao. */
    List<HandoverFileRow> findFilesByHandoverId(@Param("handoverId") Long handoverId);

    /** Tìm file theo fileId, chỉ khi thuộc {@code mold_handover_files} active (verify quyền xem trước khi serve). */
    FileEntity findHandoverFile(@Param("fileId") Long fileId);
}
