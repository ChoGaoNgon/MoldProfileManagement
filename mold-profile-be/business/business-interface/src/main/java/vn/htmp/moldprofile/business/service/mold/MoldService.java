package vn.htmp.moldprofile.business.service.mold;

import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.mold.activity.response.MoldActivityListResponse;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldUpdateDxo;
import vn.htmp.moldprofile.dto.mold.response.MoldOverviewResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse;
import vn.htmp.moldprofile.dto.mold.response.NewMoldKpiResponse;
import vn.htmp.moldprofile.dto.mold.shot.dxo.RecordShotDxo;
import vn.htmp.moldprofile.dto.mold.shot.response.ShotRecordResponse;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface MoldService {

    Page<Mold> listMolds(MoldListDxo dxo);

    /** Chi tiết khuôn active; ném 404 nếu không tồn tại / đã xóa mềm. */
    Mold getMold(Long moldId);

    /** Tạo khuôn (stage=develop); ném 409 nếu trùng code. */
    Mold createMold(MoldCreateDxo dxo);

    /** Sửa khuôn; 404 nếu không có; 409 nếu đổi sang code đã tồn tại. */
    Mold updateMold(MoldUpdateDxo dxo);

    /** Xóa mềm; 404 nếu không có. */
    void deleteMold(Long moldId);

    /**
     * Tổng quan khuôn: toàn bộ field mold + danh sách mã sản phẩm active.
     * Ném 404 nếu khuôn không tồn tại / đã xóa mềm.
     */
    MoldOverviewResponse getOverview(Long moldId);

    /**
     * Nhật ký hoạt động của khuôn: toàn bộ bản ghi activity_log active theo mold_id,
     * sắp xếp tăng dần theo created_at rồi id (timeline cũ → mới).
     * Ném 404 nếu khuôn không tồn tại / đã xóa mềm.
     */
    MoldActivityListResponse listActivities(Long moldId);

    /** Batch mã SP theo tập moldId (Map moldId -> codes) — dùng dựng cột "Mã sản phẩm" ở danh sách. */
    Map<Long, List<String>> productCodesByMoldIds(Collection<Long> moldIds);

    /** Xuất Excel danh sách khuôn khớp filter (KHÔNG phân trang) → byte[] .xlsx. */
    byte[] exportMolds(vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo dxo);

    /** Thống kê đếm khuôn theo stage/status (Dashboard). */
    MoldSummaryResponse getSummary();

    /**
     * KPI khuôn mới (stage develop/handover): total/onTime/delayed (delayed = có ≥1 mốc đỏ)
     * + top 10 khuôn mới nhiều lượt thử NG nhất (Dashboard).
     */
    NewMoldKpiResponse getNewMoldKpi();

    /**
     * Ghi nhận shot khuôn: cộng dồn (cho phép delta âm để điều chỉnh giảm) vào total_shots
     * và shots_after_maint. 404 nếu khuôn không tồn tại/đã xóa mềm; 400 nếu tổng sau khi cộng âm.
     */
    ShotRecordResponse recordShot(RecordShotDxo dxo);
}
