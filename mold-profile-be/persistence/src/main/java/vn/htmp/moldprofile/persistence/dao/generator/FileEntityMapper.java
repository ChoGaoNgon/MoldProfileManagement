package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.FileEntity;
import vn.htmp.moldprofile.entity.generator.FileEntityCriteria;

@Mapper
public interface FileEntityMapper {
    long countByExample(FileEntityCriteria example);

    int deleteByExample(FileEntityCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(FileEntity record);

    int insertSelective(FileEntity record);

    List<FileEntity> selectByExampleWithRowbounds(FileEntityCriteria example, RowBounds rowBounds);

    FileEntity selectOneByExample(FileEntityCriteria example);

    List<FileEntity> selectByExample(FileEntityCriteria example);

    FileEntity selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") FileEntity record, @Param("example") FileEntityCriteria example);

    int updateByExample(@Param("record") FileEntity record, @Param("example") FileEntityCriteria example);

    int updateByPrimaryKeySelective(FileEntity record);

    int updateByPrimaryKey(FileEntity record);
}