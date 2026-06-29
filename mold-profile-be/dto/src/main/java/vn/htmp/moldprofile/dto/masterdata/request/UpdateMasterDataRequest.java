package vn.htmp.moldprofile.dto.masterdata.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.masterdata.dxo.UpdateMasterDataDxo;

import java.lang.reflect.InvocationTargetException;

/** Request patch — mọi field đều optional (null = không đổi). */
@Data
@EqualsAndHashCode(callSuper = false)
public class UpdateMasterDataRequest extends REQUEST {

    @Schema(description = "Giá trị mới (unique trong category)")
    @Size(max = 255)
    private String value;

    @Schema(description = "Nhãn hiển thị mới")
    @Size(max = 255)
    private String label;

    @Schema(description = "Thứ tự sắp xếp")
    private Integer sortOrder;

    @Schema(description = "Trạng thái active: 1=active, 0=inactive")
    private Short active;

    @Override
    public UpdateMasterDataDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UpdateMasterDataDxo dxo = new UpdateMasterDataDxo();
        dxo.setValue(this.value);
        dxo.setLabel(this.label);
        dxo.setSortOrder(this.sortOrder);
        dxo.setActive(this.active);
        return dxo;
    }
}
