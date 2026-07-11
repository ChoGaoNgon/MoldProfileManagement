package vn.htmp.moldprofile.persistence.dao.custom;

import vn.htmp.moldprofile.entity.generator.MaintenanceReference;
import vn.htmp.moldprofile.entity.projection.DueMoldRow;

import java.util.List;

/** Query đặc thù domain bảo dưỡng: ứng viên "đến hạn" (join molds + maintenance_records) + tài liệu tham khảo. */
public interface CustomMaintenanceMapper {

    /**
     * Khuôn đang sản xuất (stage=production, chưa xóa, status khác stopped) kèm dữ liệu thô để
     * tính "đến hạn bảo dưỡng" ở tầng Java (KHÔNG date-diff SQL — xem MaintenanceServiceImpl.getDue).
     */
    List<DueMoldRow> findProductionMoldCandidates();

    /** Toàn bộ tài liệu tham khảo bảo dưỡng active (GUIDE/CHECK_ITEM/NOTE), sort type rồi sort_order. */
    List<MaintenanceReference> findReferences();
}
