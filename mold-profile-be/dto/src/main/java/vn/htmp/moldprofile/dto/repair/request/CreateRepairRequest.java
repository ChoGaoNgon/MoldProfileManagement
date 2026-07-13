package vn.htmp.moldprofile.dto.repair.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.repair.dxo.CreateRepairDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/**
 * Request tạo phiếu sửa chữa khuôn (multipart) — bind form field + ảnh lỗi đính kèm.
 */
@Data
public class CreateRepairRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    @NotNull
    @Schema(description = "ID danh mục lỗi (master_data category defectType)")
    private Long defectCategoryId;

    @NotBlank
    @Size(max = 2000)
    @Schema(description = "Mô tả lỗi ghi nhận")
    private String issue;

    @Size(max = 2000)
    private String cause;

    @Size(max = 2000)
    private String solution;

    @Size(max = 2000)
    private String plan;

    @NotNull
    @Schema(description = "Khuôn có thể tiếp tục chạy trong lúc chờ sửa hay không")
    private Boolean canRun;

    // @ModelAttribute (multipart form) bind qua WebDataBinder, KHÔNG phải Jackson —
    // java.util.Date cần @DateTimeFormat để parse chuỗi yyyy-MM-dd FE gửi (thiếu → 400).
    @Schema(description = "Ngày ghi nhận lỗi, mặc định hôm nay nếu bỏ trống", example = "2026-07-11")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date reportedDate;

    @Schema(description = "Ảnh/hồ sơ lỗi đính kèm, upload sync")
    private MultipartFile[] files;

    @Override
    public CreateRepairDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CreateRepairDxo dxo = new CreateRepairDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
