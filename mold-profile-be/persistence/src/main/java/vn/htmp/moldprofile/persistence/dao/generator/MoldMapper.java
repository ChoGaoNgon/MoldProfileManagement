package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.entity.generator.MoldCriteria;

@Mapper
public interface MoldMapper {
    long countByExample(MoldCriteria example);

    int deleteByExample(MoldCriteria example);

    int deleteByPrimaryKey(Long moldId);

    int insert(Mold record);

    int insertSelective(Mold record);

    List<Mold> selectByExampleWithRowbounds(MoldCriteria example, RowBounds rowBounds);

    Mold selectOneByExample(MoldCriteria example);

    List<Mold> selectByExample(MoldCriteria example);

    Mold selectByPrimaryKey(Long moldId);

    int updateByExampleSelective(@Param("record") Mold record, @Param("example") MoldCriteria example);

    int updateByExample(@Param("record") Mold record, @Param("example") MoldCriteria example);

    int updateByPrimaryKeySelective(Mold record);

    int updateByPrimaryKey(Mold record);
}