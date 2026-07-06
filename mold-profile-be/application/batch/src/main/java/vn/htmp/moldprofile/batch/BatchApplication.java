package vn.htmp.moldprofile.batch;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import vn.htmp.moldprofile.framework.util.TimeZones;

@SpringBootApplication(scanBasePackages = "vn.htmp.moldprofile")
@MapperScan(basePackages = "vn.htmp.moldprofile.persistence.dao")
@Slf4j
public class BatchApplication {

    public static void main(String[] args) {
        // Trước khi Spring mở DataSource: JVM Windows báo TZ "Asia/Saigon" (alias cũ)
        // bị Postgres/tzdata mới từ chối khi handshake — xem Javadoc TimeZones.
        TimeZones.canonicalizeLegacyDefault();
        SpringApplication.run(BatchApplication.class, args);
    }

}
