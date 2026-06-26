package vn.htmp.moldprofile.api.config;

import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.mybatis.spring.boot.autoconfigure.SpringBootVFS;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

/**
 * Secondary, read-only MyBatis datasource for the external codien permission DB (MySQL). Active only
 * when {@code app.codien.enabled=true}; otherwise the {@code StubAccessGate} stands in and this config
 * (and the codien mapper) are never created.
 *
 * <p>Deliberately isolated from the primary PostgreSQL factory: it scans ONLY
 * {@code persistence.dao.codien} mappers (bound to {@code codienSqlSessionFactory}) and does NOT attach
 * the {@code AuditInterceptor} — codien is read-only and externally owned.
 */
@org.springframework.context.annotation.Configuration
@ConditionalOnProperty(prefix = "app.codien", name = "enabled", havingValue = "true")
@MapperScan(basePackages = "vn.htmp.moldprofile.persistence.dao.codien",
        sqlSessionFactoryRef = "codienSqlSessionFactory")
public class CodienDataSourceConfig {

    @Bean
    public DataSource codienDataSource(
            @org.springframework.beans.factory.annotation.Value("${app.codien.jdbc-url:}") String jdbcUrl,
            @org.springframework.beans.factory.annotation.Value("${app.codien.username:}") String username,
            @org.springframework.beans.factory.annotation.Value("${app.codien.password:}") String password) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(jdbcUrl);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setReadOnly(true);
        ds.setMaximumPoolSize(5);
        ds.setPoolName("codien-pool");
        return ds;
    }

    @Bean
    public SqlSessionFactory codienSqlSessionFactory(@Qualifier("codienDataSource") DataSource codienDataSource)
            throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(codienDataSource);
        factoryBean.setVfs(SpringBootVFS.class);
        // No explicit mapper-locations: the @MapperScan registration loads each mapper's colocated XML
        // (CodienPermissionMapper.xml) into THIS factory, mirroring the primary MyBatisConfig convention.

        // Bypass Boot's mybatis.* auto-config; apply only the essentials. NO AuditInterceptor here.
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setJdbcTypeForNull(JdbcType.NULL);
        factoryBean.setConfiguration(configuration);

        return factoryBean.getObject();
    }
}
