package vn.htmp.moldprofile.business.service.impl.mold;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.dto.mold.dxo.MoldCreateDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.dto.mold.dxo.MoldUpdateDxo;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

@Slf4j
@Service
@AllArgsConstructor
public class MoldServiceImpl extends AbstractBaseService implements MoldService {

    private final MoldMapper moldMapper;
    private final CustomMoldMapper customMoldMapper;

    @Override
    public Page<Mold> listMolds(MoldListDxo dxo) {
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> customMoldMapper.findList(dxo.getKeyword(), dxo.getStage()));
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
        return moldMapper.selectByPrimaryKey(entity.getMoldId());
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
        return moldMapper.selectByPrimaryKey(dxo.getMoldId());
    }

    @Override
    @Transactional
    public void deleteMold(Long moldId) {
        findActiveOrThrow(moldId);
        Mold patch = new Mold();
        patch.setMoldId(moldId);
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldMapper.updateByPrimaryKeySelective(patch);
        log.info("MoldDeleted moldId={}", moldId);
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
