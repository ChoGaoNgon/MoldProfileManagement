package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.util.List;

/**
 * Join mold_cad_files ↔ files để lấy danh sách file CAD theo khuôn.
 * Generated FileEntityMapper không hỗ trợ join đa bảng nên cần custom mapper riêng.
 */
public interface CustomCadFileMapper {

    /**
     * Danh sách file CAD active của khuôn (cả link mold_cad_files và file files phải active).
     * Order: created_at DESC (mới nhất trước).
     */
    List<FileEntity> findByMold(@Param("moldId") Long moldId);
}
