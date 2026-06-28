package vn.htmp.moldprofile.api.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Cấu hình lưu trữ file (CAD, tài liệu...). Thư mục gốc mount Docker volume ở prod. */
@Component
@ConfigurationProperties(prefix = "app.files")
@Data
public class AppFileProperties {
    /** Thư mục gốc lưu file. */
    private String path = "/app/files";
}
