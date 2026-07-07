package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MoldTrialFile;
import vn.htmp.moldprofile.entity.generator.MoldTrialFileCriteria;

@Mapper
public interface MoldTrialFileMapper {
    long countByExample(MoldTrialFileCriteria example);

    int deleteByExample(MoldTrialFileCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MoldTrialFile record);

    int insertSelective(MoldTrialFile record);

    List<MoldTrialFile> selectByExampleWithRowbounds(MoldTrialFileCriteria example, RowBounds rowBounds);

    MoldTrialFile selectOneByExample(MoldTrialFileCriteria example);

    List<MoldTrialFile> selectByExample(MoldTrialFileCriteria example);

    MoldTrialFile selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MoldTrialFile record, @Param("example") MoldTrialFileCriteria example);

    int updateByExample(@Param("record") MoldTrialFile record, @Param("example") MoldTrialFileCriteria example);

    int updateByPrimaryKeySelective(MoldTrialFile record);

    int updateByPrimaryKey(MoldTrialFile record);
}