package vn.htmp.moldprofile.business.service.maintenance;

import vn.htmp.moldprofile.dto.maintenance.dxo.CompleteMaintenanceDxo;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceRecordResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;

public interface MaintenanceService {

    /** Danh sách khuôn production đến hạn bảo dưỡng (quá shot hoặc quá ngày), sort quá hạn giảm dần. */
    MaintenanceDueResponse getDue();

    /** Tài liệu tham khảo bảo dưỡng, nhóm theo type (GUIDE/NOTE/CHECK_ITEM). */
    MaintenanceReferencesResponse getReferences();

    /** Bắt đầu bảo dưỡng: tạo record in_progress + chuyển khuôn sang status=maintenance. 409 nếu khuôn đang có record in_progress. */
    MaintenanceRecordResponse start(Long moldId);

    /** Hoàn tất bảo dưỡng: lưu check sheet + overall_result auto + reset shot/status khuôn về active. 404/409 nếu record không hợp lệ. */
    MaintenanceRecordResponse complete(CompleteMaintenanceDxo dxo);

    /** Bản ghi bảo dưỡng gần nhất của khuôn (in_progress nếu có, else completed mới nhất) + check results; data=null nếu chưa từng bảo dưỡng. */
    MaintenanceRecordResponse getMoldMaintenance(Long moldId);
}
