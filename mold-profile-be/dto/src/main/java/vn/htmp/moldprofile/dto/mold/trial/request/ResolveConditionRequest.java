package vn.htmp.moldprofile.dto.mold.trial.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.trial.dxo.ResolveConditionDxo;

import java.lang.reflect.InvocationTargetException;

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

    @Override
    public ResolveConditionDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        ResolveConditionDxo dxo = new ResolveConditionDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
