package vn.htmp.moldprofile.dto.maintenance.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import vn.htmp.moldprofile.framework.validation.ValidationPatterns;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

/**
 * 1 dòng check sheet trong payload hoàn tất bảo dưỡng (POST /maintenance-records/{recordId}/complete)
 * — tái dùng cho cả REQUEST lẫn DXO (giống {@code MilestoneItem}).
 */
@Data
public class CheckItemInput {

    @Schema(description = "Nhóm hạng mục check sheet", example = "Vệ sinh")
    @Size(max = 255)
    private String category;

    @Schema(description = "Nội dung hạng mục")
    private String content;

    @Schema(description = "Kết quả: pass (Đạt) | monitor (Theo dõi)", example = "pass")
    @RequiredNotBlank
    @Size(max = 20)
    @Pattern(regexp = ValidationPatterns.MAINTENANCE_CHECK_RESULT, message = "Kết quả check chỉ nhận pass|monitor")
    private String result;
}
