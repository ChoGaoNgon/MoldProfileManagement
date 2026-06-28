package vn.htmp.moldprofile.api.config.mybatis;

import com.zaxxer.hikari.HikariDataSource;
import vn.htmp.moldprofile.api.config.mybatis.intercept.AuditInterceptor;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.boot.autoconfigure.SpringBootVFS;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

@org.springframework.context.annotation.Configuration
public class MyBatisConfig {

    @Bean
    AuditInterceptor auditInterceptor() {
        return new AuditInterceptor();
    }

    /**
     * DataSource CHÍNH (PostgreSQL nghiệp vụ), đánh dấu {@code @Primary}.
     * Khai tường minh để khi bật codien (DataSource thứ 2) Spring Boot không còn 1 DataSource
     * "vô danh" gây nhập nhằng — primary luôn là DB nghiệp vụ. Bind {@code spring.datasource(.hikari)}.
     */
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean
    @Primary
    public SqlSessionFactory sqlSessionFactory(@Qualifier("dataSource") DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setVfs(SpringBootVFS.class); // Sets the SpringBootVFS class into SqlSessionFactoryBean
        factoryBean.setPlugins(auditInterceptor());

        // This factory bypasses Spring Boot's mybatis.* auto-config, so apply the
        // essential settings explicitly. jdbcTypeForNull=NULL is required for PostgreSQL.
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setJdbcTypeForNull(JdbcType.NULL);
        configuration.setDefaultFetchSize(100);
        factoryBean.setConfiguration(configuration);

        return factoryBean.getObject();
    }
}
