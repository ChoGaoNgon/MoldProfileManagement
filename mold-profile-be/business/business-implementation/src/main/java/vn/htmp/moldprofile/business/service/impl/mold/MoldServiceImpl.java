package vn.htmp.moldprofile.business.service.impl.mold;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldProductService;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.business.util.JsonUtil;
import vn.htmp.moldprofile.business.util.MoldDiff;
import vn.htmp.moldprofile.dto.mold.activity.response.MoldActivityListResponse;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldUpdateDxo;
import vn.htmp.moldprofile.dto.mold.response.MoldOverviewResponse;
import vn.htmp.moldprofile.dto.mold.response.MoldSummaryResponse;
import vn.htmp.moldprofile.dto.mold.response.NewMoldKpiResponse;
import vn.htmp.moldprofile.dto.mold.shot.dxo.RecordShotDxo;
import vn.htmp.moldprofile.dto.mold.shot.response.ShotRecordResponse;
import vn.htmp.moldprofile.entity.generator.ActivityLog;
import vn.htmp.moldprofile.entity.generator.ActivityLogCriteria;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.projection.MoldCountByKey;
import vn.htmp.moldprofile.entity.projection.MoldNewCount;
import vn.htmp.moldprofile.entity.projection.NgTrialRow;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EMoldStage;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.ActivityLogMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@AllArgsConstructor
public class MoldServiceImpl extends AbstractBaseService implements MoldService {

    private final MoldMapper moldMapper;
    private final CustomMoldMapper customMoldMapper;
    private final ApplicationEventPublisher events;
    private final ObjectMapper objectMapper;
    private final MoldProductService moldProductService;
    private final ActivityLogMapper activityLogMapper;
    private final MoldExcelExporter moldExcelExporter;

