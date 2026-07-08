package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldTrialCondition;
import vn.htmp.moldprofile.entity.generator.MoldTrialConditionCriteria;

@Mapper
public interface MoldTrialConditionMapper {
    long countByExample(MoldTrialConditionCriteria example);

    int deleteByExample(MoldTrialConditionCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldTrialCondition record);

    int insertSelective(MoldTrialCondition record);

    List<MoldTrialCondition> selectByExampleWithRowbounds(MoldTrialConditionCriteria example, RowBounds rowBounds);

    MoldTrialCondition selectOneByExample(MoldTrialConditionCriteria example);

    List<MoldTrialCondition> selectByExample(MoldTrialConditionCriteria example);

    MoldTrialCondition selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldTrialCondition record, @Param("example") MoldTrialConditionCriteria example);

    int updateByExample(@Param("record") MoldTrialCondition record, @Param("example") MoldTrialConditionCriteria example);

    int updateByPrimaryKeySelective(MoldTrialCondition record);

    int updateByPrimaryKey(MoldTrialCondition record);
}