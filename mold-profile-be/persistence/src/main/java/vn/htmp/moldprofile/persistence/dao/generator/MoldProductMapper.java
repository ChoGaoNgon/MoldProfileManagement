package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldProduct;
import vn.htmp.moldprofile.entity.generator.MoldProductCriteria;

@Mapper
public interface MoldProductMapper {
    long countByExample(MoldProductCriteria example);

    int deleteByExample(MoldProductCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldProduct record);

    int insertSelective(MoldProduct record);

    List<MoldProduct> selectByExampleWithRowbounds(MoldProductCriteria example, RowBounds rowBounds);

    MoldProduct selectOneByExample(MoldProductCriteria example);

    List<MoldProduct> selectByExample(MoldProductCriteria example);

    MoldProduct selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldProduct record, @Param("example") MoldProductCriteria example);

    int updateByExample(@Param("record") MoldProduct record, @Param("example") MoldProductCriteria example);

    int updateByPrimaryKeySelective(MoldProduct record);

    int updateByPrimaryKey(MoldProduct record);
}