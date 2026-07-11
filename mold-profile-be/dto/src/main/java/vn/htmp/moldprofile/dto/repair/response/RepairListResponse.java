package vn.htmp.moldprofile.dto.repair.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.PageMeta;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.RepairRow;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/** Response phân trang cho danh sách phiếu sửa chữa khuôn — GET /repairs. */
@Data
public class RepairListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<RepairListData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static RepairListResponse of(Page<RepairRow> page) {
        RepairListResponse r = new RepairListResponse();
        r.setData(page.getResult().stream().map(RepairListData::of).collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }

    @Data
    public static class RepairListData {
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
        private Integer fileCount;

        public static RepairListData of(RepairRow row) {
            RepairListData d = new RepairListData();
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
            d.setFileCount(row.getFileCount() != null ? row.getFileCount() : 0);
            return d;
        }
    }
}
