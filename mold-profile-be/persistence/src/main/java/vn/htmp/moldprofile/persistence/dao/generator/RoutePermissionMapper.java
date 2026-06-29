package vn.htmp.moldprofile.persistence.dao.generator;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;
import vn.htmp.moldprofile.entity.generator.RoutePermission;
import vn.htmp.moldprofile.entity.generator.RoutePermissionCriteria;

@Mapper
public interface RoutePermissionMapper {
    long countByExample(RoutePermissionCriteria example);

    int deleteByExample(RoutePermissionCriteria example);

    int deleteByPrimaryKey(Long routeId);

    int insert(RoutePermission record);

    int insertSelective(RoutePermission record);

    List<RoutePermission> selectByExampleWithRowbounds(RoutePermissionCriteria example, RowBounds rowBounds);

    RoutePermission selectOneByExample(RoutePermissionCriteria example);

    List<RoutePermission> selectByExample(RoutePermissionCriteria example);

    RoutePermission selectByPrimaryKey(Long routeId);

    int updateByExampleSelective(@Param("record") RoutePermission record, @Param("example") RoutePermissionCriteria example);

    int updateByExample(@Param("record") RoutePermission record, @Param("example") RoutePermissionCriteria example);

    int updateByPrimaryKeySelective(RoutePermission record);

    int updateByPrimaryKey(RoutePermission record);
}