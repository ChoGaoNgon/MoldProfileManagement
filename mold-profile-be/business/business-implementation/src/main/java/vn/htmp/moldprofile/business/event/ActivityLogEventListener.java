package vn.htmp.moldprofile.business.event;

import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.entity.generator.ActivityLog;
import vn.htmp.moldprofile.framework.enums.EActivityEntityType;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.ActivityLogMapper;

/**
 * Ghi 1 dòng activity_log cho mỗi MoldActivityEvent. Đồng bộ + cùng transaction với thao tác khuôn
 * (atomic). created_by/created_at do AuditInterceptor điền (actor/time).
 */
@Component
@AllArgsConstructor
public class ActivityLogEventListener {

    private final ActivityLogMapper activityLogMapper;

    @EventListener
    public void onMoldActivity(MoldActivityEvent e) {
        ActivityLog row = new ActivityLog();
        row.setAction(e.getAction());
        row.setEntityType(EActivityEntityType.MOLD.getCode());
        row.setEntityId(e.getMoldId());
        row.setMoldId(e.getMoldId());
        row.setCode(e.getCode());
        row.setSummary(e.getSummary());
        row.setDetail(e.getDetailJson());
        row.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        activityLogMapper.insertSelective(row);
    }
}
