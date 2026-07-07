package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldTrialService;
import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialData;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldTrial;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EMoldTrialType;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldTrialMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldTrialMapper;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@AllArgsConstructor
public class MoldTrialServiceImpl extends AbstractBaseService implements MoldTrialService {

    private final MoldTrialMapper moldTrialMapper;
    private final CustomMoldTrialMapper customMoldTrialMapper;
    private final MoldMapper moldMapper;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public TrialData record(RecordTrialDxo dxo) {
        Long moldId = dxo.getMoldId();
        ensureMoldExists(moldId);
        if (!EMoldTrialType.isValid(dxo.getType())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Loại bước thử khuôn không hợp lệ: " + dxo.getType());
        }
        boolean isTrial = EMoldTrialType.TRIAL.getCode().equals(dxo.getType());
        if (isTrial && (dxo.getResult() == null || dxo.getResult().isBlank())) {
            throw new ServiceException(HttpStatus.BAD_REQUEST, "Kết quả (OK/NG) bắt buộc khi ghi nhận thử khuôn");
        }

        List<MoldTrial> existing = customMoldTrialMapper.findByMold(moldId);
        int seq = existing.stream().mapToInt(MoldTrial::getSeq).max().orElse(0) + 1;
        Integer trialNo = isTrial
                ? (int) existing.stream().filter(t -> EMoldTrialType.TRIAL.getCode().equals(t.getType())).count() + 1
                : null;

        MoldTrial t = new MoldTrial();
        t.setMoldId(moldId);
        t.setSeq(seq);
        t.setType(dxo.getType());
        t.setResult(isTrial ? dxo.getResult() : null);
        t.setTrialNo(trialNo);
        t.setDefects(dxo.getDefects());
        t.setPlace(dxo.getPlace());
        t.setNote(dxo.getNote());
        t.setEventDate(dxo.getEventDate() != null ? dxo.getEventDate() : new Date());
        t.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        moldTrialMapper.insertSelective(t);

        String summary = isTrial ? ("Thử khuôn lần T" + trialNo + " — " + dxo.getResult())
                : trialTypeLabel(dxo.getType());
        events.publishEvent(MoldActivityEvent.forTrial(EActivityAction.CREATE.getCode(), t.getId(), moldId, null, summary));
        log.info("MoldTrialRecorded moldId={} seq={} type={} trialNo={}", moldId, seq, dxo.getType(), trialNo);
        return MoldTrialListResponse.TrialData.of(t, List.of());
    }

    @Override
    public MoldTrialListResponse list(Long moldId) {
        ensureMoldExists(moldId);
        List<MoldTrial> trials = customMoldTrialMapper.findByMold(moldId);
        // Task 5: batch lấy files theo trialId; Task 4 để filesByTrial rỗng.
        return MoldTrialListResponse.of(trials, Map.of());
    }

    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }

    private static String trialTypeLabel(String type) {
        return switch (type) {
            case "receive" -> "Nhận bàn giao từ nhà máy";
            case "send" -> "Gửi nhà máy sửa";
            case "fixed" -> "Nhà máy sửa xong";
            default -> type;
        };
    }
}
