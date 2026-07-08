package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldMilestoneService;
import vn.htmp.moldprofile.dto.mold.milestone.dxo.SaveMilestonesDxo;
import vn.htmp.moldprofile.dto.mold.milestone.request.MilestoneItem;
import vn.htmp.moldprofile.dto.mold.milestone.response.MilestoneListResponse;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldMilestone;
import vn.htmp.moldprofile.entity.generator.MoldMilestoneCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMilestoneMapper;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldTrialMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMilestoneMapper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@AllArgsConstructor
public class MoldMilestoneServiceImpl extends AbstractBaseService implements MoldMilestoneService {

    private final MoldMilestoneMapper moldMilestoneMapper;
    private final CustomMoldMilestoneMapper customMoldMilestoneMapper;
    private final CustomMoldTrialMapper customMoldTrialMapper;
    private final MoldMapper moldMapper;

    @Override
    public MilestoneListResponse list(Long moldId) {
        ensureMoldExists(moldId);
        return MilestoneListResponse.of(customMoldMilestoneMapper.findByMold(moldId));
    }

    @Override
    @Transactional
    public Object save(SaveMilestonesDxo dxo) {
        Long moldId = dxo.getMoldId();
        ensureMoldExists(moldId);

        // Load active hiện có → map theo code để upsert (code là định danh bất biến trong payload).
        MoldMilestoneCriteria c = new MoldMilestoneCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        List<MoldMilestone> existing = moldMilestoneMapper.selectByExample(c);
        Map<String, MoldMilestone> byCode = new HashMap<>();
        for (MoldMilestone m : existing) byCode.put(m.getCode(), m);
        Set<String> payloadCodes = new HashSet<>();

        int seq = 0;
        List<MilestoneItem> items = dxo.getMilestones() != null ? dxo.getMilestones() : List.of();
        for (MilestoneItem item : items) {
            payloadCodes.add(item.getCode());
            MoldMilestone cur = byCode.get(item.getCode());
            if (cur != null) {
                // UPDATE label/seq/plan_date — GIỮ actual_date/trial_id (chỉ ghi nhận thử khuôn mới đổi được 2 cột này).
                MoldMilestone patch = new MoldMilestone();
                patch.setId(cur.getId());
                patch.setLabel(item.getLabel());
                patch.setSeq(seq);
                patch.setPlanDate(item.getPlanDate());
                moldMilestoneMapper.updateByPrimaryKeySelective(patch);
            } else {
                MoldMilestone m = new MoldMilestone();
                m.setMoldId(moldId);
                m.setCode(item.getCode());
                m.setLabel(item.getLabel());
                m.setSeq(seq);
                m.setPlanDate(item.getPlanDate());
                m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
                moldMilestoneMapper.insertSelective(m);
                // Payload trùng code chưa tồn tại (2 dòng cùng code mới) → dòng sau phải rơi vào
                // nhánh UPDATE (dedup last-wins) thay vì insert lần 2, tránh row mồ côi trùng code.
                byCode.put(m.getCode(), m);
            }
            seq++;
        }
        // Soft-delete mốc có code vắng mặt trong payload mới.
        // S2: reset mold_trials.milestone_id về null trước khi xóa mốc — tránh trial mồ côi trỏ mốc đã xóa.
        for (MoldMilestone ex : existing) {
            if (!payloadCodes.contains(ex.getCode())) {
                customMoldTrialMapper.clearMilestoneLink(ex.getId());
                MoldMilestone patch = new MoldMilestone();
                patch.setId(ex.getId());
                patch.setDelFlag(EDeleteFlag.DELETED.getCode());
                moldMilestoneMapper.updateByPrimaryKeySelective(patch);
            }
        }
        log.info("MoldMilestonesSaved moldId={} count={}", moldId, seq);
        return list(moldId);
    }

    private void ensureMoldExists(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria().andMoldIdEqualTo(moldId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldMapper.countByExample(c) == 0) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
    }
}
