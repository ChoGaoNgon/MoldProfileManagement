package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.MasterData;
import vn.htmp.moldprofile.entity.generator.MasterDataCriteria;

@Mapper
public interface MasterDataMapper {
    long countByExample(MasterDataCriteria example);

    int deleteByExample(MasterDataCriteria example);

    int deleteByPrimaryKey(Long id);

    int insert(MasterData record);

    int insertSelective(MasterData record);

    List<MasterData> selectByExampleWithRowbounds(MasterDataCriteria example, RowBounds rowBounds);

    MasterData selectOneByExample(MasterDataCriteria example);

    List<MasterData> selectByExample(MasterDataCriteria example);

    MasterData selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("record") MasterData record, @Param("example") MasterDataCriteria example);

    int updateByExample(@Param("record") MasterData record, @Param("example") MasterDataCriteria example);

    int updateByPrimaryKeySelective(MasterData record);

    int updateByPrimaryKey(MasterData record);
}