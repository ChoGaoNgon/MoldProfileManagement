package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MaintenanceRecord;
import vn.htmp.moldprofile.entity.generator.MaintenanceRecordCriteria;

@Mapper
public interface MaintenanceRecordMapper {
    long countByExample(MaintenanceRecordCriteria example);

    int deleteByExample(MaintenanceRecordCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MaintenanceRecord record);

    int insertSelective(MaintenanceRecord record);

    List<MaintenanceRecord> selectByExampleWithRowbounds(MaintenanceRecordCriteria example, RowBounds rowBounds);

    MaintenanceRecord selectOneByExample(MaintenanceRecordCriteria example);

    List<MaintenanceRecord> selectByExample(MaintenanceRecordCriteria example);

    MaintenanceRecord selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MaintenanceRecord record, @Param("example") MaintenanceRecordCriteria example);

    int updateByExample(@Param("record") MaintenanceRecord record, @Param("example") MaintenanceRecordCriteria example);

    int updateByPrimaryKeySelective(MaintenanceRecord record);

    int updateByPrimaryKey(MaintenanceRecord record);
}