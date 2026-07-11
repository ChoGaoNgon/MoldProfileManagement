package vn.htmp.moldprofile.business.service.impl.maintenance;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.maintenance.MaintenanceService;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse.DueMoldData;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse.ReferenceItem;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse.ReferencesData;
import vn.htmp.moldprofile.entity.generator.MaintenanceReference;
import vn.htmp.moldprofile.entity.projection.DueMoldRow;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMaintenanceMapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class MaintenanceServiceImpl extends AbstractBaseService implements MaintenanceService {

    private final CustomMaintenanceMapper customMaintenanceMapper;

    @Override
    public MaintenanceDueResponse getDue() {
        List<DueMoldRow> candidates = customMaintenanceMapper.findProductionMoldCandidates();
        LocalDate today = LocalDate.now();
        List<DueMoldData> due = new ArrayList<>();
        for (DueMoldRow row : candidates) {
            // Mốc tính "kể từ lần bảo dưỡng gần nhất"; khuôn chưa bảo dưỡng lần nào → fallback ngày tạo khuôn.
            LocalDate baseline = row.getLastMaintDate() != null
                    ? toLocalDate(row.getLastMaintDate())
                    : toLocalDate(row.getCreatedAt());
            long daysSince = ChronoUnit.DAYS.between(baseline, today);
            int maxDays = row.getMaxMaintDays() != null ? row.getMaxMaintDays() : 0;
            boolean dueByDays = daysSince >= maxDays;
            boolean dueByShot = row.getShotsAfterMaint() != null && row.getMaintShotThreshold() != null
                    && row.getShotsAfterMaint() >= row.getMaintShotThreshold();
            if (!dueByShot && !dueByDays) {
                continue;
            }
            long overdueDays = daysSince - maxDays;
            due.add(new DueMoldData(row.getMoldId(), row.getCode(), row.getName(), row.getTotalShots(),
                    row.getShotsAfterMaint(), row.getMaintShotThreshold(), row.getMaxMaintDays(),
                    row.getLastMaintDate(), overdueDays, dueByShot, dueByDays,
                    "in_progress".equals(row.getMaintStatus())));
        }
        due.sort(Comparator.comparingLong(DueMoldData::getOverdueDays).reversed());
        log.info("MaintenanceDue candidateCount={} dueCount={}", candidates.size(), due.size());
        return MaintenanceDueResponse.of(due);
    }

    @Override
    public MaintenanceReferencesResponse getReferences() {
        List<MaintenanceReference> refs = customMaintenanceMapper.findReferences();
        List<ReferenceItem> guides = new ArrayList<>();
        List<ReferenceItem> notes = new ArrayList<>();
        List<ReferenceItem> checkItems = new ArrayList<>();
        for (MaintenanceReference r : refs) {
            ReferenceItem item = new ReferenceItem(r.getId(), r.getCategory(), r.getTitle(), r.getContent(), r.getSortOrder());
            switch (r.getType()) {
                case "GUIDE" -> guides.add(item);
                case "NOTE" -> notes.add(item);
                case "CHECK_ITEM" -> checkItems.add(item);
                default -> log.warn("MaintenanceReferenceUnknownType id={} type={}", r.getId(), r.getType());
            }
        }
        log.debug("MaintenanceReferences guides={} notes={} checkItems={}", guides.size(), notes.size(), checkItems.size());
        return MaintenanceReferencesResponse.of(new ReferencesData(guides, notes, checkItems));
    }

    /** java.util.Date (TIMESTAMP hoặc DATE, đã qua MyBatis TypeHandler) → LocalDate theo timezone hệ thống. */
    private static LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
