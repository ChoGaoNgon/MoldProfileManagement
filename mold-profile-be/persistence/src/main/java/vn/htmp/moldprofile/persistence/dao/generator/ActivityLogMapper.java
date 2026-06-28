package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.ActivityLog;
import vn.htmp.moldprofile.entity.generator.ActivityLogCriteria;

@Mapper
public interface ActivityLogMapper {
    long countByExample(ActivityLogCriteria example);

    int deleteByExample(ActivityLogCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(ActivityLog record);

    int insertSelective(ActivityLog record);

    List<ActivityLog> selectByExampleWithRowbounds(ActivityLogCriteria example, RowBounds rowBounds);

    ActivityLog selectOneByExample(ActivityLogCriteria example);

    List<ActivityLog> selectByExample(ActivityLogCriteria example);

    ActivityLog selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") ActivityLog record, @Param("example") ActivityLogCriteria example);

    int updateByExample(@Param("record") ActivityLog record, @Param("example") ActivityLogCriteria example);

    int updateByPrimaryKeySelective(ActivityLog record);

    int updateByPrimaryKey(ActivityLog record);
}