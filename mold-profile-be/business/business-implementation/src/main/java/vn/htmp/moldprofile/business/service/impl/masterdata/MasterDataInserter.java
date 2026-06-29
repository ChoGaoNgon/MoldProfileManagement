package vn.htmp.moldprofile.business.service.impl.masterdata;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.htmp.moldprofile.entity.generator.MasterData;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.MasterDataMapper;

/**
 * Bean tách biệt để INSERT master_data trong REQUIRES_NEW transaction.
 * Tách riêng để AOP proxy có hiệu lực — self-invocation từ MasterDataServiceImpl
 * sẽ bypass proxy và REQUIRES_NEW không hoạt động.
 *
 * Mục đích: khi đụng DuplicateKeyException, chỉ tx con này rollback;
 * tx ngoài (tạo tài liệu) không bị poison → requery lại được id thực.
 */
@Component
@RequiredArgsConstructor
public class MasterDataInserter {

    private final MasterDataMapper mapper;

    /**
     * Insert 1 row master_data và trả về id được sinh.
     * Chạy trong REQUIRES_NEW — nếu dup key thì chỉ tx con này rollback,
     * tx ngoài không bị hỏng và có thể tiếp tục query lại.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public long insertReturningId(String categoryCode, String value, String label) {
        MasterData m = new MasterData();
        m.setCategoryCode(categoryCode);
        m.setValue(value);
        m.setLabel(label);
        m.setActive((short) 1);
        m.setSortOrder(0);
        m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        mapper.insertSelective(m);
        return m.getId();
    }
}
