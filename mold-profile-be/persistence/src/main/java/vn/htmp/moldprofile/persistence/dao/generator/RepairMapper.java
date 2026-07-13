package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.Repair;
import vn.htmp.moldprofile.entity.generator.RepairCriteria;

@Mapper
public interface RepairMapper {
    long countByExample(RepairCriteria example);

    int deleteByExample(RepairCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(Repair record);

    int insertSelective(Repair record);

    List<Repair> selectByExampleWithRowbounds(RepairCriteria example, RowBounds rowBounds);

    Repair selectOneByExample(RepairCriteria example);

    List<Repair> selectByExample(RepairCriteria example);

    Repair selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") Repair record, @Param("example") RepairCriteria example);

    int updateByExample(@Param("record") Repair record, @Param("example") RepairCriteria example);

    int updateByPrimaryKeySelective(Repair record);

    int updateByPrimaryKey(Repair record);
}