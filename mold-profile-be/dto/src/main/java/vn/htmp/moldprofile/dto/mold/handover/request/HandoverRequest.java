package vn.htmp.moldprofile.dto.mold.handover.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.handover.dxo.HandoverDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/**
 * Request bàn giao khuôn mới (NMD) → MP (multipart) — bind form field + hồ sơ đính kèm.
 */
@Data
public class HandoverRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    // @ModelAttribute (multipart form) bind qua WebDataBinder, KHÔNG phải Jackson —
    // java.util.Date cần @DateTimeFormat để parse chuỗi yyyy-MM-dd FE gửi (thiếu → 400).
    @Schema(description = "Ngày bàn giao, mặc định hôm nay nếu bỏ trống", example = "2026-07-10")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date handoverDate;

    @Schema(description = "Người nhận bàn giao (phía MP)")
    private String receiver;

    private String note;

    @Schema(description = "Hồ sơ bàn giao đính kèm (ảnh/tài liệu), upload sync")
    private MultipartFile[] files;

    @Override
    public HandoverDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        HandoverDxo dxo = new HandoverDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
