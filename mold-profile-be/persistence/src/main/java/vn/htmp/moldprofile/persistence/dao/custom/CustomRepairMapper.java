package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.DefectTypeRow;

import java.util.List;

public interface CustomRepairMapper {

    /** Đếm phiếu sửa chữa CHƯA hoàn thành ({@code status <> 'done'}) của khuôn — chặn tạo phiếu mới khi đang có phiếu mở. */
    int countOpenByMold(@Param("moldId") Long moldId);

    /** Đếm danh mục lỗi hợp lệ theo id (category {@code defectType}, active, chưa xóa) — validate defectCategoryId khi tạo phiếu. */
    int countDefectType(@Param("id") Long id);

    /** Danh mục lỗi active, sort theo sort_order rồi id — GET /defect-types. */
    List<DefectTypeRow> findDefectTypes();
}
