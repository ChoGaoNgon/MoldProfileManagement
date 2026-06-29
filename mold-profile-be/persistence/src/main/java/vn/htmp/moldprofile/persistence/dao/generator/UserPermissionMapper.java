package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.entity.generator.UserPermissionCriteria;

@Mapper
public interface UserPermissionMapper {
    long countByExample(UserPermissionCriteria example);

    int deleteByExample(UserPermissionCriteria example);

    int deleteByPrimaryKey(Long userPermissionId);

    int insert(UserPermission record);

    int insertSelective(UserPermission record);

    List<UserPermission> selectByExampleWithRowbounds(UserPermissionCriteria example, RowBounds rowBounds);

    UserPermission selectOneByExample(UserPermissionCriteria example);

    List<UserPermission> selectByExample(UserPermissionCriteria example);

    UserPermission selectByPrimaryKey(Long userPermissionId);

    int updateByExampleSelective(@Param("record") UserPermission record, @Param("example") UserPermissionCriteria example);

    int updateByExample(@Param("record") UserPermission record, @Param("example") UserPermissionCriteria example);

    int updateByPrimaryKeySelective(UserPermission record);

    int updateByPrimaryKey(UserPermission record);
}