package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.DefectTypeRow;
import vn.htmp.moldprofile.entity.projection.NgDefectRow;
import vn.htmp.moldprofile.entity.projection.NgMoldRow;
import vn.htmp.moldprofile.entity.projection.RepairCanRunCount;
import vn.htmp.moldprofile.entity.projection.RepairFileRow;
import vn.htmp.moldprofile.entity.projection.RepairRow;

import java.util.List;

public interface CustomRepairMapper {

    /** Đếm phiếu sửa chữa CHƯA hoàn thành ({@code status <> 'done'}) của khuôn — chặn tạo phiếu mới khi đang có phiếu mở. */
    int countOpenByMold(@Param("moldId") Long moldId);

    /** Đếm danh mục lỗi hợp lệ theo id (category {@code defectType}, active, chưa xóa) — validate defectCategoryId khi tạo phiếu. */
    int countDefectType(@Param("id") Long id);

    /** Danh mục lỗi active, sort theo sort_order rồi id — GET /defect-types. */
    List<DefectTypeRow> findDefectTypes();

    /**
     * Danh sách phiếu sửa chữa (JOIN molds + master_data, kèm đếm file), lọc status (null = tất cả)
     * + keyword ILIKE trên mã/tên khuôn (null/blank = bỏ qua), phiếu {@code done} xuống cuối, còn lại
     * theo reported_date giảm dần. Dùng với {@code PageHelper.startPage(...).doSelectPage(...)}.
     */
    List<RepairRow> findList(@Param("status") String status, @Param("keyword") String keyword);

    /** Chi tiết 1 phiếu sửa chữa (JOIN molds + master_data); null nếu không tồn tại/đã xóa mềm. */
    RepairRow findDetail(@Param("id") Long id);

    /** File đính kèm (JOIN files) của 1 phiếu sửa chữa, sort theo fileId. */
    List<RepairFileRow> findFilesByRepairId(@Param("repairId") Long repairId);

    /** Tìm file theo fileId, chỉ khi thuộc ĐÚNG {@code repairId} qua repair_files active (verify chống IDOR trước khi serve). */
    FileEntity findRepairFile(@Param("repairId") Long repairId, @Param("fileId") Long fileId);

    /**
     * KPI hiện trạng (Dashboard NG #60) — đếm phiếu sửa chữa CHƯA hoàn thành ({@code status<>'done'})
     * GROUP BY {@code can_run}, chỉ tính khuôn MP còn sống ({@code molds.stage='production'}).
     */
    List<RepairCanRunCount> countNgByCanRun();

    /** Số khuôn MP đang có phiếu sửa chữa chưa hoàn thành (DISTINCT theo khuôn). */
    long countNgMolds();

    /** Top 10 danh mục lỗi nhiều nhất — TOÀN BỘ lịch sử phiếu (kể cả done) — Dashboard NG KPI. */
    List<NgDefectRow> topDefects();

    /** Top 10 khuôn hay lỗi nhất — TOÀN BỘ lịch sử phiếu (kể cả done) — Dashboard NG KPI. */
    List<NgMoldRow> topMolds();
}
