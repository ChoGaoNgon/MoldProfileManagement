package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldCadFile;
import vn.htmp.moldprofile.entity.generator.MoldCadFileCriteria;

@Mapper
public interface MoldCadFileMapper {
    long countByExample(MoldCadFileCriteria example);

    int deleteByExample(MoldCadFileCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldCadFile record);

    int insertSelective(MoldCadFile record);

    List<MoldCadFile> selectByExampleWithRowbounds(MoldCadFileCriteria example, RowBounds rowBounds);

    MoldCadFile selectOneByExample(MoldCadFileCriteria example);

    List<MoldCadFile> selectByExample(MoldCadFileCriteria example);

    MoldCadFile selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldCadFile record, @Param("example") MoldCadFileCriteria example);

    int updateByExample(@Param("record") MoldCadFile record, @Param("example") MoldCadFileCriteria example);

    int updateByPrimaryKeySelective(MoldCadFile record);

    int updateByPrimaryKey(MoldCadFile record);
}