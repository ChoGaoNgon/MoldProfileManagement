package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MaintenanceReference;
import vn.htmp.moldprofile.entity.generator.MaintenanceReferenceCriteria;

@Mapper
public interface MaintenanceReferenceMapper {
    long countByExample(MaintenanceReferenceCriteria example);

    int deleteByExample(MaintenanceReferenceCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MaintenanceReference record);

    int insertSelective(MaintenanceReference record);

    List<MaintenanceReference> selectByExampleWithRowbounds(MaintenanceReferenceCriteria example, RowBounds rowBounds);

    MaintenanceReference selectOneByExample(MaintenanceReferenceCriteria example);

    List<MaintenanceReference> selectByExample(MaintenanceReferenceCriteria example);

    MaintenanceReference selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MaintenanceReference record, @Param("example") MaintenanceReferenceCriteria example);

    int updateByExample(@Param("record") MaintenanceReference record, @Param("example") MaintenanceReferenceCriteria example);

    int updateByPrimaryKeySelective(MaintenanceReference record);

    int updateByPrimaryKey(MaintenanceReference record);
}