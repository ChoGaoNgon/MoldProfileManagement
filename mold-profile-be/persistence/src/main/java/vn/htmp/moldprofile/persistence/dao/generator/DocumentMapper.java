package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.Document;
import vn.htmp.moldprofile.entity.generator.DocumentCriteria;

@Mapper
public interface DocumentMapper {
    long countByExample(DocumentCriteria example);

    int deleteByExample(DocumentCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(Document record);

    int insertSelective(Document record);

    List<Document> selectByExampleWithRowbounds(DocumentCriteria example, RowBounds rowBounds);

    Document selectOneByExample(DocumentCriteria example);

    List<Document> selectByExample(DocumentCriteria example);

    Document selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") Document record, @Param("example") DocumentCriteria example);

    int updateByExample(@Param("record") Document record, @Param("example") DocumentCriteria example);

    int updateByPrimaryKeySelective(Document record);

    int updateByPrimaryKey(Document record);
}