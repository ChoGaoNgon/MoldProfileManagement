package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldTrialConditionFile;
import vn.htmp.moldprofile.entity.generator.MoldTrialConditionFileCriteria;

@Mapper
public interface MoldTrialConditionFileMapper {
    long countByExample(MoldTrialConditionFileCriteria example);

    int deleteByExample(MoldTrialConditionFileCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldTrialConditionFile record);

    int insertSelective(MoldTrialConditionFile record);

    List<MoldTrialConditionFile> selectByExampleWithRowbounds(MoldTrialConditionFileCriteria example, RowBounds rowBounds);

    MoldTrialConditionFile selectOneByExample(MoldTrialConditionFileCriteria example);

    List<MoldTrialConditionFile> selectByExample(MoldTrialConditionFileCriteria example);

    MoldTrialConditionFile selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldTrialConditionFile record, @Param("example") MoldTrialConditionFileCriteria example);

    int updateByExample(@Param("record") MoldTrialConditionFile record, @Param("example") MoldTrialConditionFileCriteria example);

    int updateByPrimaryKeySelective(MoldTrialConditionFile record);

    int updateByPrimaryKey(MoldTrialConditionFile record);
}