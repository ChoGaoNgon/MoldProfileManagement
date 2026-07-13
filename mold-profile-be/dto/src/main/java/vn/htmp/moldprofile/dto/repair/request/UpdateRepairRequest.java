package vn.htmp.moldprofile.dto.repair.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.repair.dxo.UpdateRepairDxo;

import java.lang.reflect.InvocationTargetException;

/** Body sửa phiếu sửa chữa khuôn (PUT /repairs/{id}) — KHÔNG đổi file đính kèm. */
@Data
public class UpdateRepairRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long repairId;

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

    @Override
    public UpdateRepairDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UpdateRepairDxo dxo = new UpdateRepairDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
