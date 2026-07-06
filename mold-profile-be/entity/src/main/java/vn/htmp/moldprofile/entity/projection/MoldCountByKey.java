package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection {key, count} cho query đếm khuôn GROUP BY (stage/status). */
@Data
public class MoldCountByKey {
    private String key;
    private Long count;
}
