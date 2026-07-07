package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldTrial;
import vn.htmp.moldprofile.entity.generator.MoldTrialCriteria;

@Mapper
public interface MoldTrialMapper {
    long countByExample(MoldTrialCriteria example);

    int deleteByExample(MoldTrialCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldTrial record);

    int insertSelective(MoldTrial record);

    List<MoldTrial> selectByExampleWithRowbounds(MoldTrialCriteria example, RowBounds rowBounds);

    MoldTrial selectOneByExample(MoldTrialCriteria example);

    List<MoldTrial> selectByExample(MoldTrialCriteria example);

    MoldTrial selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldTrial record, @Param("example") MoldTrialCriteria example);

    int updateByExample(@Param("record") MoldTrial record, @Param("example") MoldTrialCriteria example);

    int updateByPrimaryKeySelective(MoldTrial record);

    int updateByPrimaryKey(MoldTrial record);
}