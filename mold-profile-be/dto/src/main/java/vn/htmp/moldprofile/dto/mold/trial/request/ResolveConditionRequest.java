package vn.htmp.moldprofile.dto.mold.trial.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.trial.dxo.ResolveConditionDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/**
 * Request cập nhật tình hình giải quyết 1 dòng "hiện trạng" thử khuôn.
 */
@Data
public class ResolveConditionRequest extends REQUEST {

    /** Set bởi controller từ path param {conditionId} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long conditionId;

    @Schema(description = "Đã giải quyết hay chưa", example = "true")
    @NotNull(message = "Trạng thái giải quyết bắt buộc")
    private Boolean resolved;

    // @RequestBody JSON (Jackson) → @JsonFormat, KHÔNG phải @DateTimeFormat (đó là cho
    // @ModelAttribute multipart, xem RecordTrialRequest.eventDate).
    @Schema(description = "Ngày giải quyết (bỏ trống khi resolved=true → server mặc định hôm nay)", example = "2026-08-01")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date resolvedAt;

    @Override
    public ResolveConditionDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        ResolveConditionDxo dxo = new ResolveConditionDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
