package vn.htmp.moldprofile.business.service.impl.mold;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.event.MoldActivityEvent;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.mold.MoldProductService;
import vn.htmp.moldprofile.dto.mold.product.dxo.AddProductDxo;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;
import vn.htmp.moldprofile.entity.generator.MoldProduct;
import vn.htmp.moldprofile.entity.generator.MoldProductCriteria;
import vn.htmp.moldprofile.entity.projection.MoldProductCode;
import vn.htmp.moldprofile.framework.enums.EActivityAction;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.custom.CustomMoldProductMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;
import vn.htmp.moldprofile.persistence.dao.generator.MoldProductMapper;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
public class MoldProductServiceImpl extends AbstractBaseService implements MoldProductService {

    private final MoldProductMapper moldProductMapper;
    private final MoldMapper moldMapper;
    private final CustomMoldProductMapper customMoldProductMapper;
    private final ApplicationEventPublisher events;

    @Override
    public List<String> listCodes(Long moldId) {
        MoldProductCriteria criteria = new MoldProductCriteria();
        criteria.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        criteria.setOrderByClause(MoldProduct.Column.code.asc());
        return moldProductMapper.selectByExample(criteria).stream()
                .map(MoldProduct::getCode)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Object addCode(AddProductDxo dxo) {
        Mold mold = getActiveMoldOrThrow(dxo.getMoldId());

        // 409 nếu code đã active trên khuôn này
        MoldProductCriteria dupCriteria = new MoldProductCriteria();
        dupCriteria.createCriteria()
                .andMoldIdEqualTo(dxo.getMoldId())
                .andCodeEqualTo(dxo.getCode())
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        if (moldProductMapper.countByExample(dupCriteria) > 0) {
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Product code already exists on this mold: " + dxo.getCode(), "ECONFLICT");
        }

        MoldProduct mp = new MoldProduct();
        mp.setMoldId(dxo.getMoldId());
        mp.setCode(dxo.getCode());
        mp.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        // Bắt race condition: 2 request đồng thời vượt qua check trên, cùng insert → DB ném UNIQUE violation.
        try {
            moldProductMapper.insertSelective(mp);
        } catch (DuplicateKeyException ex) {
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Product code already exists on this mold: " + dxo.getCode(), "ECONFLICT");
        }
        log.info("MoldProductAdded moldId={} code={}", dxo.getMoldId(), dxo.getCode());
        events.publishEvent(MoldActivityEvent.forProduct(
                EActivityAction.CREATE.getCode(), mp.getId(), mold.getMoldId(), dxo.getCode(),
                "Thêm sản phẩm " + dxo.getCode() + " vào khuôn " + mold.getCode()));
        return null;
    }

    @Override
    @Transactional
    public void removeCode(Long moldId, String code) {
        MoldProductCriteria criteria = new MoldProductCriteria();
        criteria.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andCodeEqualTo(code)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MoldProduct mp = moldProductMapper.selectOneByExample(criteria);
        if (mp == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "Product code not found on this mold: " + code);
        }
        MoldProduct patch = new MoldProduct();
        patch.setId(mp.getId());
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        moldProductMapper.updateByPrimaryKeySelective(patch);
        log.info("MoldProductRemoved moldId={} code={}", moldId, code);

        Mold mold = moldMapper.selectByPrimaryKey(moldId);
        String moldCode = mold != null ? mold.getCode() : String.valueOf(moldId);
        events.publishEvent(MoldActivityEvent.forProduct(
                EActivityAction.DELETE.getCode(), mp.getId(), moldId, code,
                "Xóa sản phẩm " + code + " khỏi khuôn " + moldCode));
    }

    @Override
    public Map<Long, List<String>> listCodesByMoldIds(Collection<Long> moldIds) {
        if (moldIds == null || moldIds.isEmpty()) {
            return Map.of();
        }
        return customMoldProductMapper.findCodesByMoldIds(moldIds).stream()
                .collect(Collectors.groupingBy(
                        MoldProductCode::getMoldId,
                        Collectors.mapping(MoldProductCode::getCode, Collectors.toList())));
    }

    /** Lấy khuôn active theo id; 404 nếu không tồn tại / đã xóa mềm. */
    private Mold getActiveMoldOrThrow(Long moldId) {
        MoldCriteria c = new MoldCriteria();
        c.createCriteria()
                .andMoldIdEqualTo(moldId)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        Mold mold = moldMapper.selectOneByExample(c);
        if (mold == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "Mold not found: " + moldId);
        }
        return mold;
    }
}
