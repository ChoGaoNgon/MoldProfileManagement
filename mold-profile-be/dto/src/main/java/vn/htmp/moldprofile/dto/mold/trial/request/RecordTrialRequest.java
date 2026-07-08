package vn.htmp.moldprofile.dto.mold.trial.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.trial.dxo.RecordTrialDxo;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/**
 * Request ghi nhận 1 bước thử khuôn (multipart) — bind form field + file đính kèm.
 */
@Data
public class RecordTrialRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    @Schema(description = "Loại bước: receive/trial/send/fixed", example = "trial")
    @RequiredNotBlank
    private String type;

    @Schema(description = "Kết quả OK/NG — bắt buộc khi type=trial", example = "NG")
    private String result;

    @Schema(description = "Danh sách lỗi NG, mỗi dòng 1 lỗi")
    private String defects;

    @Schema(description = "Nơi sửa (type=send)")
    private String place;

    private String note;

    // @ModelAttribute (multipart form) bind qua WebDataBinder, KHÔNG phải Jackson —
    // java.util.Date cần @DateTimeFormat để parse chuỗi yyyy-MM-dd FE gửi (thiếu → 400).
    @Schema(description = "Ngày ghi nhận, mặc định hôm nay nếu bỏ trống", example = "2026-08-01")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date eventDate;

    @Schema(description = "File đính kèm (ảnh/hồ sơ), upload sync")
    private MultipartFile[] files;

    @Schema(description = "ID mốc kế hoạch ứng với lần ghi nhận này")
    private Long milestoneId;

    @Schema(description = "Hiện trạng ghi nhận, JSON mảng "
            + "[{category,description,errorCode,cause,fileCount}] — fileCount = số ảnh của dòng đó trong conditionFiles")
    private String conditions;

    @Schema(description = "File ảnh hiện trạng, phẳng theo thứ tự dòng trong conditions (chia theo fileCount)")
    private MultipartFile[] conditionFiles;

    @Override
    public RecordTrialDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RecordTrialDxo dxo = new RecordTrialDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
