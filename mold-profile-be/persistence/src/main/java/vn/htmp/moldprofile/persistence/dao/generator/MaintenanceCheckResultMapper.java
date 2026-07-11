package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MaintenanceCheckResult;
import vn.htmp.moldprofile.entity.generator.MaintenanceCheckResultCriteria;

@Mapper
public interface MaintenanceCheckResultMapper {
    long countByExample(MaintenanceCheckResultCriteria example);

    int deleteByExample(MaintenanceCheckResultCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MaintenanceCheckResult record);

    int insertSelective(MaintenanceCheckResult record);

    List<MaintenanceCheckResult> selectByExampleWithRowbounds(MaintenanceCheckResultCriteria example, RowBounds rowBounds);

    MaintenanceCheckResult selectOneByExample(MaintenanceCheckResultCriteria example);

    List<MaintenanceCheckResult> selectByExample(MaintenanceCheckResultCriteria example);

    MaintenanceCheckResult selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MaintenanceCheckResult record, @Param("example") MaintenanceCheckResultCriteria example);

    int updateByExample(@Param("record") MaintenanceCheckResult record, @Param("example") MaintenanceCheckResultCriteria example);

    int updateByPrimaryKeySelective(MaintenanceCheckResult record);

    int updateByPrimaryKey(MaintenanceCheckResult record);
}