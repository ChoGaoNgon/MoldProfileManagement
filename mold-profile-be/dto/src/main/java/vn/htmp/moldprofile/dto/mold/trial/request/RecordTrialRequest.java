package vn.htmp.moldprofile.dto.mold.trial.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.beans.BeanUtils;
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

    @Schema(description = "Ngày ghi nhận, mặc định hôm nay nếu bỏ trống")
    private Date eventDate;

    @Schema(description = "File đính kèm (ảnh/hồ sơ), upload sync")
    private MultipartFile[] files;

    @Override
    public RecordTrialDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RecordTrialDxo dxo = new RecordTrialDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
