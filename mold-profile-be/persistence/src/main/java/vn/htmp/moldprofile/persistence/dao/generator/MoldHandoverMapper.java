package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldHandover;
import vn.htmp.moldprofile.entity.generator.MoldHandoverCriteria;

@Mapper
public interface MoldHandoverMapper {
    long countByExample(MoldHandoverCriteria example);

    int deleteByExample(MoldHandoverCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldHandover record);

    int insertSelective(MoldHandover record);

    List<MoldHandover> selectByExampleWithRowbounds(MoldHandoverCriteria example, RowBounds rowBounds);

    MoldHandover selectOneByExample(MoldHandoverCriteria example);

    List<MoldHandover> selectByExample(MoldHandoverCriteria example);

    MoldHandover selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldHandover record, @Param("example") MoldHandoverCriteria example);

    int updateByExample(@Param("record") MoldHandover record, @Param("example") MoldHandoverCriteria example);

    int updateByPrimaryKeySelective(MoldHandover record);

    int updateByPrimaryKey(MoldHandover record);
}