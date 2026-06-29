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
    /**
     * Bean tách biệt thực hiện INSERT trong REQUIRES_NEW transaction.
     * Cần proxy riêng để DuplicateKeyException trong tx con không poison tx tạo tài liệu bên ngoài.
     */
    private final MasterDataInserter masterDataInserter;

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
        String trimmedValue = StringUtils.trimToEmpty(dxo.getValue());
        // 409 nếu trùng (categoryCode, value) active — pre-check trước INSERT.
        checkDuplicate(categoryCode, trimmedValue, null);

        MasterData entity = new MasterData();
        entity.setCategoryCode(categoryCode);
        entity.setValue(trimmedValue);
        // label rỗng/null → fallback về value
        entity.setLabel(StringUtils.isBlank(dxo.getLabel()) ? trimmedValue : dxo.getLabel());
        entity.setActive((short) 1);
        entity.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());

        try {
            masterDataMapper.insertSelective(entity);
        } catch (DuplicateKeyException e) {
            // Race condition: 2 admin tạo cùng (categoryCode, value) đồng thời —
            // pre-check chưa thấy dup nhưng INSERT đụng unique index → trả 409 thay vì 500.
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Giá trị '" + trimmedValue + "' đã tồn tại trong danh mục " + categoryCode, "ECONFLICT");
        }
        log.info("MasterDataCreated categoryCode={} value={} id={}", categoryCode, trimmedValue, entity.getId());
        return MasterDataItem.from(masterDataMapper.selectByPrimaryKey(entity.getId()));
    }

    @Override
    @Transactional
    public void update(String categoryCode, Long id, UpdateMasterDataDxo dxo) {
        MasterData existing = findActiveOrThrow(categoryCode, id);

        // Trim để "MOLD " và "MOLD" không tạo 2 entry riêng biệt.
        String trimmedValue = dxo.getValue() != null ? StringUtils.trimToEmpty(dxo.getValue()) : null;

        // Nếu đổi value → kiểm trùng (bỏ qua chính nó)
        if (trimmedValue != null && !trimmedValue.equals(existing.getValue())) {
            checkDuplicate(categoryCode, trimmedValue, id);
        }

        MasterData patch = new MasterData();
        patch.setId(id);
        if (trimmedValue != null) {
            patch.setValue(trimmedValue);
        }
        if (dxo.getLabel() != null) {
            patch.setLabel(dxo.getLabel());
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

    @Override
    @Transactional
    public long resolveOrCreate(String categoryCode, String value) {
        // Trim để "MOLD " và "MOLD" không resolve thành 2 entry riêng biệt.
        String trimmed = StringUtils.trimToEmpty(value);

        MasterDataCriteria criteria = new MasterDataCriteria();
        criteria.createCriteria()
                .andCategoryCodeEqualTo(categoryCode)
                .andValueEqualTo(trimmed)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        MasterData existing = masterDataMapper.selectOneByExample(criteria);
        if (existing != null) {
            return existing.getId();
        }

        try {
            // INSERT chạy trong REQUIRES_NEW (tx con riêng) — nếu dup key thì chỉ tx con rollback;
            // tx ngoài (tạo tài liệu) KHÔNG bị poison và có thể tiếp tục query lại được id.
            long id = masterDataInserter.insertReturningId(categoryCode, trimmed, trimmed);
            log.info("MasterDataAutoCreated categoryCode={} value={} id={}", categoryCode, trimmed, id);
            return id;
        } catch (DuplicateKeyException ex) {
            // Race condition: tx con đã rollback sạch → tx ngoài vẫn active → query lại an toàn.
            log.warn("MasterDataResolveRace categoryCode={} value={} — querying again", categoryCode, trimmed);
            MasterData raced = masterDataMapper.selectOneByExample(criteria);
            if (raced == null) {
                throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Cannot resolve master data after duplicate key: " + categoryCode + "/" + trimmed);
            }
            return raced.getId();
        }
    }

    // --------------- helpers ---------------

    /**
     * Kiểm tra trùng (categoryCode, value) trong bản ghi active.
     * excludeId != null → bỏ qua chính row đang sửa.
     */
    private void checkDuplicate(String categoryCode, String value, Long excludeId) {
        MasterDataCriteria dupCriteria = new MasterDataCriteria();
        dupCriteria.createCriteria()
                .andCategoryCodeEqualTo(categoryCode)
                .andValueEqualTo(value)
                .andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        List<MasterData> dups = masterDataMapper.selectByExample(dupCriteria);
        boolean conflict = dups.stream().anyMatch(d -> excludeId == null || !excludeId.equals(d.getId()));
        if (conflict) {
            throw new ServiceException(HttpStatus.CONFLICT,
                    "Giá trị '" + value + "' đã tồn tại trong danh mục " + categoryCode, "ECONFLICT");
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
