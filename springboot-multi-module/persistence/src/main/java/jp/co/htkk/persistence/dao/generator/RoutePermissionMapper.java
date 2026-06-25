package jp.co.htkk.persistence.dao.generator;

import java.util.List;
import jp.co.htkk.entity.generator.RoutePermission;
import jp.co.htkk.entity.generator.RoutePermissionCriteria;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.RowBounds;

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