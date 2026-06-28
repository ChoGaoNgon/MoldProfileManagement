package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.DocumentVersion;
import vn.htmp.moldprofile.entity.generator.DocumentVersionCriteria;

@Mapper
public interface DocumentVersionMapper {
    long countByExample(DocumentVersionCriteria example);

    int deleteByExample(DocumentVersionCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(DocumentVersion record);

    int insertSelective(DocumentVersion record);

    List<DocumentVersion> selectByExampleWithRowbounds(DocumentVersionCriteria example, RowBounds rowBounds);

    DocumentVersion selectOneByExample(DocumentVersionCriteria example);

    List<DocumentVersion> selectByExample(DocumentVersionCriteria example);

    DocumentVersion selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") DocumentVersion record, @Param("example") DocumentVersionCriteria example);

    int updateByExample(@Param("record") DocumentVersion record, @Param("example") DocumentVersionCriteria example);

    int updateByPrimaryKeySelective(DocumentVersion record);

    int updateByPrimaryKey(DocumentVersion record);
}