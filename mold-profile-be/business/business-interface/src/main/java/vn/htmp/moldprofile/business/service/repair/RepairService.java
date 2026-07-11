package vn.htmp.moldprofile.business.service.repair;

import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;
import vn.htmp.moldprofile.dto.repair.response.DefectTypeResponse;
import vn.htmp.moldprofile.dto.repair.response.RepairMutationResponse;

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
}
