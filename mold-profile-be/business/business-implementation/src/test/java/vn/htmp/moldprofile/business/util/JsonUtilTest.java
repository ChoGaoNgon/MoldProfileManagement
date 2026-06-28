package vn.htmp.moldprofile.business.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JsonUtilTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void toJsonOrNull_serializesValue() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", "M001");
        m.put("cavity", 4);

        assertEquals("{\"code\":\"M001\",\"cavity\":4}", JsonUtil.toJsonOrNull(mapper, m));
    }

    @Test
    void toJsonOrNull_returnsNullOnSerializeFailure() {
        // Plain ObjectMapper bật FAIL_ON_EMPTY_BEANS → một bean không có property sẽ ném khi serialize;
        // util phải nuốt lỗi và trả null (không chặn luồng nghiệp vụ gọi nó).
        assertNull(JsonUtil.toJsonOrNull(mapper, new Object()));
    }
}
