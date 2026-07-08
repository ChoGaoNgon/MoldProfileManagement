package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldMilestone;
import vn.htmp.moldprofile.entity.generator.MoldMilestoneCriteria;

@Mapper
public interface MoldMilestoneMapper {
    long countByExample(MoldMilestoneCriteria example);

    int deleteByExample(MoldMilestoneCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldMilestone record);

    int insertSelective(MoldMilestone record);

    List<MoldMilestone> selectByExampleWithRowbounds(MoldMilestoneCriteria example, RowBounds rowBounds);

    MoldMilestone selectOneByExample(MoldMilestoneCriteria example);

    List<MoldMilestone> selectByExample(MoldMilestoneCriteria example);

    MoldMilestone selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldMilestone record, @Param("example") MoldMilestoneCriteria example);

    int updateByExample(@Param("record") MoldMilestone record, @Param("example") MoldMilestoneCriteria example);

    int updateByPrimaryKeySelective(MoldMilestone record);

    int updateByPrimaryKey(MoldMilestone record);
}