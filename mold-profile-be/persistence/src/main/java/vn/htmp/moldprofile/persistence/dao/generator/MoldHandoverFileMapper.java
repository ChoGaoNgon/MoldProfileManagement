package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldHandoverFile;
import vn.htmp.moldprofile.entity.generator.MoldHandoverFileCriteria;

@Mapper
public interface MoldHandoverFileMapper {
    long countByExample(MoldHandoverFileCriteria example);

    int deleteByExample(MoldHandoverFileCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldHandoverFile record);

    int insertSelective(MoldHandoverFile record);

    List<MoldHandoverFile> selectByExampleWithRowbounds(MoldHandoverFileCriteria example, RowBounds rowBounds);

    MoldHandoverFile selectOneByExample(MoldHandoverFileCriteria example);

    List<MoldHandoverFile> selectByExample(MoldHandoverFileCriteria example);

    MoldHandoverFile selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldHandoverFile record, @Param("example") MoldHandoverFileCriteria example);

    int updateByExample(@Param("record") MoldHandoverFile record, @Param("example") MoldHandoverFileCriteria example);

    int updateByPrimaryKeySelective(MoldHandoverFile record);

    int updateByPrimaryKey(MoldHandoverFile record);
}