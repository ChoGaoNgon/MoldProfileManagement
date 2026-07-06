package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection {moldId, code} cho batch lấy mã SP theo nhiều khuôn (tránh N+1). */
@Data
public class MoldProductCode {
    private Long moldId;
    private String code;
}
