package vn.htmp.moldprofile.dto.maintenance.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.maintenance.dxo.CompleteMaintenanceDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

/** Body hoàn tất bảo dưỡng (POST /maintenance-records/{recordId}/complete) — check sheet + ghi chú. */
@Data
public class CompleteMaintenanceRequest extends REQUEST {

    /** Set bởi controller từ path param {recordId} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long recordId;

    @Schema(description = "Ghi chú chung của lần bảo dưỡng")
    private String note;

    @Schema(description = "Kết quả từng dòng check sheet, copy từ template CHECK_ITEM lúc điền")
    @Valid
    @NotEmpty
    private List<CheckItemInput> checkResults;

    @Override
    public CompleteMaintenanceDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CompleteMaintenanceDxo dxo = new CompleteMaintenanceDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
