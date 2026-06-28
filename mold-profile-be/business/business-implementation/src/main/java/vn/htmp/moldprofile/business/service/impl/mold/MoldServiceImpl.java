package vn.htmp.moldprofile.business.service.impl.mold;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldService;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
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
