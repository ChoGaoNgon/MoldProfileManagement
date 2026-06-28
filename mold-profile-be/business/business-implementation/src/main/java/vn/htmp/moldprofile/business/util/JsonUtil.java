package vn.htmp.moldprofile.business.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/** Tiện ích JSON dùng chung cho tầng business. */
@Slf4j
public final class JsonUtil {

    private JsonUtil() {
    }

    /**
     * Serialize {@code value} sang JSON. Truyền {@code mapper} là {@code ObjectMapper} đã cấu hình của
     * Spring (inject sẵn ở service) để giữ nhất quán định dạng (vd date ISO, naming).
     *
     * <p>Trả {@code null} + log warn khi serialize thất bại — KHÔNG ném exception, để không chặn luồng
     * nghiệp vụ phụ trợ gọi nó (vd ghi nhật ký hoạt động: log lỗi không được làm hỏng thao tác chính).
     */
    public static String toJsonOrNull(ObjectMapper mapper, Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception ex) {
            log.warn("JsonSerializeFailed: {}", ex.getMessage());
            return null;
        }
    }
}
