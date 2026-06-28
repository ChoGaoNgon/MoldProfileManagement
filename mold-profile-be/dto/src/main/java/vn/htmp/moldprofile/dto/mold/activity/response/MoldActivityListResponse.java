package vn.htmp.moldprofile.dto.mold.activity.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.ActivityLog;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response cho GET /molds/{id}/activities — danh sách nhật ký hoạt động theo khuôn.
 * Sắp xếp tăng dần theo created_at rồi id (cũ → mới, timeline view).
 */
@Data
public class MoldActivityListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<ActivityItemData> data;

    public static MoldActivityListResponse of(List<ActivityLog> logs) {
        MoldActivityListResponse r = new MoldActivityListResponse();
        r.setData(logs.stream().map(ActivityItemData::from).collect(Collectors.toList()));
        return r;
    }

    /** Một dòng nhật ký hoạt động. */
    @Data
    public static class ActivityItemData {
        /** PK bảng activity_log. */
        private Long id;

        /** Loại hành động: CREATE | UPDATE | DELETE. */
        private String action;

        /** Loại entity: MOLD | MOLD_PRODUCT. */
        private String entityType;

        /** Mã khuôn hoặc mã sản phẩm liên quan (null nếu không áp dụng). */
        private String code;

        /** Mô tả ngắn sự kiện (luôn có). */
        private String summary;

        /**
         * Payload JSON thô (snapshot / diff khuôn).
         * FE tự parse. null nếu không có detail (vd thao tác sản phẩm).
         */
        private String detail;

        /** Người thực hiện (emp_code). */
        private String createdBy;

        /** Thời điểm ghi nhật ký; Jackson serialize thành ISO datetime. */
        private Date createdAt;

        public static ActivityItemData from(ActivityLog log) {
            ActivityItemData d = new ActivityItemData();
            d.setId(log.getId());
            d.setAction(log.getAction());
            d.setEntityType(log.getEntityType());
            d.setCode(log.getCode());
            d.setSummary(log.getSummary());
            d.setDetail(log.getDetail());
            d.setCreatedBy(log.getCreatedBy());
            d.setCreatedAt(log.getCreatedAt());
            return d;
        }
    }
}
