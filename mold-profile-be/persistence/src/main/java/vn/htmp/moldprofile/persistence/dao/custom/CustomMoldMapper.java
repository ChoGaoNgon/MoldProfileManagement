package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.persistence.dao.generator.MoldMapper;

import java.util.List;

/** Query khuôn đa điều kiện không biểu diễn được bằng generated Criteria (keyword OR + stage). */
public interface CustomMoldMapper extends MoldMapper {

    /**
     * Danh sách khuôn active, lọc theo stage (null = bỏ qua) + keyword ILIKE trên
     * code/name/model/customer (null/blank = bỏ qua), sắp xếp updated_at giảm dần.
     * Dùng với PageHelper.startPage(...).doSelectPage(...).
     */
    List<Mold> findList(@Param("keyword") String keyword, @Param("stage") String stage);
}
