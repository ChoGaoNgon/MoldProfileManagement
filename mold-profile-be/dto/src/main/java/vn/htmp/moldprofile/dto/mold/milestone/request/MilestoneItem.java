package vn.htmp.moldprofile.dto.mold.milestone.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.util.Date;

/** 1 mốc kế hoạch trong payload bulk upsert PUT /molds/{id}/milestones — tái dùng cho cả REQUEST lẫn DXO. */
@Data
public class MilestoneItem {

    @Schema(description = "Mã mốc, định danh bất biến để upsert (KHÔNG đổi khi update)", example = "T0")
    @RequiredNotBlank
    @Size(max = 30)
    private String code;

    @Schema(description = "Tên hiển thị mốc")
    @Size(max = 100)
    private String label;

    // PUT dùng @RequestBody (JSON) → Jackson bind, KHÔNG phải WebDataBinder (multipart) nên
    // @DateTimeFormat vô tác dụng ở đây — cần @JsonFormat để parse chuỗi "yyyy-MM-dd" FE gửi.
    @Schema(description = "Ngày kế hoạch", example = "2026-08-01")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date planDate;
}
