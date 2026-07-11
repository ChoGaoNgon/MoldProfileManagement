package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/**
 * Projection join {@code repairs} + {@code molds} + {@code master_data} — dùng chung cho danh sách
 * (GET /repairs) và chi tiết (GET /repairs/{id}) phiếu sửa chữa khuôn. Danh sách chỉ select tập cột
 * rút gọn (cause/solution/plan/trialResult null); chi tiết select đủ.
 */
@Data
public class RepairRow {
    private Long repairId;
    private Long moldId;
    private String moldCode;
    private String moldName;
    private Long defectCategoryId;
    private String defectCategoryLabel;
    private String issue;
    private String cause;
    private String solution;
    private String plan;
    private Short canRun;
    private String status;
    private Date reportedDate;
    private Date startDate;
    private Date endDate;
    private String trialResult;
    /** Đếm file đính kèm active — chỉ select ở query danh sách (subquery), null ở chi tiết. */
    private Integer fileCount;
}
