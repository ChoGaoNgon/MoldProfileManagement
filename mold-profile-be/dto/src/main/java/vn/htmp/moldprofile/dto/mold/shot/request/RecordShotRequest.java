package vn.htmp.moldprofile.dto.mold.shot.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.shot.dxo.RecordShotDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/** Request ghi nhận shot khuôn (cộng dồn total_shots/shots_after_maint, cho phép âm để điều chỉnh giảm). */
@Data
public class RecordShotRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    @Schema(description = "Ngày ghi nhận (bỏ trống → server mặc định hôm nay)", example = "2026-07-11")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date shotDate;

    @Schema(description = "Số shot cộng dồn — cho phép ÂM để điều chỉnh giảm", example = "3000")
    @NotNull
    private Long shots;

    private String note;

    @Override
    public RecordShotDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RecordShotDxo dxo = new RecordShotDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
