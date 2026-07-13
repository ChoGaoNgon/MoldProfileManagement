package vn.htmp.moldprofile.dto.repair.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.RepairRow;

import java.util.Date;
import java.util.List;

/** Response chi tiết 1 phiếu sửa chữa khuôn kèm file đính kèm — GET /repairs/{id}. */
@Data
@EqualsAndHashCode(callSuper = false)
public class RepairDetailResponse extends RESPONSE {

    @JsonProperty("data")
    private RepairDetailData data;

    public static RepairDetailResponse of(RepairRow row, List<RepairFileData> files) {
        RepairDetailResponse r = new RepairDetailResponse();
        RepairDetailData d = new RepairDetailData();
        d.setRepairId(row.getRepairId());
        d.setMoldId(row.getMoldId());
        d.setMoldCode(row.getMoldCode());
        d.setMoldName(row.getMoldName());
        d.setDefectCategoryId(row.getDefectCategoryId());
        d.setDefectCategoryLabel(row.getDefectCategoryLabel());
        d.setIssue(row.getIssue());
        d.setCanRun(row.getCanRun() != null && row.getCanRun() == 1);
        d.setStatus(row.getStatus());
        d.setReportedDate(row.getReportedDate());
        d.setStartDate(row.getStartDate());
        d.setEndDate(row.getEndDate());
        d.setCause(row.getCause());
        d.setSolution(row.getSolution());
        d.setPlan(row.getPlan());
        d.setTrialResult(row.getTrialResult());
        d.setFileCount(files.size());
        d.setFiles(files);
        r.setData(d);
        return r;
    }

    @Data
    public static class RepairDetailData {
        private Long repairId;
        private Long moldId;
        private String moldCode;
        private String moldName;
        private Long defectCategoryId;
        private String defectCategoryLabel;
        private String issue;
        private Boolean canRun;
        private String status;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date reportedDate;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date startDate;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date endDate;
        private String cause;
        private String solution;
        private String plan;
        private String trialResult;
        private Integer fileCount;
        private List<RepairFileData> files;
    }

    @Data
    @AllArgsConstructor
    public static class RepairFileData {
        private Long fileId;
        private String name;
        private String contentType;
        // Lombok sinh getter isImage() cho field đã có tiền tố "is" → Jackson tự strip "is" thành
        // property "image". @JsonProperty ép lại đúng key "isImage" (copy MoldTrialListResponse.TrialFileData).
        @JsonProperty("isImage")
        private boolean isImage;
    }
}
