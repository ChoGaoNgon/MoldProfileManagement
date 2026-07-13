package vn.htmp.moldprofile.business.service.repair;

import com.github.pagehelper.Page;
import org.springframework.core.io.Resource;
import vn.htmp.moldprofile.dto.repair.dxo.CompleteRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.RepairListDxo;
import vn.htmp.moldprofile.dto.repair.dxo.StartRepairDxo;
import vn.htmp.moldprofile.dto.repair.dxo.UpdateRepairDxo;
import vn.htmp.moldprofile.dto.repair.response.DefectTypeResponse;
import vn.htmp.moldprofile.dto.repair.response.NgKpiResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairDetailResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairMutationResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.projection.RepairRow;

import java.util.List;

public interface RepairService {

    /**
     * Tạo phiếu sửa chữa cho khuôn đang sản xuất (stage=production). 404 nếu khuôn không tồn tại,
     * 409 nếu khuôn không ở stage production hoặc đang có phiếu chưa hoàn thành, 400 nếu danh mục
     * lỗi không hợp lệ. Chuyển {@code molds.status} sang {@code repair}.
     */
    RepairMutationResponse create(CreateRepairDxo dxo);

    /** Danh mục lỗi active (master_data category defectType) cho form ghi nhận sửa chữa. */
    List<DefectTypeResponse.Item> listDefectTypes();

    /** Danh sách phiếu sửa chữa (paginate + filter status/keyword theo mã/tên khuôn). */
    Page<RepairRow> list(RepairListDxo dxo);

    /** Chi tiết 1 phiếu sửa chữa kèm file đính kèm. 404 nếu không tồn tại/đã xóa mềm. */
    RepairDetailResponse detail(Long repairId);

    /** Metadata file đính kèm, verify thuộc ĐÚNG {@code repairId} (chống IDOR). 404 nếu không khớp. */
    FileEntity repairFile(Long repairId, Long fileId);

    /** Resource để serve inline nội dung file đính kèm (đã verify qua {@link #repairFile}). */
    Resource download(Long repairId, Long fileId);

    /**
     * Sửa phiếu sửa chữa (issue/cause/solution/plan/defectCategoryId/canRun), KHÔNG đổi file đính
     * kèm. 404 nếu không tồn tại/đã xóa mềm, 409 nếu phiếu đã hoàn thành, 400 nếu danh mục lỗi
     * không hợp lệ.
     */
    RepairMutationResponse update(UpdateRepairDxo dxo);

    /**
     * Bắt đầu sửa chữa — set {@code status='in_progress'} + {@code start_date}. 404 nếu không tồn
     * tại/đã xóa mềm, 409 nếu phiếu không ở trạng thái Mở.
     */
    RepairMutationResponse start(StartRepairDxo dxo);

    /**
     * Hoàn tất sửa chữa — set {@code status='done'} + {@code end_date}/{@code trial_result}, đồng bộ
     * {@code molds.status} về {@code active}. Cho phép hoàn tất thẳng từ trạng thái Mở (chưa từng
     * bắt đầu). 404 nếu không tồn tại/đã xóa mềm, 409 nếu phiếu đã hoàn thành.
     */
    RepairMutationResponse complete(CompleteRepairDxo dxo);

    /**
     * KPI NG dashboard (Dashboard NG #60, Task 1) — GET /molds/ng-kpi. {@code total}/{@code ngMolds}/
     * {@code ngRate}/{@code canRun}/{@code cannotRun} là KPI HIỆN TRẠNG, tính trên phiếu CHƯA hoàn
     * thành ({@code status<>'done'}) của khuôn MP còn sống; {@code topDefects}/{@code topMolds}
     * (top 10) tính trên TOÀN BỘ lịch sử phiếu (kể cả {@code done}) — 2 phạm vi KHÁC NHAU.
     */
    NgKpiResponse getNgKpi();
}
