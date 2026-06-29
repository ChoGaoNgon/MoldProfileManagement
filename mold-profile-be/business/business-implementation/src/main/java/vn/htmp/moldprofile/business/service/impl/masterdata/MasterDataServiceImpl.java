package vn.htmp.moldprofile.business.service.impl.masterdata;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.masterdata.MasterDataService;
import vn.htmp.moldprofile.dto.masterdata.dxo.CreateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.dxo.UpdateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.response.MasterDataItem;
import vn.htmp.moldprofile.entity.generator.MasterData;
import vn.htmp.moldprofile.entity.generator.MasterDataCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.generator.MasterDataMapper;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
public class MasterDataServiceImpl extends AbstractBaseService implements MasterDataService {

    private final MasterDataMapper masterDataMapper;

    @Override
    public List<MasterDataItem> list(String categoryCode) {
        MasterDataCriteria criteria = new MasterDataCriteria();
        criteria.createCriteria()
                .andCategoryCodeEqualTo(categoryCode)
                .andActiveEqualTo((short) 1)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        criteria.setOrderByClause(
                MasterData.Column.sortOrder.asc() + " , " + MasterData.Column.id.asc());
        return masterDataMapper.selectByExample(criteria).stream()
                .map(MasterDataItem::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public MasterDataItem create(String categoryCode, CreateMasterDataDxo dxo) {
        // Trim để "MOLD " và "MOLD" không tạo 2 entry riêng biệt.
        String trimmedLabel = StringUtils.trimToEmpty(dxo.getLabel());
        // 409 nếu trùng (categoryCode, label) active — pre-check trước INSERT.
        checkDuplicate(categoryCode, trimmedLabel, null);

        MasterData entity = new MasterData();
        entity.setCategoryCode(categoryCode);
        entity.setLabel(trimmedLabel);
        entity.setActive((short) 1);
        entity.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());

        try {
            masterDataMapper.insertSelective(entity);
        } catch (DuplicateKeyException e) {
            // Race condition: 2 admin tạo cùng (categoryCode, label) đồng thời —
            // pre-check chưa thấy dup nhưng INSERT đụng unique index → trả 409 thay vì 500.
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Giá trị '" + trimmedLabel + "' đã tồn tại trong danh mục " + categoryCode, "ECONFLICT");
        }
        log.info("MasterDataCreated categoryCode={} label={} id={}", categoryCode, trimmedLabel, entity.getId());
        return MasterDataItem.from(masterDataMapper.selectByPrimaryKey(entity.getId()));
    }

    @Override
    @Transactional
    public void update(String categoryCode, Long id, UpdateMasterDataDxo dxo) {
        MasterData existing = findActiveOrThrow(categoryCode, id);

        // Trim để "MOLD " và "MOLD" không tạo 2 entry riêng biệt.
        String trimmedLabel = dxo.getLabel() != null ? StringUtils.trimToEmpty(dxo.getLabel()) : null;

        // Nếu đổi label → kiểm trùng (bỏ qua chính nó)
        if (trimmedLabel != null && !trimmedLabel.equals(existing.getLabel())) {
            checkDuplicate(categoryCode, trimmedLabel, id);
        }

        MasterData patch = new MasterData();
        patch.setId(id);
        if (trimmedLabel != null) {
            patch.setLabel(trimmedLabel);
        }
        if (dxo.getSortOrder() != null) {
            patch.setSortOrder(dxo.getSortOrder());
        }
        if (dxo.getActive() != null) {
            patch.setActive(dxo.getActive());
        }

        masterDataMapper.updateByPrimaryKeySelective(patch);
        log.info("MasterDataUpdated categoryCode={} id={}", categoryCode, id);
    }

    @Override
    @Transactional
    public void delete(String categoryCode, Long id) {
        findActiveOrThrow(categoryCode, id);

        MasterData patch = new MasterData();
        patch.setId(id);
        patch.setDelFlag(EDeleteFlag.DELETED.getCode());
        masterDataMapper.updateByPrimaryKeySelective(patch);
        log.info("MasterDataDeleted categoryCode={} id={}", categoryCode, id);
    }

    // --------------- helpers ---------------

    /**
     * Kiểm tra trùng (categoryCode, label) trong bản ghi active.
     * excludeId != null → bỏ qua chính row đang sửa.
     */
    private void checkDuplicate(String categoryCode, String label, Long excludeId) {
        MasterDataCriteria dupCriteria = new MasterDataCriteria();
        dupCriteria.createCriteria()
                .andCategoryCodeEqualTo(categoryCode)
                .andLabelEqualTo(label)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        List<MasterData> dups = masterDataMapper.selectByExample(dupCriteria);
        boolean conflict = dups.stream().anyMatch(d -> excludeId == null || !excludeId.equals(d.getId()));
        if (conflict) {
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Giá trị '" + label + "' đã tồn tại trong danh mục " + categoryCode, "ECONFLICT");
        }
    }

    /** Tìm entry active theo id + categoryCode; 404 nếu không tồn tại hoặc đã xóa mềm. */
    private MasterData findActiveOrThrow(String categoryCode, Long id) {
        MasterDataCriteria criteria = new MasterDataCriteria();
        criteria.createCriteria()
                .andIdEqualTo(id)
                .andCategoryCodeEqualTo(categoryCode)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MasterData entity = masterDataMapper.selectOneByExample(criteria);
        if (entity == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND,
                    "Master data không tìm thấy: categoryCode=" + categoryCode + ", id=" + id);
        }
        return entity;
    }
}
