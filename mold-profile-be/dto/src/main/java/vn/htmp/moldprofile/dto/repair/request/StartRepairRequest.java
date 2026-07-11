package vn.htmp.moldprofile.dto.repair.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.repair.dxo.StartRepairDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/** Body bắt đầu sửa chữa (POST /repairs/{id}/start). */
@Data
public class StartRepairRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long repairId;

    // @RequestBody JSON (Jackson) → @JsonFormat, KHÔNG phải @DateTimeFormat (đó là cho @ModelAttribute multipart).
    @Schema(description = "Ngày bắt đầu sửa, mặc định hôm nay nếu bỏ trống", example = "2026-07-11")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    @Override
    public StartRepairDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        StartRepairDxo dxo = new StartRepairDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
