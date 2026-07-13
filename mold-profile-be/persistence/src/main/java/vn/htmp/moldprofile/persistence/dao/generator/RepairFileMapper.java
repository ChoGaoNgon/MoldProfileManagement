package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.RepairFile;
import vn.htmp.moldprofile.entity.generator.RepairFileCriteria;

@Mapper
public interface RepairFileMapper {
    long countByExample(RepairFileCriteria example);

    int deleteByExample(RepairFileCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(RepairFile record);

    int insertSelective(RepairFile record);

    List<RepairFile> selectByExampleWithRowbounds(RepairFileCriteria example, RowBounds rowBounds);

    RepairFile selectOneByExample(RepairFileCriteria example);

    List<RepairFile> selectByExample(RepairFileCriteria example);

    RepairFile selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") RepairFile record, @Param("example") RepairFileCriteria example);

    int updateByExample(@Param("record") RepairFile record, @Param("example") RepairFileCriteria example);

    int updateByPrimaryKeySelective(RepairFile record);

    int updateByPrimaryKey(RepairFile record);
}