package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.MoldProductCode;

import java.util.Collection;
import java.util.List;

/** Batch mã SP active theo tập moldId (không biểu diễn được bằng generated Criteria — cần IN + projection). */
public interface CustomMoldProductMapper {
    List<MoldProductCode> findCodesByMoldIds(@Param("moldIds") Collection<Long> moldIds);
}
