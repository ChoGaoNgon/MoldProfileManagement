package vn.htmp.moldprofile.business.service.impl.maintenance;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.maintenance.MaintenanceService;
import vn.htmp.moldprofile.dto.maintenance.dxo.CompleteMaintenanceDxo;
import vn.htmp.moldprofile.dto.maintenance.request.CheckItemInput;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceDueResponse.DueMoldData;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceRecordResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceRecordResponse.CheckResultData;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceRecordResponse.RecordData;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse.ReferenceItem;
import vn.htmp.moldprofile.dto.maintenance.response.MaintenanceReferencesResponse.ReferencesData;
import vn.htmp.moldprofile.entity.generator.MaintenanceCheckResult;
import vn.htmp.moldprofile.entity.generator.MaintenanceCheckResultCriteria;
import vn.htmp.moldprofile.entity.generator.MaintenanceRecord;
import vn.htmp.moldprofile.entity.generator.MaintenanceRecordCriteria;
import vn.htmp.moldprofile.entity.generator.MaintenanceReference;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.projection.DueMoldRow;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EMaintenanceCheckResult;
import vn.htmp.moldprofile.framework.enums.EMaintenanceOverallResult;
import vn.htmp.moldprofile.framework.enums.EMaintenanceStatus;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.framework.security.model.LoginInfo;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMaintenanceMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MaintenanceCheckResultMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MaintenanceRecordMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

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
    private final MoldMapper moldMapper;
    private final MaintenanceRecordMapper maintenanceRecordMapper;
    private final MaintenanceCheckResultMapper maintenanceCheckResultMapper;
    private final ApplicationEventPublisher events;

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
                    EMaintenanceStatus.IN_PROGRESS.getCode().equals(row.getMaintStatus())));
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

    @Override
    @Transactional
    public MaintenanceRecordResponse start(Long moldId) {
        Mold mold = getActiveMold(moldId);
        if (existsInProgress(moldId)) {
            throw new ServiceException(HttpStatus.CONFLICT, "Khuôn đang bảo dưỡng");
        }

        MaintenanceRecord record = new MaintenanceRecord();
        record.setMoldId(moldId);
        record.setStatus(EMaintenanceStatus.IN_PROGRESS.getCode());
        record.setStartedAt(new Date());
        record.setStartedBy(currentEmpCode());
        record.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        maintenanceRecordMapper.insertSelective(record);

        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setStatus(EMoldStatus.MAINTENANCE.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);

        events.publishEvent(MoldActivityEvent.forMold(EActivityAction.UPDATE.getCode(), moldId, mold.getCode(),
                "Bắt đầu bảo dưỡng khuôn " + mold.getCode(), null));

        log.info("MaintenanceStarted moldId={} recordId={}", moldId, record.getId());
        return MaintenanceRecordResponse.of(RecordData.of(record, List.of()));
    }

    @Override
    @Transactional
    public MaintenanceRecordResponse complete(CompleteMaintenanceDxo dxo) {
        Long recordId = dxo.getRecordId();
        MaintenanceRecord record = maintenanceRecordMapper.selectByPrimaryKey(recordId);
        if (record == null || record.getDelFlag() != EDeleteFlag.NOT_DELETED.getCode()) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Maintenance record not found: " + recordId);
        }
        if (!EMaintenanceStatus.IN_PROGRESS.getCode().equals(record.getStatus())) {
            throw new ServiceException(HttpStatus.CONFLICT, "Bản ghi bảo dưỡng đã hoàn tất");
        }

        List<CheckItemInput> items = dxo.getCheckResults() != null ? dxo.getCheckResults() : List.of();
        boolean anyMonitor = false;
        int seq = 0;
        for (CheckItemInput item : items) {
            MaintenanceCheckResult cr = new MaintenanceCheckResult();
            cr.setRecordId(recordId);
            cr.setCategory(item.getCategory());
            cr.setContent(item.getContent());
            cr.setResult(item.getResult());
            cr.setSeq(seq++);
            cr.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
            maintenanceCheckResultMapper.insertSelective(cr);
            if (EMaintenanceCheckResult.MONITOR.getCode().equals(item.getResult())) {
                anyMonitor = true;
            }
        }
        String overallResult = anyMonitor
                ? EMaintenanceOverallResult.MONITOR.getLabel()
                : EMaintenanceOverallResult.PASS.getLabel();

        MaintenanceRecord recordPatch = new MaintenanceRecord();
        recordPatch.setId(recordId);
        recordPatch.setStatus(EMaintenanceStatus.COMPLETED.getCode());
        recordPatch.setCompletedAt(new Date());
        recordPatch.setNote(dxo.getNote());
        recordPatch.setOverallResult(overallResult);
        maintenanceRecordMapper.updateByPrimaryKeySelective(recordPatch);

        // Hoàn tất bảo dưỡng → reset chu kỳ theo dõi shot + đưa khuôn về vận hành bình thường.
        Mold mold = getActiveMold(record.getMoldId());
        Mold moldPatch = new Mold();
        moldPatch.setMoldId(mold.getMoldId());
        moldPatch.setShotsAfterMaint(0L);
        moldPatch.setLastMaintDate(new Date());
        moldPatch.setShotsAtLastMaint(mold.getTotalShots());
        moldPatch.setStatus(EMoldStatus.ACTIVE.getCode());
        moldMapper.updateByPrimaryKeySelective(moldPatch);

        events.publishEvent(MoldActivityEvent.forMold(EActivityAction.UPDATE.getCode(), mold.getMoldId(), mold.getCode(),
                "Hoàn tất bảo dưỡng khuôn " + mold.getCode() + " (" + overallResult + ")", null));

        MaintenanceRecord saved = maintenanceRecordMapper.selectByPrimaryKey(recordId);
        log.info("MaintenanceCompleted moldId={} recordId={} overallResult={} checkItems={}",
                mold.getMoldId(), recordId, overallResult, items.size());
        return MaintenanceRecordResponse.of(RecordData.of(saved, loadCheckResults(recordId)));
    }

    @Override
    public MaintenanceRecordResponse getMoldMaintenance(Long moldId) {
        getActiveMold(moldId);

        MaintenanceRecordCriteria inProgress = new MaintenanceRecordCriteria();
        inProgress.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andStatusEqualTo(EMaintenanceStatus.IN_PROGRESS.getCode())
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MaintenanceRecord record = maintenanceRecordMapper.selectOneByExample(inProgress);

        if (record == null) {
            MaintenanceRecordCriteria completed = new MaintenanceRecordCriteria();
            completed.createCriteria()
                    .andMoldIdEqualTo(moldId)
                    .andStatusEqualTo(EMaintenanceStatus.COMPLETED.getCode())
                    .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
            completed.orderBy(MaintenanceRecord.Column.id.desc());
            List<MaintenanceRecord> list = maintenanceRecordMapper.selectByExample(completed);
            record = list.isEmpty() ? null : list.get(0);
        }

        if (record == null) {
            return MaintenanceRecordResponse.of(null);
        }
        return MaintenanceRecordResponse.of(RecordData.of(record, loadCheckResults(record.getId())));
    }

    private boolean existsInProgress(Long moldId) {
        MaintenanceRecordCriteria c = new MaintenanceRecordCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andStatusEqualTo(EMaintenanceStatus.IN_PROGRESS.getCode())
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        return maintenanceRecordMapper.countByExample(c) > 0;
    }

    private List<CheckResultData> loadCheckResults(Long recordId) {
        MaintenanceCheckResultCriteria c = new MaintenanceCheckResultCriteria();
        c.createCriteria().andRecordIdEqualTo(recordId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        c.orderBy(MaintenanceCheckResult.Column.seq.asc());
        List<CheckResultData> result = new ArrayList<>();
        for (MaintenanceCheckResult r : maintenanceCheckResultMapper.selectByExample(c)) {
            result.add(new CheckResultData(r.getId(), r.getCategory(), r.getContent(), r.getResult()));
        }
        return result;
    }

    /** Khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private Mold getActiveMold(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Mold m = moldMapper.selectOneByExample(c);
        if (m == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
        return m;
    }

    private static String currentEmpCode() {
        LoginInfo loginInfo = LoginInfo.fromContext();
        return loginInfo != null ? loginInfo.getEmpCode() : null;
    }

    /** java.util.Date (TIMESTAMP hoặc DATE, đã qua MyBatis TypeHandler) → LocalDate theo timezone hệ thống. */
    private static LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