    @Override
    public Page<Mold> listMolds(MoldListDxo dxo) {
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> customMoldMapper.findList(dxo.getKeyword(), dxo.getStage(), dxo.getDelayed()));
    }

    @Override
    public Mold getMold(Long moldId) {
        return findActiveOrThrow(moldId);
    }

    @Override
    @Transactional
    public Mold createMold(MoldCreateDxo dxo) {
        ensureCodeFree(dxo.getCode(), null);
        Mold entity = dxo.toEntity();
        moldMapper.insertSelective(entity);
        log.info("MoldCreated moldId={} code={}", entity.getMoldId(), entity.getCode());
        Mold saved = moldMapper.selectByPrimaryKey(entity.getMoldId());
        events.publishEvent(MoldActivityEvent.forMold(
                EActivityAction.CREATE.getCode(), saved.getMoldId(), saved.getCode(),
                "Tạo khuôn " + saved.getCode(), JsonUtil.toJsonOrNull(objectMapper, MoldDiff.snapshot(saved))));
        return saved;
    }

    @Override
    @Transactional
    public Mold updateMold(MoldUpdateDxo dxo) {
        Mold current = findActiveOrThrow(dxo.getMoldId());
        if (!current.getCode().equals(dxo.getCode())) {
            ensureCodeFree(dxo.getCode(), dxo.getMoldId());
        }
        moldMapper.updateByPrimaryKeySelective(dxo.toEntity());
        log.info("MoldUpdated moldId={} code={}", dxo.getMoldId(), dxo.getCode());
        Mold saved = moldMapper.selectByPrimaryKey(dxo.getMoldId());
        events.publishEvent(MoldActivityEvent.forMold(
                EActivityAction.UPDATE.getCode(), saved.getMoldId(), saved.getCode(),
                "Sửa khuôn " + saved.getCode(), JsonUtil.toJsonOrNull(objectMapper, MoldDiff.changes(current, saved))));
        return saved;
    }

    @Override
    @Transactional
    public void deleteMold(Long moldId) {
        Mold m = findActiveOrThrow(moldId);
        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);
        log.info("MoldDeleted moldId={}", moldId);
        events.publishEvent(MoldActivityEvent.forMold(
                EActivityAction.DELETE.getCode(), moldId, m.getCode(),
                "Xóa khuôn " + m.getCode(), null));
    }

    @Override
    public MoldActivityListResponse listActivities(Long moldId) {
        // 404 nếu khuôn không tồn tại / đã xóa mềm — nhất quán với các endpoint khác.
        findActiveOrThrow(moldId);

        ActivityLogCriteria c = new ActivityLogCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        // Timeline cũ → mới: sắp xếp tăng dần created_at rồi id để đảm bảo thứ tự
        // ổn định khi nhiều sự kiện có cùng timestamp (vd batch import sau này).
        c.orderBy(ActivityLog.Column.createdAt.asc(), ActivityLog.Column.id.asc());

        List<ActivityLog> logs = activityLogMapper.selectByExample(c);
        log.debug("MoldActivities moldId={} count={}", moldId, logs.size());
        return MoldActivityListResponse.of(logs);
    }

    /** 409 nếu code đã tồn tại ở khuôn active khác. */
    private void ensureCodeFree(String code, Long excludeMoldId) {
        MoldCriteria c = new MoldCriteria();
        MoldCriteria.Criteria crit = c.createCriteria()
                .andCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (excludeMoldId != null) {
            crit.andMoldIdNotEqualTo(excludeMoldId);
        }
        if (moldMapper.countByExample(c) > 0) {
            throw new ServiceException(HttpStatus.CONFLICT, "Mold code already exists: " + code, "ECONFLICT");
        }
    }

    @Override
    public MoldOverviewResponse getOverview(Long moldId) {
        Mold mold = findActiveOrThrow(moldId);
        List<String> products = moldProductService.listCodes(moldId);
        return MoldOverviewResponse.of(mold, products);
    }

    @Override
    public Map<Long, List<String>> productCodesByMoldIds(Collection<Long> moldIds) {
        return moldProductService.listCodesByMoldIds(moldIds);
    }

    @Override
    public byte[] exportMolds(MoldListDxo dxo) {
        List<Mold> molds = customMoldMapper.findList(dxo.getKeyword(), dxo.getStage(), dxo.getDelayed());
        List<Long> ids = molds.stream().map(Mold::getMoldId).collect(java.util.stream.Collectors.toList());
        Map<Long, List<String>> products = moldProductService.listCodesByMoldIds(ids);
        log.info("MoldExport count={} stage={} keyword={}", molds.size(), dxo.getStage(), dxo.getKeyword());
        return moldExcelExporter.buildWorkbook(molds, products);
    }

    @Override
    public MoldSummaryResponse getSummary() {
        // byStage: khởi tạo đủ 5 key enum = 0 rồi ghi đè theo kết quả GROUP BY.
        Map<String, Long> byStage = new LinkedHashMap<>();
        for (EMoldStage s : EMoldStage.values()) {
            byStage.put(s.getCode(), 0L);
        }
        long total = 0L;
        for (MoldCountByKey row : customMoldMapper.countByStage()) {
            if (row.getKey() != null) {
                byStage.merge(row.getKey(), row.getCount(), Long::sum);
                total += row.getCount();
            }
        }
        // byStatus: đủ 4 key EMoldStatus = 0; chỉ nhận key thuộc enum (bỏ key lạ).
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (EMoldStatus s : EMoldStatus.values()) {
            byStatus.put(s.getCode(), 0L);
        }
        for (MoldCountByKey row : customMoldMapper.countByStatus()) {
            if (row.getKey() != null && EMoldStatus.isValid(row.getKey())) {
                byStatus.put(row.getKey(), row.getCount());
            }
        }
        log.info("MoldSummary total={} production={} develop={}",
                total, byStage.get("production"), byStage.get("develop"));
        return MoldSummaryResponse.of(total, byStage, byStatus);
    }

    @Override
    public NewMoldKpiResponse getNewMoldKpi() {
        MoldNewCount c = customMoldMapper.countNewMold();
        long total = c.getTotal() != null ? c.getTotal() : 0L;
        long delayed = c.getDelayed() != null ? c.getDelayed() : 0L;
        List<NgTrialRow> top = customMoldMapper.topNgTrials();
        log.info("NewMoldKpi total={} delayed={} topNg={}", total, delayed, top.size());
        return NewMoldKpiResponse.of(total, total - delayed, delayed, top);
    }

    @Override
    @Transactional
    public ShotRecordResponse recordShot(RecordShotDxo dxo) {
        Mold m = findActiveOrThrow(dxo.getMoldId());
        long before1 = m.getTotalShots() != null ? m.getTotalShots() : 0L;
        long before2 = m.getShotsAfterMaint() != null ? m.getShotsAfterMaint() : 0L;
        long delta = dxo.getShots();
        long after1 = before1 + delta;
        long after2 = before2 + delta;
        // Cho phép delta âm để điều chỉnh giảm (vd sửa nhầm số shot), nhưng tổng sau khi cộng
        // không được âm — business rule phụ thuộc dữ liệu hiện tại nên validate ở service, không phải bean validation.
        if (after1 < 0 || after2 < 0) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Số shot sau điều chỉnh không được âm");
        }

        Mold patch = new Mold();
        patch.setMoldId(m.getMoldId());
        patch.setTotalShots(after1);
        patch.setShotsAfterMaint(after2);
        moldMapper.updateByPrimaryKeySelective(patch);

        Date shotDate = dxo.getShotDate() != null ? dxo.getShotDate() : new Date();
        log.info("RecordShot moldId={} shots={} total={}->{} afterMaint={}->{}",
                m.getMoldId(), delta, before1, after1, before2, after2);

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("shotDate", shotDate);
        detail.put("shots", delta);
        detail.put("totalShots", Map.of("before", before1, "after", after1));
        detail.put("shotsAfterMaint", Map.of("before", before2, "after", after2));
        detail.put("note", dxo.getNote());
        events.publishEvent(MoldActivityEvent.forMold(
                EActivityAction.UPDATE.getCode(), m.getMoldId(), m.getCode(),
                "Ghi nhận " + delta + " shot cho khuôn " + m.getCode(),
                JsonUtil.toJsonOrNull(objectMapper, detail)));

        boolean dueByShot = m.getMaintShotThreshold() != null && after2 >= m.getMaintShotThreshold();
        return ShotRecordResponse.of(m.getMoldId(), after1, after2, m.getMaintShotThreshold(), dueByShot);
    }

    /** Lấy khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private Mold findActiveOrThrow(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Mold m = moldMapper.selectOneByExample(c);
        if (m == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
        return m;
    }
}
