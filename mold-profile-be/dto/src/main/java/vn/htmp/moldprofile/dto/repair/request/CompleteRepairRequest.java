package vn.htmp.moldprofile.dto.repair.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.repair.dxo.CompleteRepairDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/** Body hoàn tất sửa chữa (POST /repairs/{id}/complete) — đồng bộ molds.status về active. */
@Data
public class CompleteRepairRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long repairId;

    // @RequestBody JSON (Jackson) → @JsonFormat, KHÔNG phải @DateTimeFormat (đó là cho @ModelAttribute multipart).
    @Schema(description = "Ngày hoàn tất, mặc định hôm nay nếu bỏ trống", example = "2026-07-11")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    @NotBlank
    @Size(max = 2000)
    @Schema(description = "Kết quả chạy thử sau khi sửa")
    private String trialResult;

    @Override
    public CompleteRepairDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CompleteRepairDxo dxo = new CompleteRepairDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
