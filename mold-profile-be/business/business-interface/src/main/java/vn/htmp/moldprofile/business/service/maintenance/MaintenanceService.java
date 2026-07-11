package vn.htmp.moldprofile.business.service.maintenance;

import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;

public interface MaintenanceService {

    /** Danh sách khuôn production đến hạn bảo dưỡng (quá shot hoặc quá ngày), sort quá hạn giảm dần. */
    MaintenanceDueResponse getDue();

    /** Tài liệu tham khảo bảo dưỡng, nhóm theo type (GUIDE/NOTE/CHECK_ITEM). */
    MaintenanceReferencesResponse getReferences();
}
